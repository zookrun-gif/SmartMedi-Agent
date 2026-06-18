package com.medimind.agent.ai.tools;

import com.medimind.agent.biz.dto.AppointmentSlotItem;
import com.medimind.agent.biz.dto.ListSlotsReq;
import com.medimind.agent.biz.service.AppointmentSlotQueryService;
import dev.langchain4j.agent.tool.Tool;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

@Component
@RequiredArgsConstructor
public class SlotQueryTool {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ISO_LOCAL_DATE;

    private final AppointmentSlotQueryService appointmentSlotQueryService;

    @Tool("""
            查询指定科室、指定日期的可预约号源。当用户选定科室和日期后，或询问某科某天有哪些医生/时段时调用。
            返回值为数据库真实号源，请据此向用户展示可选项，不得编造医生、时段或余号。
            """)
    public String listAvailableSlots(Long deptId, String appointmentDate) {
        try {
            if (deptId == null || deptId <= 0) {
                return "科室ID无效，请先确认用户选择的科室。";
            }
            if (appointmentDate == null || appointmentDate.isBlank()) {
                return "就诊日期不能为空，请引导用户选择日期。";
            }

            LocalDate date = LocalDate.parse(appointmentDate.trim(), DATE_FMT);
            if (date.isBefore(LocalDate.now())) {
                return "就诊日期不能早于今天，请引导用户重新选择日期。";
            }

            List<AppointmentSlotItem> slots = appointmentSlotQueryService.listAvailableSlots(
                    new ListSlotsReq(deptId, date)
            );
            if (slots.isEmpty()) {
                return "该科室在 " + appointmentDate + " 暂无可预约号源，请引导用户更换日期或其他科室。";
            }

            StringBuilder sb = new StringBuilder("可预约号源如下：\n");
            for (AppointmentSlotItem slot : slots) {
                sb.append("- 号源ID=").append(slot.slotId())
                        .append("，医生ID=").append(slot.doctorId())
                        .append("，医生=").append(slot.doctorName())
                        .append("，科室=").append(slot.deptName())
                        .append("，日期=").append(slot.appointmentDate())
                        .append("，时段=").append(slot.timeSlot())
                        .append("，剩余=").append(slot.availableQuota())
                        .append("，挂号费=").append(String.format("%.2f元", slot.feeCents() / 100.0))
                        .append('\n');
            }
            return sb.toString().trim();
        } catch (DateTimeParseException e) {
            return "日期格式应为 yyyy-MM-dd，请引导用户重新选择。";
        } catch (Exception e) {
            return "查询号源失败，请引导用户稍后重试。";
        }
    }
}
