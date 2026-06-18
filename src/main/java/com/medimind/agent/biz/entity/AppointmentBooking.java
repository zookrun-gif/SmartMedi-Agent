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

/**
 * 预约挂号记录实体，记录用户从预占到确认/取消/过期的完整预约状态。
 */
@Data
@TableName("appointment_booking")
public class AppointmentBooking {

    /** 预约记录主键ID。 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 预约单号，对外展示和对账使用。 */
    private String bookingNo;

    /** 用户ID，通常为微信OpenID或院内患者ID。 */
    private String userId;

    /** 就诊人姓名。 */
    private String patientName;

    /** 就诊人手机号。 */
    private String patientPhone;

    /** 医生ID。 */
    private Long doctorId;

    /** 医生姓名。 */
    private String doctorName;

    /** 科室ID。 */
    private Long deptId;

    /** 科室名称。 */
    private String deptName;

    /** 关联号源ID。 */
    private Long slotId;

    /** 就诊日期。 */
    private LocalDate appointmentDate;

    /** 就诊时段，例如08:00-09:00。 */
    private String timeSlot;

    /** 挂号费，单位：分。 */
    private Integer feeCents;

    /** 预约状态：HOLD-预占，CONFIRMED-已确认，CANCELLED-已取消，EXPIRED-已过期。 */
    private String status;

    /** 预占过期时间。 */
    private LocalDateTime holdExpireAt;

    /** 确认预约时间。 */
    private LocalDateTime confirmedAt;

    /** 取消预约时间。 */
    private LocalDateTime cancelledAt;

    /** 预约备注。 */
    private String remark;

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
