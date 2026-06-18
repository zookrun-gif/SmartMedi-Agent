package com.medimind.agent.integration.booking.controller;

import com.medimind.agent.biz.dto.ConfirmBookingReq;
import com.medimind.agent.biz.dto.HoldSlotRequest;
import com.medimind.agent.biz.dto.HoldSlotResult;
import com.medimind.agent.biz.service.AppointmentBookingService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/booking")
public class BookingHoldController {

    private static final Logger log = LoggerFactory.getLogger(BookingHoldController.class);

    private final AppointmentBookingService appointmentBookingService;

    public BookingHoldController(AppointmentBookingService appointmentBookingService) {
        this.appointmentBookingService = appointmentBookingService;
    }

    /**
     * 前端点选确认后直接锁号，不经过大模型，避免 AI 编造日期/规则导致预约失败。
     */
    @PostMapping("/hold")
    public HoldSlotResult holdSlot(@Valid @RequestBody HoldSlotRequest req) {
        log.info("收到前端直接锁号请求，医生ID={}，就诊日期={}，时段={}，用户ID={}",
                req.doctorId(), req.appointmentDate(), req.timeSlot(), req.userId());
        return appointmentBookingService.holdSlot(req);
    }

    /**
     * 用户完成预占后确认挂号，将预约状态从HOLD推进到CONFIRMED。
     */
    @PostMapping("/confirm")
    public HoldSlotResult confirmBooking(@Valid @RequestBody ConfirmBookingReq req) {
        log.info("收到确认挂号请求，预约单号={}，用户ID={}", req.bookingNo(), req.userId());
        return appointmentBookingService.confirmBooking(req);
    }
}
