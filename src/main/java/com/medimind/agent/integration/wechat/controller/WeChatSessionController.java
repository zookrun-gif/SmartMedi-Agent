package com.medimind.agent.integration.wechat.controller;

import com.medimind.agent.biz.dto.ChatSessionItem;
import com.medimind.agent.biz.dto.CreateSessionReq;
import com.medimind.agent.biz.dto.ListSessionsReq;
import com.medimind.agent.biz.service.ChatSessionService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/wechat/session")
public class WeChatSessionController {

    private static final Logger log = LoggerFactory.getLogger(WeChatSessionController.class);

    private final ChatSessionService chatSessionService;

    public WeChatSessionController(ChatSessionService chatSessionService) {
        this.chatSessionService = chatSessionService;
    }

    @PostMapping("/new")
    public ChatSessionItem createNewSession(@Valid @RequestBody CreateSessionReq req) {
        log.info("收到创建新会话请求，用户OpenID={}", req.openId());
        return chatSessionService.createNewSession(req);
    }

    @PostMapping("/list")
    public List<ChatSessionItem> getSessionList(@Valid @RequestBody ListSessionsReq req) {
        log.info("收到查询历史会话列表请求，用户OpenID={}", req.openId());
        return chatSessionService.getSessionList(req);
    }
}
