package com.medimind.agent.common.exception;

import org.springframework.http.HttpStatus;

/**
 * 全局异常编码枚举，统一维护接口错误码、默认提示和HTTP状态。
 */
public enum GlobalErrorCode {

    /** 请求参数校验失败。 */
    PARAM_VALIDATION_FAILED("A0001", "请求参数不合法，请检查后重试。", HttpStatus.BAD_REQUEST),

    /** 请求体缺失或格式错误。 */
    REQUEST_BODY_INVALID("A0002", "请求体格式不正确，请检查后重试。", HttpStatus.BAD_REQUEST),

    /** 业务规则校验失败。 */
    BUSINESS_RULE_DENIED("B0001", "业务处理失败，请稍后重试。", HttpStatus.OK),

    /** 预约号源不存在。 */
    APPOINTMENT_SLOT_NOT_FOUND("B0101", "未找到可预约号源，请更换医生或时间。", HttpStatus.OK),

    /** 预约号源已满。 */
    APPOINTMENT_SLOT_FULL("B0102", "该时段号源已满，请选择其他时段。", HttpStatus.OK),

    /** 预约缓存服务不可用。 */
    BOOKING_CACHE_UNAVAILABLE("B0103", "预约缓存服务暂时不可用，请稍后重试或联系人工窗口。", HttpStatus.OK),

    /** AI模型服务不可用。 */
    AI_SERVICE_UNAVAILABLE("C0001", "AI服务暂时不可用，请稍后重试。", HttpStatus.OK),

    /** AI模型配置错误。 */
    AI_MODEL_CONFIG_INVALID("C0002", "AI模型配置异常，请联系系统管理员。", HttpStatus.OK),

    /** 聊天上下文服务不可用。 */
    CHAT_MEMORY_UNAVAILABLE("C0101", "聊天上下文服务暂时不可用，请稍后重试。", HttpStatus.OK),

    /** 系统内部异常。 */
    SYSTEM_ERROR("S0001", "系统繁忙，请稍后重试。", HttpStatus.INTERNAL_SERVER_ERROR);

    /** 全局错误码。 */
    private final String code;

    /** 默认中文错误提示。 */
    private final String message;

    /** 对应HTTP响应状态。 */
    private final HttpStatus httpStatus;

    GlobalErrorCode(String code, String message, HttpStatus httpStatus) {
        this.code = code;
        this.message = message;
        this.httpStatus = httpStatus;
    }

    public String getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }
}
