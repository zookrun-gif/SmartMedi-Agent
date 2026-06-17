package com.medimind.agent.biz.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("doctor_appointment_slot")
public class DoctorAppointmentSlot {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long doctorId;

    private String doctorName;

    private Long deptId;

    private LocalDate appointmentDate;

    private String timeSlot;

    private Integer totalQuota;

    private Integer availableQuota;

    /** 挂号费，单位：分 */
    private Integer feeCents;

    /** 0-停诊 1-正常 */
    private Integer status;

    @Version
    private Integer version;

    @TableLogic
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
