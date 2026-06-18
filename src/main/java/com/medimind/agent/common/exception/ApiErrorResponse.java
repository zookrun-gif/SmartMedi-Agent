package com.medimind.agent.common.exception;

import java.time.LocalDateTime;

/**
 * 全局异常响应体，所有接口异常统一返回该结构。
 */
public record ApiErrorResponse(
        /** 是否成功，异常响应固定为false。 */
        boolean success,

        /** 全局错误码。 */
        String code,

        /** 中文错误提示。 */
        String message,

        /** 请求追踪ID，用于日志排查。 */
        String traceId,

        /** 请求路径。 */
        String path,

        /** 响应时间。 */
        LocalDateTime timestamp
) {

    public static ApiErrorResponse failure(GlobalErrorCode errorCode, String message, String traceId, String path) {
        return new ApiErrorResponse(false, errorCode.getCode(), message, traceId, path, LocalDateTime.now());
    }
}
