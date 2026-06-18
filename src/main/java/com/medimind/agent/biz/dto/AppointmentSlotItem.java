package com.medimind.agent.biz.dto;

public record AppointmentSlotItem(
        Long slotId,
        Long doctorId,
        String doctorName,
        Long deptId,
        String deptName,
        String appointmentDate,
        String timeSlot,
        Integer availableQuota,
        Integer feeCents
) {
}
