package com.medimind.agent.integration.booking.controller;

import com.medimind.agent.biz.dto.AppointmentSlotItem;
import com.medimind.agent.biz.dto.ConfirmedBookingItem;
import com.medimind.agent.biz.dto.DepartmentItem;
import com.medimind.agent.biz.dto.ListConfirmedBookingsReq;
import com.medimind.agent.biz.dto.ListSlotsReq;
import com.medimind.agent.biz.entity.AppointmentBooking;
import com.medimind.agent.biz.service.AppointmentBookingService;
import com.medimind.agent.biz.service.AppointmentSlotQueryService;
import com.medimind.agent.biz.service.DepartmentService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/booking")
public class BookingQueryController {

    private static final Logger log = LoggerFactory.getLogger(BookingQueryController.class);

    private final DepartmentService departmentService;
    private final AppointmentSlotQueryService appointmentSlotQueryService;
    private final AppointmentBookingService appointmentBookingService;

    public BookingQueryController(
            DepartmentService departmentService,
            AppointmentSlotQueryService appointmentSlotQueryService,
            AppointmentBookingService appointmentBookingService
    ) {
        this.departmentService = departmentService;
        this.appointmentSlotQueryService = appointmentSlotQueryService;
        this.appointmentBookingService = appointmentBookingService;
    }

    @PostMapping("/departments")
    public List<DepartmentItem> listDepartments() {
        List<DepartmentItem> departments = departmentService.listActiveDepartments();
        log.info("查询可预约科室列表完成，数量={}", departments.size());
        return departments;
    }

    @PostMapping("/slots")
    public List<AppointmentSlotItem> listSlots(@Valid @RequestBody ListSlotsReq req) {
        List<AppointmentSlotItem> slots = appointmentSlotQueryService.listAvailableSlots(req);
        log.info("查询科室号源完成，科室ID={}，就诊日期={}，可约号源数量={}", req.deptId(), req.appointmentDate(), slots.size());
        return slots;
    }

    @PostMapping("/confirmed/list")
    public List<ConfirmedBookingItem> listConfirmedBookings(@Valid @RequestBody ListConfirmedBookingsReq req) {
        List<AppointmentBooking> bookings = appointmentBookingService.listConfirmedBookings(
                req.userId(),
                req.patientName(),
                req.patientPhone()
        );
        log.info("查询已确认预约记录完成，用户ID={}，数量={}", req.userId(), bookings.size());
        return bookings.stream()
                .map(booking -> new ConfirmedBookingItem(
                        booking.getBookingNo(),
                        booking.getPatientName(),
                        booking.getPatientPhone(),
                        booking.getDeptName(),
                        booking.getDoctorName(),
                        booking.getAppointmentDate().toString(),
                        booking.getTimeSlot(),
                        booking.getFeeCents()
                ))
                .toList();
    }
}
