package com.medimind.agent.biz.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 聊天会话实体，用于承载用户历史对话列表和多会话上下文隔离。
 */
@TableName("chat_session")
public class ChatSession {

    /** 聊天会话主键ID。 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 业务会话ID，用于前后端传递和Redis上下文Key隔离。 */
    private String sessionId;

    /** 微信用户OpenID。 */
    private String openId;

    /** 会话标题，默认值为新对话，首轮对话完成后异步生成。 */
    private String title;

    /** 会话创建时间。 */
    @TableField("create_time")
    private LocalDateTime createTime;

    /** 会话更新时间，历史会话列表按该字段倒序展示。 */
    @TableField("update_time")
    private LocalDateTime updateTime;

    /** 逻辑删除标记：0-未删除，1-已删除。 */
    @TableLogic
    private Integer deleted;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getOpenId() {
        return openId;
    }

    public void setOpenId(String openId) {
        this.openId = openId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }
}
