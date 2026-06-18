package com.medimind.agent.biz.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record ListSlotsReq(
        @NotNull Long deptId,
        @NotNull LocalDate appointmentDate
) {
}
