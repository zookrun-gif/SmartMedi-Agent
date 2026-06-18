package com.medimind.agent.integration.wechat.service;

import com.medimind.agent.ai.client.TriageChatClient;
import com.medimind.agent.ai.service.SessionTitleService;
import com.medimind.agent.biz.service.ChatSessionService;
import com.medimind.agent.common.logging.ReactiveMdc;
import com.medimind.agent.integration.wechat.dto.ChatReq;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.time.LocalDate;

@Service
public class WeChatChatService {

    private static final Logger log = LoggerFactory.getLogger(WeChatChatService.class);

    private final TriageChatClient triageChatClient;
    private final ChatSessionService chatSessionService;
    private final SessionTitleService sessionTitleService;

    public WeChatChatService(
            TriageChatClient triageChatClient,
            ChatSessionService chatSessionService,
            SessionTitleService sessionTitleService
    ) {
        this.triageChatClient = triageChatClient;
        this.chatSessionService = chatSessionService;
        this.sessionTitleService = sessionTitleService;
    }

    public Flux<ServerSentEvent<String>> streamChat(ChatReq req) {
        chatSessionService.requireOwnedSession(req.sessionId(), req.openId());
        log.info("开始流式对话，会话ID={}，用户OpenID={}，用户消息长度={}", req.sessionId(), req.openId(), req.message().length());

        String currentDate = LocalDate.now().toString();
        StringBuilder aiReply = new StringBuilder();

        return Flux.deferContextual(contextView -> {
                    ReactiveMdc.putContext(contextView);
                    return triageChatClient.streamChat(req, currentDate);
                })
                .doOnNext(aiReply::append)
                .contextWrite(ReactiveMdc.enrichChatContext(req.sessionId(), req.openId()))
                .map(token -> ServerSentEvent.<String>builder()
                        .event("message")
                        .data(token)
                        .build())
                .concatWith(Flux.just(ServerSentEvent.<String>builder()
                        .event("done")
                        .data("[DONE]")
                        .build()))
                .doOnComplete(() -> {
                    chatSessionService.touchSession(req.sessionId(), req.openId());
                    sessionTitleService.generateTitleIfNeededAsync(
                            req.sessionId(),
                            req.openId(),
                            req.message(),
                            aiReply.toString()
                    );
                    log.info("流式对话完成，会话ID={}，用户OpenID={}", req.sessionId(), req.openId());
                })
                .doFinally(signal -> ReactiveMdc.clear())
                .onErrorResume(ex -> {
                    log.error("流式对话失败，会话ID={}，用户OpenID={}", req.sessionId(), req.openId(), ex);
                    return Flux.just(ServerSentEvent.<String>builder()
                            .event("error")
                            .data(resolveErrorMessage(ex))
                            .build());
                });
    }

    private String resolveErrorMessage(Throwable ex) {
        String message = ex.getMessage();
        if (message == null) {
            return "抱歉，服务暂时不可用，请稍后重试。";
        }
        if (message.contains("InvalidApiKey") || message.contains("Invalid API-key")) {
            return "抱歉，AI 服务 API Key 无效。请到阿里云百炼控制台重新创建 Key 并配置 DASHSCOPE_API_KEY（与免费额度无关）。";
        }
        if (message.contains("url error") || message.contains("InvalidParameter")) {
            return "抱歉，AI 模型配置不兼容。当前应使用 qwen-plus，请勿使用 qwen3.5-plus（需多模态接口）。";
        }
        if (message.contains("Access denied") || message.contains("403") || message.contains("overdue-payment")) {
            return "抱歉，AI 服务账户异常，请检查阿里云百炼平台账户状态或 API Key 是否有效。";
        }
        return "抱歉，服务暂时不可用，请稍后重试。";
    }
}
