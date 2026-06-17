package com.medimind.agent.biz.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.time.LocalDate;

public record HoldSlotRequest(
        @NotNull Long doctorId,
        @NotNull LocalDate appointmentDate,
        @NotBlank @Pattern(regexp = "\\d{2}:\\d{2}-\\d{2}:\\d{2}") String timeSlot,
        @NotBlank String userId,
        @NotBlank String patientName,
        String patientPhone
) {
}
