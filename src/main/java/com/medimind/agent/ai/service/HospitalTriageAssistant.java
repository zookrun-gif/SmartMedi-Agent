package com.medimind.agent.ai.service;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.spring.AiService;
import reactor.core.publisher.Flux;

@AiService
public interface HospitalTriageAssistant {

    @SystemMessage(fromResource = "prompts/triage-nurse-system.txt")
    Flux<String> chat(@MemoryId String sessionId, @UserMessage String userMessage);
}
