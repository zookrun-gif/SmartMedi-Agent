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
-- 2. 医生信息表 (doctor)
-- ============================================================
CREATE TABLE IF NOT EXISTS `doctor` (
    `id`              BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name`            VARCHAR(64)   NOT NULL COMMENT '医生姓名',
    `department`      VARCHAR(64)   NOT NULL COMMENT '所属科室',
    `title`           VARCHAR(64)   DEFAULT NULL COMMENT '医生职称',
    `specialty`       VARCHAR(1024) DEFAULT NULL COMMENT '擅长主治',
    `available_slots` VARCHAR(512)  DEFAULT NULL COMMENT '号源情况或出诊时间',
    `deleted`         TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0-未删 1-已删',
    `created_at`      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_department` (`department`),
    KEY `idx_deleted` (`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='医生信息表';

-- ============================================================
-- 3. 医生号源表 (doctor_appointment_slot)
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
-- 4. 预约挂号记录表 (appointment_booking)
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
    `active_booking_key` VARCHAR(256) GENERATED ALWAYS AS (
        CASE
            WHEN `deleted` = 0 AND `status` IN ('HOLD', 'CONFIRMED')
            THEN CONCAT(`user_id`, '#', `patient_name`, '#', `appointment_date`, '#', `time_slot`)
            ELSE NULL
        END
    ) STORED COMMENT '有效预约唯一键，用于限制同一就诊人同一时段重复预约',
    `created_at`        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_booking_no` (`booking_no`),
    UNIQUE KEY `uk_active_booking_key` (`active_booking_key`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_slot_status` (`slot_id`, `status`),
    KEY `idx_doctor_date` (`doctor_id`, `appointment_date`),
    KEY `idx_hold_expire` (`status`, `hold_expire_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='预约挂号记录表';

-- ============================================================
-- 5. 聊天会话表 (chat_session)
-- ============================================================
CREATE TABLE IF NOT EXISTS `chat_session` (
    `id`             BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `session_id`     VARCHAR(64)   NOT NULL COMMENT '会话ID',
    `open_id`        VARCHAR(128)  NOT NULL COMMENT '微信用户OpenID',
    `title`          VARCHAR(64)   NOT NULL DEFAULT '新对话' COMMENT '会话标题',
    `create_time`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`        TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0-未删 1-已删',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_session_id` (`session_id`),
    KEY `idx_open_id_update_time` (`open_id`, `update_time`),
    KEY `idx_deleted` (`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='聊天会话表';

-- ============================================================
-- 6. 聊天上下文永久留存表 (chat_memory_message)
-- ============================================================
CREATE TABLE IF NOT EXISTS `chat_memory_message` (
    `id`             BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `memory_id`      VARCHAR(128)  NOT NULL COMMENT 'LangChain4j MemoryId，本项目使用会话 sessionId',
    `open_id`        VARCHAR(128)  NOT NULL COMMENT '微信用户 OpenID',
    `message_order`  INT           NOT NULL DEFAULT 0 COMMENT '消息在追加批次中的顺序',
    `message_type`   VARCHAR(32)   NOT NULL COMMENT '消息类型: SYSTEM/USER/AI/TOOL_EXECUTION_RESULT',
    `content`        TEXT          NULL COMMENT '消息文本内容',
    `raw_json`       JSON          NOT NULL COMMENT 'LangChain4j ChatMessage 原始 JSON',
    `created_at`     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_open_id_created_at` (`open_id`, `created_at`),
    KEY `idx_memory_id_created_at` (`memory_id`, `created_at`),
    KEY `idx_message_type` (`message_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='聊天上下文永久留存表';

-- ============================================================
-- 示例种子数据
-- ============================================================
INSERT INTO `department` (`dept_code`, `dept_name`, `description`, `location`, `sort_order`)
VALUES
    ('INTERNAL', '内科', '常见内科疾病诊疗', '门诊楼2层', 1),
    ('SURGERY', '外科', '普外及微创手术', '门诊楼3层', 2),
    ('PEDIATRICS', '儿科', '儿童常见病诊疗', '门诊楼1层', 3);

INSERT INTO `doctor` (`id`, `name`, `department`, `title`, `specialty`, `available_slots`)
VALUES
    (1001, '张医生', '消化内科', '主任医师', '胃炎、胃溃疡、结肠炎、消化不良、腹痛、腹胀及胃镜检查', '周一全天，周三上午'),
    (1002, '李医生', '普外科', '副主任医师', '胆囊炎、阑尾炎、疝气、甲状腺结节及普外微创手术', '周二下午，周四全天'),
    (1003, '王医生', '儿科', '主治医师', '儿童发热、咳嗽、腹泻、消化不良及儿童常见病', '周一至周五上午')
ON DUPLICATE KEY UPDATE
    `name` = VALUES(`name`),
    `department` = VALUES(`department`),
    `title` = VALUES(`title`),
    `specialty` = VALUES(`specialty`),
    `available_slots` = VALUES(`available_slots`);

INSERT INTO `doctor_appointment_slot`
    (`doctor_id`, `doctor_name`, `dept_id`, `appointment_date`, `time_slot`, `total_quota`, `available_quota`, `fee_cents`)
VALUES
    (1001, '张医生', 1, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '08:00-09:00', 10, 10, 1500),
    (1001, '张医生', 1, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '09:00-10:00', 10, 10, 1500),
    (1002, '李医生', 2, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '14:00-15:00', 8, 8, 2000);
