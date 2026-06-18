package com.medimind.agent.biz.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 聊天上下文永久留存实体，用于审计、质检和历史会话回放。
 */
@Data
@TableName("chat_memory_message")
public class ChatMemoryMessage {

    /** 聊天消息主键ID。 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** LangChain4j 记忆ID，本项目使用会话sessionId。 */
    private String memoryId;

    /** 微信用户OpenID。 */
    private String openId;

    /** 消息顺序号，用于保留归档时的上下文顺序。 */
    private Integer messageOrder;

    /** 消息类型，例如SYSTEM、USER、AI、TOOL_EXECUTION_RESULT。 */
    private String messageType;

    /** 消息文本内容。 */
    private String content;

    /** LangChain4j原始消息JSON。 */
    private String rawJson;

    /** 创建时间。 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
