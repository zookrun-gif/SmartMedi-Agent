package com.medimind.agent.biz.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 查询用户历史会话列表请求。
 */
public record ListSessionsReq(
        /** 微信用户OpenID。 */
        @NotBlank String openId
) {
}
