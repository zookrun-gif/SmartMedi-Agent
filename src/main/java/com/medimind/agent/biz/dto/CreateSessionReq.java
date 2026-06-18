package com.medimind.agent.biz.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 创建新聊天会话请求。
 */
public record CreateSessionReq(
        /** 微信用户OpenID。 */
        @NotBlank String openId
) {
}
