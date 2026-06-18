package com.medimind.agent.biz.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.medimind.agent.biz.dto.ChatSessionItem;
import com.medimind.agent.biz.dto.CreateSessionReq;
import com.medimind.agent.biz.dto.ListSessionsReq;
import com.medimind.agent.biz.entity.ChatSession;
import com.medimind.agent.biz.mapper.ChatSessionMapper;
import com.medimind.agent.common.exception.BusinessException;
import com.medimind.agent.common.exception.GlobalErrorCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class ChatSessionService {

    public static final String DEFAULT_TITLE = "新对话";

    private static final Logger log = LoggerFactory.getLogger(ChatSessionService.class);

    private final ChatSessionMapper chatSessionMapper;

    public ChatSessionService(ChatSessionMapper chatSessionMapper) {
        this.chatSessionMapper = chatSessionMapper;
    }

    @Transactional(rollbackFor = Exception.class)
    public ChatSessionItem createNewSession(CreateSessionReq req) {
        return createNewSession(req.openId());
    }

    @Transactional(rollbackFor = Exception.class)
    public ChatSessionItem createNewSession(String openId) {
        String normalizedOpenId = normalizeOpenId(openId);
        LocalDateTime now = LocalDateTime.now();
        ChatSession session = new ChatSession();
        session.setSessionId(generateSessionId());
        session.setOpenId(normalizedOpenId);
        session.setTitle(DEFAULT_TITLE);
        session.setCreateTime(now);
        session.setUpdateTime(now);
        session.setDeleted(0);
        chatSessionMapper.insert(session);
        log.info("创建新聊天会话成功，用户OpenID={}，会话ID={}", normalizedOpenId, session.getSessionId());
        return toItem(session);
    }

    public List<ChatSessionItem> getSessionList(ListSessionsReq req) {
        return getSessionList(req.openId());
    }

    public List<ChatSessionItem> getSessionList(String openId) {
        String normalizedOpenId = normalizeOpenId(openId);
        return chatSessionMapper.selectList(new LambdaQueryWrapper<ChatSession>()
                        .eq(ChatSession::getOpenId, normalizedOpenId)
                        .orderByDesc(ChatSession::getUpdateTime))
                .stream()
                .map(this::toItem)
                .toList();
    }

    public ChatSession requireOwnedSession(String sessionId, String openId) {
        String normalizedSessionId = normalizeSessionId(sessionId);
        String normalizedOpenId = normalizeOpenId(openId);
        ChatSession session = chatSessionMapper.selectOne(new LambdaQueryWrapper<ChatSession>()
                .eq(ChatSession::getSessionId, normalizedSessionId)
                .eq(ChatSession::getOpenId, normalizedOpenId)
                .last("LIMIT 1"));
        if (session == null) {
            throw new BusinessException(GlobalErrorCode.PARAM_VALIDATION_FAILED, "会话不存在或不属于当前用户");
        }
        return session;
    }

    public ChatSession getSession(String sessionId) {
        String normalizedSessionId = normalizeSessionId(sessionId);
        return chatSessionMapper.selectOne(new LambdaQueryWrapper<ChatSession>()
                .eq(ChatSession::getSessionId, normalizedSessionId)
                .last("LIMIT 1"));
    }

    public void touchSession(String sessionId, String openId) {
        ChatSession session = requireOwnedSession(sessionId, openId);
        chatSessionMapper.update(null, new LambdaUpdateWrapper<ChatSession>()
                .eq(ChatSession::getId, session.getId())
                .set(ChatSession::getUpdateTime, LocalDateTime.now()));
    }

    public boolean hasDefaultTitle(String sessionId) {
        ChatSession session = getSession(sessionId);
        return session != null && DEFAULT_TITLE.equals(session.getTitle());
    }

    public void updateTitle(String sessionId, String title) {
        String normalizedSessionId = normalizeSessionId(sessionId);
        String normalizedTitle = normalizeTitle(title);
        int rows = chatSessionMapper.update(null, new LambdaUpdateWrapper<ChatSession>()
                .eq(ChatSession::getSessionId, normalizedSessionId)
                .eq(ChatSession::getTitle, DEFAULT_TITLE)
                .set(ChatSession::getTitle, normalizedTitle)
                .set(ChatSession::getUpdateTime, LocalDateTime.now()));
        if (rows > 0) {
            log.info("聊天会话标题更新成功，会话ID={}，标题={}", normalizedSessionId, normalizedTitle);
        }
    }

    private ChatSessionItem toItem(ChatSession session) {
        return new ChatSessionItem(
                session.getSessionId(),
                session.getOpenId(),
                session.getTitle(),
                session.getCreateTime(),
                session.getUpdateTime()
        );
    }

    private String generateSessionId() {
        return "sess_" + UUID.randomUUID().toString().replace("-", "");
    }

    private String normalizeOpenId(String openId) {
        if (openId == null || openId.isBlank()) {
            throw new BusinessException(GlobalErrorCode.PARAM_VALIDATION_FAILED, "用户OpenID不能为空");
        }
        return openId.trim();
    }

    private String normalizeSessionId(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            throw new BusinessException(GlobalErrorCode.PARAM_VALIDATION_FAILED, "会话ID不能为空");
        }
        return sessionId.trim();
    }

    private String normalizeTitle(String title) {
        if (title == null || title.isBlank()) {
            return DEFAULT_TITLE;
        }
        String normalized = title.replaceAll("[\\p{Punct}，。！？、；：“”‘’（）《》【】\\s]", "").trim();
        if (normalized.isBlank()) {
            return DEFAULT_TITLE;
        }
        return normalized.length() > 10 ? normalized.substring(0, 10) : normalized;
    }
}
