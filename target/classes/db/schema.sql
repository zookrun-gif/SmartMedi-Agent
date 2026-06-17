-- MediMind-Agent 核心表结构
-- 执行前请先创建数据库: CREATE DATABASE medimind DEFAULT CHARSET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- ============================================================
-- 1. 科室表 (department)
-- ============================================================
CREATE TABLE IF NOT EXISTS `department` (
    `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `dept_code`     VARCHAR(32)  NOT NULL COMMENT '科室编码',
    `dept_name`     VARCHAR(64)  NOT NULL COMMENT '科室名称',
    `parent_id`     BIGINT       DEFAULT 0 COMMENT '父科室ID，0表示顶级',
    `description`   VARCHAR(512) DEFAULT NULL COMMENT '科室简介',
    `location`      VARCHAR(128) DEFAULT NULL COMMENT '诊室位置',
    `status`        TINYINT      NOT NULL DEFAULT 1 COMMENT '状态: 0-停用 1-启用',
    `sort_order`    INT          NOT NULL DEFAULT 0 COMMENT '排序权重',
    `deleted`       TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0-未删 1-已删',
    `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_dept_code` (`dept_code`),
    KEY `idx_parent_id` (`parent_id`),
    KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='科室表';

-- ============================================================
-- 2. 医生号源表 (doctor_appointment_slot)
-- ============================================================
CREATE TABLE IF NOT EXISTS `doctor_appointment_slot` (
    `id`                BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `doctor_id`         BIGINT        NOT NULL COMMENT '医生ID',
    `doctor_name`       VARCHAR(64)   NOT NULL COMMENT '医生姓名',
    `dept_id`           BIGINT        NOT NULL COMMENT '所属科室ID',
    `appointment_date`  DATE          NOT NULL COMMENT '出诊日期',
    `time_slot`         VARCHAR(32)   NOT NULL COMMENT '时段，如 08:00-09:00',
    `total_quota`       INT           NOT NULL DEFAULT 0 COMMENT '总号源数',
    `available_quota`   INT           NOT NULL DEFAULT 0 COMMENT '剩余可用号源数',
    `fee_cents`         INT           NOT NULL DEFAULT 0 COMMENT '挂号费(分)',
    `status`            TINYINT       NOT NULL DEFAULT 1 COMMENT '状态: 0-停诊 1-正常',
    `version`           INT           NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    `deleted`           TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    `created_at`        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_doctor_date_slot` (`doctor_id`, `appointment_date`, `time_slot`),
    KEY `idx_dept_date` (`dept_id`, `appointment_date`),
    KEY `idx_available` (`appointment_date`, `available_quota`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='医生号源表';

-- ============================================================
-- 3. 预约挂号记录表 (appointment_booking)
-- ============================================================
CREATE TABLE IF NOT EXISTS `appointment_booking` (
    `id`                BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `booking_no`        VARCHAR(32)   NOT NULL COMMENT '预约单号',
    `user_id`           VARCHAR(64)   NOT NULL COMMENT '微信用户OpenID或院内患者ID',
    `patient_name`      VARCHAR(64)   NOT NULL COMMENT '就诊人姓名',
    `patient_phone`     VARCHAR(20)   DEFAULT NULL COMMENT '就诊人手机号',
    `doctor_id`         BIGINT        NOT NULL COMMENT '医生ID',
    `doctor_name`       VARCHAR(64)   NOT NULL COMMENT '医生姓名',
    `dept_id`           BIGINT        NOT NULL COMMENT '科室ID',
    `dept_name`         VARCHAR(64)   NOT NULL COMMENT '科室名称',
    `slot_id`           BIGINT        NOT NULL COMMENT '号源ID',
    `appointment_date`  DATE          NOT NULL COMMENT '就诊日期',
    `time_slot`         VARCHAR(32)   NOT NULL COMMENT '就诊时段',
    `fee_cents`         INT           NOT NULL DEFAULT 0 COMMENT '挂号费(分)',
    `status`            VARCHAR(16)   NOT NULL DEFAULT 'HOLD' COMMENT 'HOLD-预占 CONFIRMED-已确认 CANCELLED-已取消 EXPIRED-已过期',
    `hold_expire_at`    DATETIME      DEFAULT NULL COMMENT '预占过期时间',
    `confirmed_at`      DATETIME      DEFAULT NULL COMMENT '确认时间',
    `cancelled_at`      DATETIME      DEFAULT NULL COMMENT '取消时间',
    `remark`            VARCHAR(256)  DEFAULT NULL COMMENT '备注',
    `deleted`           TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    `created_at`        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_booking_no` (`booking_no`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_slot_status` (`slot_id`, `status`),
    KEY `idx_doctor_date` (`doctor_id`, `appointment_date`),
    KEY `idx_hold_expire` (`status`, `hold_expire_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='预约挂号记录表';

-- ============================================================
-- 示例种子数据
-- ============================================================
INSERT INTO `department` (`dept_code`, `dept_name`, `description`, `location`, `sort_order`)
VALUES
    ('INTERNAL', '内科', '常见内科疾病诊疗', '门诊楼2层', 1),
    ('SURGERY', '外科', '普外及微创手术', '门诊楼3层', 2),
    ('PEDIATRICS', '儿科', '儿童常见病诊疗', '门诊楼1层', 3);

INSERT INTO `doctor_appointment_slot`
    (`doctor_id`, `doctor_name`, `dept_id`, `appointment_date`, `time_slot`, `total_quota`, `available_quota`, `fee_cents`)
VALUES
    (1001, '张医生', 1, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '08:00-09:00', 10, 10, 1500),
    (1001, '张医生', 1, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '09:00-10:00', 10, 10, 1500),
    (1002, '李医生', 2, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '14:00-15:00', 8, 8, 2000);
