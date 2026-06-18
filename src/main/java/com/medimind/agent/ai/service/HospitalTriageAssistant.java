package com.medimind.agent.ai.service;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.TokenStream;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;
import dev.langchain4j.service.spring.AiService;

@AiService(
        streamingChatModel = "qwenStreamingChatModel",
        tools = {"departmentQueryTool", "slotQueryTool", "bookingAgentTool", "bookingQueryTool"}
)
public interface HospitalTriageAssistant {

    @SystemMessage(fromResource = "prompts/triage-nurse-system.txt")
    TokenStream chat(@MemoryId String sessionId, @UserMessage String userMessage, @V("userId") String userId, @V("patientName") String patientName, @V("patientPhone") String patientPhone, @V("currentDate") String currentDate);
}
