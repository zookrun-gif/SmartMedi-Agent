package com.medimind.agent.ai.memory;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.medimind.agent.biz.entity.ChatSession;
import com.medimind.agent.biz.entity.ChatMemoryMessage;
import com.medimind.agent.biz.mapper.ChatMemoryMessageMapper;
import com.medimind.agent.biz.mapper.ChatSessionMapper;
import com.medimind.agent.common.config.AsyncConfig;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.ChatMessageSerializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ChatMemoryArchiveService {

    private static final Logger log = LoggerFactory.getLogger(ChatMemoryArchiveService.class);

    private final ChatMemoryMessageMapper chatMemoryMessageMapper;
    private final ChatSessionMapper chatSessionMapper;

    public ChatMemoryArchiveService(ChatMemoryMessageMapper chatMemoryMessageMapper, ChatSessionMapper chatSessionMapper) {
        this.chatMemoryMessageMapper = chatMemoryMessageMapper;
        this.chatSessionMapper = chatSessionMapper;
    }

    @Async(AsyncConfig.CHAT_MEMORY_EXECUTOR)
    @Transactional(rollbackFor = Exception.class)
    public void archiveAsync(String memoryId, int firstMessageOrder, List<ChatMessage> messages) {
        if (messages == null || messages.isEmpty()) {
            return;
        }

        String openId = resolveOpenId(memoryId);
        for (int i = 0; i < messages.size(); i++) {
            ChatMessage message = messages.get(i);
            ChatMemoryMessage entity = new ChatMemoryMessage();
            entity.setMemoryId(memoryId);
            entity.setOpenId(openId);
            entity.setMessageOrder(firstMessageOrder + i);
            entity.setMessageType(message.type().name());
            entity.setContent(safeText(message));
            entity.setRawJson(ChatMessageSerializer.messageToJson(message));
            chatMemoryMessageMapper.insert(entity);
        }
        log.debug("聊天上下文消息异步归档完成，数量={}，会话ID={}，用户OpenID={}", messages.size(), memoryId, openId);
    }

    private String resolveOpenId(String sessionId) {
        ChatSession session = chatSessionMapper.selectOne(new LambdaQueryWrapper<ChatSession>()
                .eq(ChatSession::getSessionId, sessionId)
                .last("LIMIT 1"));
        if (session == null) {
            log.warn("聊天上下文归档未找到会话记录，会话ID={}", sessionId);
            return "";
        }
        return session.getOpenId();
    }

    private String safeText(ChatMessage message) {
        try {
            return message.text();
        } catch (Exception e) {
            log.debug("提取聊天消息文本失败，消息类型={}", message.type(), e);
            return "";
        }
    }
}
