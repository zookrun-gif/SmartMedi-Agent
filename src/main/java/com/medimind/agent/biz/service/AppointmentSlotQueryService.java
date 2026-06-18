package com.medimind.agent.biz.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.medimind.agent.biz.dto.AppointmentSlotItem;
import com.medimind.agent.biz.dto.ListSlotsReq;
import com.medimind.agent.biz.entity.Department;
import com.medimind.agent.biz.entity.DoctorAppointmentSlot;
import com.medimind.agent.biz.mapper.DoctorAppointmentSlotMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AppointmentSlotQueryService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ISO_LOCAL_DATE;

    private final DoctorAppointmentSlotMapper slotMapper;
    private final DepartmentService departmentService;

    public List<AppointmentSlotItem> listAvailableSlots(ListSlotsReq req) {
        Department department = departmentService.findById(req.deptId());
        String deptName = department != null ? department.getDeptName() : "未知科室";

        LambdaQueryWrapper<DoctorAppointmentSlot> query = new LambdaQueryWrapper<DoctorAppointmentSlot>()
                .eq(DoctorAppointmentSlot::getDeptId, req.deptId())
                .eq(DoctorAppointmentSlot::getAppointmentDate, req.appointmentDate())
                .eq(DoctorAppointmentSlot::getStatus, 1)
                .gt(DoctorAppointmentSlot::getAvailableQuota, 0)
                .orderByAsc(DoctorAppointmentSlot::getTimeSlot)
                .orderByAsc(DoctorAppointmentSlot::getDoctorName);

        return slotMapper.selectList(query).stream()
                .map(slot -> toItem(slot, deptName))
                .toList();
    }

    private AppointmentSlotItem toItem(DoctorAppointmentSlot slot, String deptName) {
        return new AppointmentSlotItem(
                slot.getId(),
                slot.getDoctorId(),
                slot.getDoctorName(),
                slot.getDeptId(),
                deptName,
                slot.getAppointmentDate().format(DATE_FMT),
                slot.getTimeSlot(),
                slot.getAvailableQuota(),
                slot.getFeeCents()
        );
    }
}
