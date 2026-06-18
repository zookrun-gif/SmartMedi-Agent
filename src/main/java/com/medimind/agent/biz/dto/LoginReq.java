package com.medimind.agent.biz.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 用户登录请求。
 */
public record LoginReq(
        /** 微信用户OpenID。 */
        @NotBlank String openId,

        /** 就诊人姓名。 */
        @NotBlank String patientName,

        /** 就诊人手机号。 */
        String patientPhone
) {
}
