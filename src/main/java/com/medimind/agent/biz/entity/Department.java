package com.medimind.agent.biz.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 医院科室实体，对应可预约门诊科室基础资料。
 */
@Data
@TableName("department")
public class Department {

    /** 科室主键ID。 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 科室编码，用于和院内HIS系统对齐。 */
    private String deptCode;

    /** 科室名称，例如内科、外科、儿科。 */
    private String deptName;

    /** 父级科室ID，0表示顶级科室。 */
    private Long parentId;

    /** 科室简介，用于前端展示和AI引导。 */
    private String description;

    /** 科室所在位置，例如门诊楼2层。 */
    private String location;

    /** 科室状态：0-停用，1-启用。 */
    private Integer status;

    /** 科室展示排序值，数值越小越靠前。 */
    private Integer sortOrder;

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
