package com.medimind.agent.integration.wechat.controller;

import com.medimind.agent.integration.wechat.dto.ChatReq;
import com.medimind.agent.integration.wechat.service.WeChatChatService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/wechat/chat")
public class WeChatChatController {

    private final WeChatChatService weChatChatService;

    public WeChatChatController(WeChatChatService weChatChatService) {
        this.weChatChatService = weChatChatService;
    }

    /**
     * 微信小程序 SSE 流式对话接口。
     * 前端使用 wx.request + enableChunked 或 EventSource polyfill 接收 token 流。
     */
    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> streamChat(@Valid @RequestBody ChatReq req) {
        return weChatChatService.streamChat(req);
    }
}
