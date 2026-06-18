package com.medimind.agent.ai.service;

import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;
import dev.langchain4j.service.spring.AiService;

@AiService(chatModel = "qwenChatModel")
public interface SessionTitleAssistant {

    @UserMessage("""
            请根据以下对话内容，生成一个4到10个字以内的简短主题标题，不要带标点符号。
            只返回标题，不要解释。

            用户：{{userMessage}}
            AI：{{aiMessage}}
            """)
    String generateTitle(@V("userMessage") String userMessage, @V("aiMessage") String aiMessage);
}
