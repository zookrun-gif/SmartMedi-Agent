package com.medimind.agent.biz.dto;

import java.time.LocalDateTime;

/**
 * 历史聊天会话列表项。
 */
public record ChatSessionItem(
        /** 会话ID。 */
        String sessionId,

        /** 微信用户OpenID。 */
        String openId,

        /** 会话标题。 */
        String title,

        /** 创建时间。 */
        LocalDateTime createTime,

        /** 更新时间。 */
        LocalDateTime updateTime
) {
}
