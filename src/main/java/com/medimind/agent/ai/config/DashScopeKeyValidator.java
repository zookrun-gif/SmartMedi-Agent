package com.medimind.agent.ai.config;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class DashScopeKeyValidator {

    @Value("${langchain4j.dashscope.streaming-chat-model.api-key:}")
    private String apiKey;

    @PostConstruct
    public void validate() {
        if (apiKey == null || apiKey.isBlank()) {
            log.error("百炼API密钥未配置，请在环境变量DASHSCOPE_API_KEY或配置文件中设置有效密钥");
            return;
        }
        if (!apiKey.startsWith("sk-")) {
            log.error("百炼API密钥格式异常，应以sk-开头，当前前缀={}", apiKey.substring(0, Math.min(4, apiKey.length())));
            return;
        }
        String masked = apiKey.substring(0, Math.min(7, apiKey.length())) + "****"
                + apiKey.substring(Math.max(apiKey.length() - 4, 7));
        log.info("百炼API密钥已加载：{}", masked);
        log.info("当前模型：qwen-plus（文本接口，支持工具调用）。qwen3.5-plus 需多模态端点，当前 SDK 版本不兼容。");
    }
}
