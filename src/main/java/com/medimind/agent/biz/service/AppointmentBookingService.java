package com.medimind.agent.biz.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.medimind.agent.biz.config.BookingProperties;
import com.medimind.agent.biz.dto.HoldSlotRequest;
import com.medimind.agent.biz.dto.HoldSlotResult;
import com.medimind.agent.biz.entity.AppointmentBooking;
import com.medimind.agent.biz.entity.Department;
import com.medimind.agent.biz.entity.DoctorAppointmentSlot;
import com.medimind.agent.biz.enums.BookingStatus;
import com.medimind.agent.biz.mapper.AppointmentBookingMapper;
import com.medimind.agent.biz.mapper.DepartmentMapper;
import com.medimind.agent.biz.mapper.DoctorAppointmentSlotMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RBucket;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class AppointmentBookingService {

    private static final String LOCK_KEY_PREFIX = "medimind:slot:lock:";
    private static final String HOLD_KEY_PREFIX = "medimind:slot:hold:";
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ISO_LOCAL_DATE;

    private final RedissonClient redissonClient;
    private final BookingProperties bookingProperties;
    private final DoctorAppointmentSlotMapper slotMapper;
    private final AppointmentBookingMapper bookingMapper;
    private final DepartmentMapper departmentMapper;

    public HoldSlotResult holdSlot(HoldSlotRequest request) {
        String lockKey = buildLockKey(request.doctorId(), request.appointmentDate().toString(), request.timeSlot());
        RLock lock = redissonClient.getLock(lockKey);

        boolean acquired = false;
        try {
            acquired = lock.tryLock(
                    bookingProperties.getLockWaitSeconds(),
                    bookingProperties.getLockLeaseSeconds(),
                    TimeUnit.SECONDS
            );
            if (!acquired) {
                return HoldSlotResult.failure("抱歉，当前该诊室排队人数较多，请引导用户稍后重新尝试。");
            }
            return doHoldSlot(request);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("Interrupted while acquiring slot lock: {}", lockKey, e);
            return HoldSlotResult.failure("抱歉，系统繁忙，请引导用户稍后重新尝试。");
        } catch (Exception e) {
            log.error("Failed to hold slot for doctor={}, date={}, slot={}",
                    request.doctorId(), request.appointmentDate(), request.timeSlot(), e);
            return HoldSlotResult.failure("抱歉，当前该诊室排队人数较多，请引导用户重新尝试。");
        } finally {
            if (acquired && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    @Transactional(rollbackFor = Exception.class)
    protected HoldSlotResult doHoldSlot(HoldSlotRequest request) {
        LambdaQueryWrapper<DoctorAppointmentSlot> slotQuery = new LambdaQueryWrapper<DoctorAppointmentSlot>()
                .eq(DoctorAppointmentSlot::getDoctorId, request.doctorId())
                .eq(DoctorAppointmentSlot::getAppointmentDate, request.appointmentDate())
                .eq(DoctorAppointmentSlot::getTimeSlot, request.timeSlot())
                .eq(DoctorAppointmentSlot::getStatus, 1);

        DoctorAppointmentSlot slot = slotMapper.selectOne(slotQuery);
        if (slot == null) {
            return HoldSlotResult.failure("抱歉，未找到该医生在指定日期时段的号源，请引导用户更换时间或医生。");
        }
        if (slot.getAvailableQuota() == null || slot.getAvailableQuota() <= 0) {
            return HoldSlotResult.failure("抱歉，该时段号源已满，请引导用户选择其他时段。");
        }

        String holdCacheKey = buildHoldKey(slot.getId());
        RBucket<String> holdBucket = redissonClient.getBucket(holdCacheKey);
        if (holdBucket.isExists()) {
            return HoldSlotResult.failure("抱歉，该号源正在被其他用户预占，请引导用户选择其他时段。");
        }

        Department department = departmentMapper.selectById(slot.getDeptId());
        String deptName = department != null ? department.getDeptName() : "未知科室";

        slot.setAvailableQuota(slot.getAvailableQuota() - 1);
        int updated = slotMapper.updateById(slot);
        if (updated == 0) {
            return HoldSlotResult.failure("抱歉，号源状态已变更，请引导用户重新选择时段。");
        }

        LocalDateTime holdExpireAt = LocalDateTime.now().plusMinutes(bookingProperties.getHoldTtlMinutes());
        String bookingNo = generateBookingNo();

        AppointmentBooking booking = new AppointmentBooking();
        booking.setBookingNo(bookingNo);
        booking.setUserId(request.userId());
        booking.setPatientName(request.patientName());
        booking.setPatientPhone(request.patientPhone());
        booking.setDoctorId(slot.getDoctorId());
        booking.setDoctorName(slot.getDoctorName());
        booking.setDeptId(slot.getDeptId());
        booking.setDeptName(deptName);
        booking.setSlotId(slot.getId());
        booking.setAppointmentDate(slot.getAppointmentDate());
        booking.setTimeSlot(slot.getTimeSlot());
        booking.setFeeCents(slot.getFeeCents());
        booking.setStatus(BookingStatus.HOLD.getCode());
        booking.setHoldExpireAt(holdExpireAt);
        bookingMapper.insert(booking);

        holdBucket.set(bookingNo, Duration.ofMinutes(bookingProperties.getHoldTtlMinutes()));

        return HoldSlotResult.success(
                "号源预占成功，请在 " + bookingProperties.getHoldTtlMinutes() + " 分钟内完成确认。",
                bookingNo,
                slot.getId(),
                slot.getDoctorName(),
                deptName,
                slot.getAppointmentDate().format(DATE_FMT),
                slot.getTimeSlot(),
                slot.getFeeCents()
        );
    }

    private String buildLockKey(Long doctorId, String date, String timeSlot) {
        return LOCK_KEY_PREFIX + doctorId + ":" + date + ":" + timeSlot;
    }

    private String buildHoldKey(Long slotId) {
        return HOLD_KEY_PREFIX + slotId;
    }

    private String generateBookingNo() {
        return "BK" + System.currentTimeMillis() + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }
}
