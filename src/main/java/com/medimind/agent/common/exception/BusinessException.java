package com.medimind.agent.common.exception;

/**
 * 全局业务异常，供业务层在明确可预期失败时抛出。
 */
public class BusinessException extends RuntimeException {

    /** 全局错误码枚举。 */
    private final GlobalErrorCode errorCode;

    public BusinessException(GlobalErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }

    public BusinessException(GlobalErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public BusinessException(GlobalErrorCode errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public GlobalErrorCode getErrorCode() {
        return errorCode;
    }
}
