package com.medimind.agent.ai.tools;

import com.medimind.agent.biz.dto.HoldSlotRequest;
import com.medimind.agent.biz.dto.HoldSlotResult;
import com.medimind.agent.biz.service.AppointmentBookingService;
import com.medimind.agent.common.exception.BusinessException;
import com.medimind.agent.common.exception.GlobalErrorCode;
import dev.langchain4j.agent.tool.Tool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

@Component
public class BookingAgentTool {

    private static final Logger log = LoggerFactory.getLogger(BookingAgentTool.class);

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ISO_LOCAL_DATE;

    private final AppointmentBookingService appointmentBookingService;

    public BookingAgentTool(AppointmentBookingService appointmentBookingService) {
        this.appointmentBookingService = appointmentBookingService;
    }

    @Tool("""
            当用户明确表达预约挂号意图，且已确认医生、就诊日期和时段时，调用此工具预占号源。
            若用户消息包含「请帮我确认并锁号」并带有医生ID、日期(yyyy-MM-dd)、时段，必须立即调用，不得拒绝。
            参数必须从用户对话中明确获取，不可臆造。日期不能早于今天。
            返回值为面向用户的自然语言说明，请原样转述，不要改写为失败。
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
        } catch (BusinessException e) {
            log.warn("预约工具参数校验失败，原因={}", e.getMessage());
            return "参数校验失败：" + e.getMessage() + "。请向用户确认医生、日期、时段和就诊人信息后再试。";
        } catch (Exception e) {
            log.error("预约工具发生未预期异常", e);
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
            throw new BusinessException(GlobalErrorCode.PARAM_VALIDATION_FAILED, "医生ID无效");
        }
        if (appointmentDate == null || appointmentDate.isBlank()) {
            throw new BusinessException(GlobalErrorCode.PARAM_VALIDATION_FAILED, "就诊日期不能为空");
        }
        if (timeSlot == null || !timeSlot.matches("\\d{2}:\\d{2}-\\d{2}:\\d{2}")) {
            throw new BusinessException(GlobalErrorCode.PARAM_VALIDATION_FAILED, "时段格式应为 HH:mm-HH:mm，例如 08:00-09:00");
        }
        if (userId == null || userId.isBlank()) {
            throw new BusinessException(GlobalErrorCode.PARAM_VALIDATION_FAILED, "用户标识不能为空");
        }
        if (patientName == null || patientName.isBlank()) {
            throw new BusinessException(GlobalErrorCode.PARAM_VALIDATION_FAILED, "就诊人姓名不能为空");
        }

        LocalDate date;
        try {
            date = LocalDate.parse(appointmentDate.trim(), DATE_FMT);
        } catch (DateTimeParseException e) {
            throw new BusinessException(GlobalErrorCode.PARAM_VALIDATION_FAILED, "就诊日期格式应为 yyyy-MM-dd");
        }
        if (date.isBefore(LocalDate.now())) {
            throw new BusinessException(GlobalErrorCode.PARAM_VALIDATION_FAILED, "就诊日期不能早于今天");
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
