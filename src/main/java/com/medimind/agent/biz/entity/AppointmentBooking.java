package com.medimind.agent.biz.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("appointment_booking")
public class AppointmentBooking {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String bookingNo;

    private String userId;

    private String patientName;

    private String patientPhone;

    private Long doctorId;

    private String doctorName;

    private Long deptId;

    private String deptName;

    private Long slotId;

    private LocalDate appointmentDate;

    private String timeSlot;

    private Integer feeCents;

    /** HOLD / CONFIRMED / CANCELLED / EXPIRED */
    private String status;

    private LocalDateTime holdExpireAt;

    private LocalDateTime confirmedAt;

    private LocalDateTime cancelledAt;

    private String remark;

    @TableLogic
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
