package com.medimind.agent.ai.memory;

import com.medimind.agent.common.exception.BusinessException;
import com.medimind.agent.common.exception.GlobalErrorCode;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.ChatMessageDeserializer;
import dev.langchain4j.data.message.ChatMessageSerializer;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import org.redisson.api.RList;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
public class RedissonChatMemoryStore implements ChatMemoryStore {

    private static final Logger log = LoggerFactory.getLogger(RedissonChatMemoryStore.class);

    private static final String MEMORY_KEY_PREFIX = "medimind:memory:";
    private static final String MEMORY_LOCK_KEY_PREFIX = "medimind:memory:lock:";
    private static final int MAX_MESSAGES = 20;
    private static final Duration SLIDING_TTL = Duration.ofMinutes(30);
    private static final long LOCK_WAIT_SECONDS = 2;
    private static final long LOCK_LEASE_SECONDS = 10;

    private final RedissonClient redissonClient;
    private final ChatMemoryArchiveService archiveService;

    public RedissonChatMemoryStore(RedissonClient redissonClient, ChatMemoryArchiveService archiveService) {
        this.redissonClient = redissonClient;
        this.archiveService = archiveService;
    }

    @Override
    public List<ChatMessage> getMessages(Object memoryId) {
        String sessionId = normalizeMemoryId(memoryId);
        RList<String> list = redissonClient.getList(memoryKey(sessionId));
        List<String> storedMessages = list.readAll();
        list.expire(SLIDING_TTL);

        if (storedMessages.isEmpty()) {
            return Collections.emptyList();
        }

        List<ChatMessage> messages = new ArrayList<>(storedMessages.size());
        for (String json : storedMessages) {
            try {
                messages.add(ChatMessageDeserializer.messageFromJson(json));
            } catch (Exception e) {
                log.warn("反序列化聊天上下文失败，会话ID={}，消息内容={}", sessionId, json, e);
            }
        }
        return messages;
    }

    @Override
    public void updateMessages(Object memoryId, List<ChatMessage> messages) {
        String sessionId = normalizeMemoryId(memoryId);
        List<ChatMessage> window = lastMessages(messages, MAX_MESSAGES);
        List<String> serializedWindow = serialize(window);

        RLock lock = redissonClient.getLock(lockKey(sessionId));
        boolean locked = false;
        try {
            locked = lock.tryLock(LOCK_WAIT_SECONDS, LOCK_LEASE_SECONDS, TimeUnit.SECONDS);
            if (!locked) {
                throw new BusinessException(GlobalErrorCode.CHAT_MEMORY_UNAVAILABLE,
                        "获取聊天上下文锁失败，会话ID=" + sessionId);
            }

            RList<String> list = redissonClient.getList(memoryKey(sessionId));
            List<String> previous = list.readAll();
            List<ChatMessage> newMessages = detectAppendedMessages(previous, serializedWindow, window);
            int firstMessageOrder = previous.size();

            list.clear();
            if (!serializedWindow.isEmpty()) {
                list.addAll(serializedWindow);
                if (list.size() > MAX_MESSAGES) {
                    list.trim(list.size() - MAX_MESSAGES, list.size() - 1);
                }
            }
            list.expire(SLIDING_TTL);

            if (!newMessages.isEmpty()) {
                archiveService.archiveAsync(sessionId, firstMessageOrder, newMessages);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException(GlobalErrorCode.CHAT_MEMORY_UNAVAILABLE,
                    "更新聊天上下文时线程被中断，会话ID=" + sessionId, e);
        } finally {
            if (locked && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    @Override
    public void deleteMessages(Object memoryId) {
        String sessionId = normalizeMemoryId(memoryId);
        RLock lock = redissonClient.getLock(lockKey(sessionId));
        boolean locked = false;
        try {
            locked = lock.tryLock(LOCK_WAIT_SECONDS, LOCK_LEASE_SECONDS, TimeUnit.SECONDS);
            if (!locked) {
                throw new BusinessException(GlobalErrorCode.CHAT_MEMORY_UNAVAILABLE,
                        "获取聊天上下文删除锁失败，会话ID=" + sessionId);
            }
            redissonClient.getList(memoryKey(sessionId)).delete();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException(GlobalErrorCode.CHAT_MEMORY_UNAVAILABLE,
                    "删除聊天上下文时线程被中断，会话ID=" + sessionId, e);
        } finally {
            if (locked && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    private String normalizeMemoryId(Object memoryId) {
        if (memoryId == null) {
            throw new BusinessException(GlobalErrorCode.PARAM_VALIDATION_FAILED, "聊天上下文标识(sessionId)不能为空");
        }
        String sessionId = String.valueOf(memoryId).trim();
        if (sessionId.isEmpty()) {
            throw new BusinessException(GlobalErrorCode.PARAM_VALIDATION_FAILED, "聊天上下文标识(sessionId)不能为空白字符串");
        }
        return sessionId;
    }

    private String memoryKey(String sessionId) {
        return MEMORY_KEY_PREFIX + sessionId;
    }

    private String lockKey(String sessionId) {
        return MEMORY_LOCK_KEY_PREFIX + sessionId;
    }

    private List<ChatMessage> lastMessages(List<ChatMessage> messages, int maxMessages) {
        if (messages == null || messages.isEmpty()) {
            return Collections.emptyList();
        }
        int fromIndex = Math.max(0, messages.size() - maxMessages);
        return new ArrayList<>(messages.subList(fromIndex, messages.size()));
    }

    private List<String> serialize(List<ChatMessage> messages) {
        List<String> result = new ArrayList<>(messages.size());
        for (ChatMessage message : messages) {
            result.add(ChatMessageSerializer.messageToJson(message));
        }
        return result;
    }

    private List<ChatMessage> detectAppendedMessages(
            List<String> previous,
            List<String> current,
            List<ChatMessage> currentMessages
    ) {
        if (current.isEmpty()) {
            return Collections.emptyList();
        }
        if (previous.isEmpty()) {
            return currentMessages;
        }
        if (previous.equals(current)) {
            return Collections.emptyList();
        }

        int overlap = longestSuffixPrefixOverlap(previous, current);
        if (overlap >= current.size()) {
            return Collections.emptyList();
        }
        return new ArrayList<>(currentMessages.subList(overlap, currentMessages.size()));
    }

    private int longestSuffixPrefixOverlap(List<String> previous, List<String> current) {
        int max = Math.min(previous.size(), current.size());
        for (int length = max; length > 0; length--) {
            boolean matches = true;
            int previousStart = previous.size() - length;
            for (int i = 0; i < length; i++) {
                if (!previous.get(previousStart + i).equals(current.get(i))) {
                    matches = false;
                    break;
                }
            }
            if (matches) {
                return length;
            }
        }
        return 0;
    }
}
