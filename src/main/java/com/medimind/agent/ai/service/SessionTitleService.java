package com.medimind.agent.ai.service;

import com.medimind.agent.ai.client.SessionTitleGenerator;
import com.medimind.agent.biz.service.ChatSessionService;
import com.medimind.agent.common.config.AsyncConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class SessionTitleService {

    private static final Logger log = LoggerFactory.getLogger(SessionTitleService.class);

    private final SessionTitleGenerator sessionTitleGenerator;
    private final ChatSessionService chatSessionService;

    public SessionTitleService(SessionTitleGenerator sessionTitleGenerator, ChatSessionService chatSessionService) {
        this.sessionTitleGenerator = sessionTitleGenerator;
        this.chatSessionService = chatSessionService;
    }

    @Async(AsyncConfig.CHAT_MEMORY_EXECUTOR)
    public void generateTitleIfNeededAsync(String sessionId, String openId, String userMessage, String aiMessage) {
        if (!chatSessionService.hasDefaultTitle(sessionId)) {
            log.debug("跳过自动生成会话标题，会话已存在非默认标题，会话ID={}，用户OpenID={}", sessionId, openId);
            return;
        }
        if (isBlank(userMessage) || isBlank(aiMessage)) {
            log.debug("跳过自动生成会话标题，首轮问答内容为空，会话ID={}，用户OpenID={}", sessionId, openId);
            return;
        }

        try {
            log.info("开始自动生成会话标题，会话ID={}，用户OpenID={}", sessionId, openId);
            String title = sessionTitleGenerator.generateTitle(sessionId, openId, userMessage, aiMessage);
            log.info("自动生成会话标题完成，会话ID={}，标题={}", sessionId, title);
            chatSessionService.updateTitle(sessionId, title);
        } catch (Exception e) {
            log.warn("自动生成会话标题失败，会话ID={}，用户OpenID={}", sessionId, openId, e);
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
