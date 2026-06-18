package com.medimind.agent.integration.wechat.dto;

import jakarta.validation.constraints.NotBlank;

public record ChatReq(
        @NotBlank String sessionId,
        @NotBlank String openId,
        @NotBlank String message,
        String patientName,
        String patientPhone
) {
}
