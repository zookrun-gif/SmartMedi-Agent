package com.medimind.agent.ai.tools;

import com.medimind.agent.biz.dto.HoldSlotRequest;
import com.medimind.agent.biz.dto.HoldSlotResult;
import com.medimind.agent.biz.service.AppointmentBookingService;
import dev.langchain4j.agent.tool.Tool;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

@Slf4j
@Component
@RequiredArgsConstructor
public class BookingAgentTool {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ISO_LOCAL_DATE;

    private final AppointmentBookingService appointmentBookingService;

    @Tool("""
            当用户明确表达预约挂号意图，且已确认医生、就诊日期和时段时，调用此工具预占号源。
            参数必须从用户对话中明确获取，不可臆造。
            返回值为面向用户的自然语言说明，请直接转述给用户。
            """)
    public String holdAppointmentSlot(
            Long doctorId,
            String appointmentDate,
            String timeSlot,
            String userId,
            String patientName,
            String patientPhone
    ) {
        try {
            HoldSlotRequest request = validateAndBuild(doctorId, appointmentDate, timeSlot, userId, patientName, patientPhone);
            HoldSlotResult result = appointmentBookingService.holdSlot(request);
            if (!result.success()) {
                return result.message();
            }
            return String.format(
                    "%s 预约单号：%s；医生：%s（%s）；就诊时间：%s %s；挂号费：%.2f 元。",
                    result.message(),
                    result.bookingNo(),
                    result.doctorName(),
                    result.deptName(),
                    result.appointmentDate(),
                    result.timeSlot(),
                    result.feeCents() / 100.0
            );
        } catch (IllegalArgumentException e) {
            log.warn("Invalid tool parameters: {}", e.getMessage());
            return "参数校验失败：" + e.getMessage() + "。请向用户确认医生、日期、时段和就诊人信息后再试。";
        } catch (Exception e) {
            log.error("BookingAgentTool unexpected error", e);
            return "抱歉，当前该诊室排队人数较多，请引导用户重新尝试。";
        }
    }

    private HoldSlotRequest validateAndBuild(
            Long doctorId,
            String appointmentDate,
            String timeSlot,
            String userId,
            String patientName,
            String patientPhone
    ) {
        if (doctorId == null || doctorId <= 0) {
            throw new IllegalArgumentException("医生ID无效");
        }
        if (appointmentDate == null || appointmentDate.isBlank()) {
            throw new IllegalArgumentException("就诊日期不能为空");
        }
        if (timeSlot == null || !timeSlot.matches("\\d{2}:\\d{2}-\\d{2}:\\d{2}")) {
            throw new IllegalArgumentException("时段格式应为 HH:mm-HH:mm，例如 08:00-09:00");
        }
        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("用户标识不能为空");
        }
        if (patientName == null || patientName.isBlank()) {
            throw new IllegalArgumentException("就诊人姓名不能为空");
        }

        LocalDate date;
        try {
            date = LocalDate.parse(appointmentDate.trim(), DATE_FMT);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("就诊日期格式应为 yyyy-MM-dd");
        }
        if (date.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("就诊日期不能早于今天");
        }

        return new HoldSlotRequest(
                doctorId,
                date,
                timeSlot.trim(),
                userId.trim(),
                patientName.trim(),
                patientPhone != null ? patientPhone.trim() : null
        );
    }
}
