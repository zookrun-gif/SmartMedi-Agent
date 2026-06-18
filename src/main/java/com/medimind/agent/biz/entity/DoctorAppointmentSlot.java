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

/**
 * 医生号源实体，记录医生在指定日期和时段的可预约库存。
 */
@Data
@TableName("doctor_appointment_slot")
public class DoctorAppointmentSlot {

    /** 号源主键ID。 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 医生ID，对应院内医生主数据。 */
    private Long doctorId;

    /** 医生姓名。 */
    private String doctorName;

    /** 所属科室ID。 */
    private Long deptId;

    /** 出诊日期。 */
    private LocalDate appointmentDate;

    /** 出诊时段，例如08:00-09:00。 */
    private String timeSlot;

    /** 该时段总号源数量。 */
    private Integer totalQuota;

    /** 当前剩余可预约号源数量。 */
    private Integer availableQuota;

    /** 挂号费，单位：分。 */
    private Integer feeCents;

    /** 号源状态：0-停诊，1-正常。 */
    private Integer status;

    /** 乐观锁版本号，用于防止并发更新覆盖。 */
    @Version
    private Integer version;

    /** 逻辑删除标记：0-未删除，1-已删除。 */
    @TableLogic
    private Integer deleted;

    /** 创建时间。 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** 更新时间。 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
