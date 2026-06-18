package com.medimind.agent.biz.dto;

/**
 * 用户登录结果。
 */
public record LoginResult(
        /** 是否登录成功。 */
        boolean loggedIn,

        /** 微信用户OpenID。 */
        String openId,

        /** 就诊人姓名。 */
        String patientName,

        /** 就诊人手机号。 */
        String patientPhone,

        /** 中文提示信息。 */
        String message
) {
}
