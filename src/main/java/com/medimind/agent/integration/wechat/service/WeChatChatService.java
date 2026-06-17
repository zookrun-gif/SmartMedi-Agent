package com.medimind.agent.integration.wechat.service;

import com.medimind.agent.ai.service.HospitalTriageAssistant;
import com.medimind.agent.integration.wechat.dto.ChatReq;
import lombok.RequiredArgsConstructor;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

@Service
@RequiredArgsConstructor
public class WeChatChatService {

    private final HospitalTriageAssistant hospitalTriageAssistant;

    public Flux<ServerSentEvent<String>> streamChat(ChatReq req) {
        String enrichedMessage = enrichMessage(req);
        return hospitalTriageAssistant.chat(req.sessionId(), enrichedMessage)
                .map(token -> ServerSentEvent.<String>builder()
                        .event("message")
                        .data(token)
                        .build())
                .concatWith(Flux.just(ServerSentEvent.<String>builder()
                        .event("done")
                        .data("[DONE]")
                        .build()))
                .onErrorResume(ex -> Flux.just(
                        ServerSentEvent.<String>builder()
                                .event("error")
                                .data("抱歉，服务暂时不可用，请稍后重试。")
                                .build()
                ));
    }

    private String enrichMessage(ChatReq req) {
        StringBuilder sb = new StringBuilder(req.message());
        sb.append("\n\n[系统上下文] userId=").append(req.userId());
        if (req.patientName() != null && !req.patientName().isBlank()) {
            sb.append(", patientName=").append(req.patientName());
        }
        if (req.patientPhone() != null && !req.patientPhone().isBlank()) {
            sb.append(", patientPhone=").append(req.patientPhone());
        }
        return sb.toString();
    }
}
