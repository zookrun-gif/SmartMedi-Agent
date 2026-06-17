package com.medimind.agent.biz.dto;

public record HoldSlotResult(
        boolean success,
        String message,
        String bookingNo,
        Long slotId,
        String doctorName,
        String deptName,
        String appointmentDate,
        String timeSlot,
        Integer feeCents
) {

    public static HoldSlotResult success(String message, String bookingNo, Long slotId,
                                         String doctorName, String deptName,
                                         String appointmentDate, String timeSlot, Integer feeCents) {
        return new HoldSlotResult(true, message, bookingNo, slotId, doctorName, deptName,
                appointmentDate, timeSlot, feeCents);
    }

    public static HoldSlotResult failure(String message) {
        return new HoldSlotResult(false, message, null, null, null, null, null, null, null);
    }
}
