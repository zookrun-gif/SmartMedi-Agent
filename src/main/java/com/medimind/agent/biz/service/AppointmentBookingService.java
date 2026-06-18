package com.medimind.agent.biz.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.medimind.agent.biz.config.BookingProperties;
import com.medimind.agent.biz.dto.ConfirmBookingReq;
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
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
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
    private final TransactionTemplate transactionTemplate;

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
            HoldSlotResult result = transactionTemplate.execute(status -> doHoldSlot(request));
            return result == null ? HoldSlotResult.failure("抱歉，预占号源失败，请稍后重试。") : result;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("获取号源分布式锁时线程被中断，锁Key={}", lockKey, e);
            return HoldSlotResult.failure("抱歉，系统繁忙，请引导用户稍后重新尝试。");
        } catch (DuplicateKeyException e) {
            log.warn("重复预约被数据库唯一约束拦截，医生ID={}，就诊日期={}，时段={}，用户ID={}",
                    request.doctorId(), request.appointmentDate(), request.timeSlot(), request.userId(), e);
            return HoldSlotResult.failure("您已经预约或预占过该就诊时段，请勿重复预约。");
        } catch (Exception e) {
            log.error("预占号源失败，医生ID={}，就诊日期={}，时段={}",
                    request.doctorId(), request.appointmentDate(), request.timeSlot(), e);
            if (isRedisFailure(e)) {
                return HoldSlotResult.failure("抱歉，预约缓存服务暂时不可用，请稍后重试或联系人工窗口。");
            }
            return HoldSlotResult.failure("抱歉，当前该诊室排队人数较多，请引导用户重新尝试。");
        } finally {
            if (acquired && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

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

        HoldSlotResult duplicateResult = checkDuplicateBooking(request, slot);
        if (duplicateResult != null) {
            return duplicateResult;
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

    private HoldSlotResult checkDuplicateBooking(HoldSlotRequest request, DoctorAppointmentSlot slot) {
        AppointmentBooking existing = bookingMapper.selectOne(new LambdaQueryWrapper<AppointmentBooking>()
                .eq(AppointmentBooking::getUserId, request.userId())
                .eq(AppointmentBooking::getPatientName, request.patientName())
                .eq(AppointmentBooking::getAppointmentDate, slot.getAppointmentDate())
                .eq(AppointmentBooking::getTimeSlot, slot.getTimeSlot())
                .in(AppointmentBooking::getStatus, BookingStatus.HOLD.getCode(), BookingStatus.CONFIRMED.getCode())
                .orderByDesc(AppointmentBooking::getCreatedAt)
                .last("LIMIT 1"));
        if (existing == null) {
            return null;
        }

        if (BookingStatus.HOLD.getCode().equals(existing.getStatus())
                && existing.getHoldExpireAt() != null
                && existing.getHoldExpireAt().isBefore(LocalDateTime.now())) {
            expireBookingAndReleaseSlot(existing);
            return null;
        }

        if (BookingStatus.CONFIRMED.getCode().equals(existing.getStatus())) {
            log.info("用户重复预约已确认就诊时段，用户ID={}，就诊人={}，预约单号={}，号源ID={}",
                    request.userId(), request.patientName(), existing.getBookingNo(), existing.getSlotId());
            return toResult("您已经确认过该就诊时段的挂号，请勿重复预约。", existing);
        }

        log.info("用户重复预占同一就诊时段，用户ID={}，就诊人={}，预约单号={}，号源ID={}",
                request.userId(), request.patientName(), existing.getBookingNo(), existing.getSlotId());
        return toResult("您已经预占过该就诊时段，请先完成确认或等待预占过期后再操作。", existing);
    }

    @Transactional(rollbackFor = Exception.class)
    public HoldSlotResult confirmBooking(ConfirmBookingReq request) {
        AppointmentBooking booking = bookingMapper.selectOne(new LambdaQueryWrapper<AppointmentBooking>()
                .eq(AppointmentBooking::getBookingNo, request.bookingNo())
                .eq(AppointmentBooking::getUserId, request.userId())
                .last("LIMIT 1"));

        if (booking == null) {
            return HoldSlotResult.failure("未找到该预约单，请确认预约单号是否正确。");
        }
        if (BookingStatus.CONFIRMED.getCode().equals(booking.getStatus())) {
            return toResult("该预约单已确认，请勿重复操作。", booking);
        }
        if (!BookingStatus.HOLD.getCode().equals(booking.getStatus())) {
            return HoldSlotResult.failure("该预约单当前状态不可确认，请重新选择号源。");
        }
        if (booking.getHoldExpireAt() != null && booking.getHoldExpireAt().isBefore(LocalDateTime.now())) {
            expireBookingAndReleaseSlot(booking);
            return HoldSlotResult.failure("该预约单已超过预占时间，号源已释放，请重新选择号源。");
        }

        int updated = bookingMapper.update(null, new LambdaUpdateWrapper<AppointmentBooking>()
                .eq(AppointmentBooking::getId, booking.getId())
                .eq(AppointmentBooking::getStatus, BookingStatus.HOLD.getCode())
                .set(AppointmentBooking::getStatus, BookingStatus.CONFIRMED.getCode())
                .set(AppointmentBooking::getConfirmedAt, LocalDateTime.now()));
        if (updated == 0) {
            return HoldSlotResult.failure("该预约单状态已变化，请刷新后重试。");
        }

        deleteHoldKeyQuietly(booking.getSlotId());
        booking.setStatus(BookingStatus.CONFIRMED.getCode());
        booking.setConfirmedAt(LocalDateTime.now());
        log.info("确认预约成功，预约单号={}，用户ID={}", booking.getBookingNo(), booking.getUserId());
        return toResult("挂号确认成功，请按预约时间到院就诊。", booking);
    }

    private void expireBookingAndReleaseSlot(AppointmentBooking booking) {
        int updated = bookingMapper.update(null, new LambdaUpdateWrapper<AppointmentBooking>()
                .eq(AppointmentBooking::getId, booking.getId())
                .eq(AppointmentBooking::getStatus, BookingStatus.HOLD.getCode())
                .set(AppointmentBooking::getStatus, BookingStatus.EXPIRED.getCode()));
        if (updated == 0) {
            return;
        }

        DoctorAppointmentSlot slot = slotMapper.selectById(booking.getSlotId());
        if (slot != null) {
            slot.setAvailableQuota(slot.getAvailableQuota() == null ? 1 : slot.getAvailableQuota() + 1);
            slotMapper.updateById(slot);
        }
        deleteHoldKeyQuietly(booking.getSlotId());
        log.info("预约单预占超时并释放号源，预约单号={}，号源ID={}", booking.getBookingNo(), booking.getSlotId());
    }

    private void deleteHoldKeyQuietly(Long slotId) {
        try {
            redissonClient.getBucket(buildHoldKey(slotId)).delete();
        } catch (Exception e) {
            log.warn("清理号源预占缓存失败，号源ID={}", slotId, e);
        }
    }

    private HoldSlotResult toResult(String message, AppointmentBooking booking) {
        return HoldSlotResult.success(
                message,
                booking.getBookingNo(),
                booking.getSlotId(),
                booking.getDoctorName(),
                booking.getDeptName(),
                booking.getAppointmentDate().format(DATE_FMT),
                booking.getTimeSlot(),
                booking.getFeeCents()
        );
    }

    public List<AppointmentBooking> listConfirmedBookings(String userId, String patientName, String patientPhone) {
        LambdaQueryWrapper<AppointmentBooking> query = new LambdaQueryWrapper<AppointmentBooking>()
                .eq(AppointmentBooking::getUserId, userId)
                .eq(AppointmentBooking::getStatus, BookingStatus.CONFIRMED.getCode())
                .orderByDesc(AppointmentBooking::getConfirmedAt)
                .orderByDesc(AppointmentBooking::getCreatedAt);
        if (patientName != null && !patientName.isBlank()) {
            query.eq(AppointmentBooking::getPatientName, patientName.trim());
        }
        if (patientPhone != null && !patientPhone.isBlank()) {
            query.eq(AppointmentBooking::getPatientPhone, patientPhone.trim());
        }
        return bookingMapper.selectList(query);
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

    private boolean isRedisFailure(Throwable e) {
        Throwable current = e;
        while (current != null) {
            String className = current.getClass().getName();
            String message = current.getMessage();
            if (className.contains("RedisException")
                    || className.contains("Redisson")
                    || (message != null && (message.contains("redis cluster")
                    || message.contains("bad lua script")
                    || message.contains("Redis")))) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
