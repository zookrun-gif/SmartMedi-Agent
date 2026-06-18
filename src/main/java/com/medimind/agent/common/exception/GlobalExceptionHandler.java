package com.medimind.agent.common.exception;

import com.medimind.agent.common.logging.LogContext;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.ServerWebInputException;

import java.util.stream.Collectors;

/**
 * 全局异常处理器，统一输出中文错误信息和标准错误响应结构。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiErrorResponse> handleBusinessException(
            BusinessException ex,
            ServerWebExchange exchange
    ) {
        GlobalErrorCode errorCode = ex.getErrorCode();
        log.warn("业务异常，错误码={}，提示={}，请求路径={}，追踪ID={}",
                errorCode.getCode(), ex.getMessage(), path(exchange), traceId(exchange));
        return buildResponse(errorCode, ex.getMessage(), exchange);
    }

    @ExceptionHandler(WebExchangeBindException.class)
    public ResponseEntity<ApiErrorResponse> handleWebExchangeBindException(
            WebExchangeBindException ex,
            ServerWebExchange exchange
    ) {
        String message = ex.getFieldErrors().stream()
                .map(error -> error.getField() + "：" + error.getDefaultMessage())
                .collect(Collectors.joining("；"));
        if (message.isBlank()) {
            message = GlobalErrorCode.PARAM_VALIDATION_FAILED.getMessage();
        }
        log.warn("请求参数绑定失败，原因={}，请求路径={}，追踪ID={}", message, path(exchange), traceId(exchange));
        return buildResponse(GlobalErrorCode.PARAM_VALIDATION_FAILED, message, exchange);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleMethodArgumentNotValidException(
            MethodArgumentNotValidException ex,
            ServerWebExchange exchange
    ) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + "：" + error.getDefaultMessage())
                .collect(Collectors.joining("；"));
        if (message.isBlank()) {
            message = GlobalErrorCode.PARAM_VALIDATION_FAILED.getMessage();
        }
        log.warn("请求参数校验失败，原因={}，请求路径={}，追踪ID={}", message, path(exchange), traceId(exchange));
        return buildResponse(GlobalErrorCode.PARAM_VALIDATION_FAILED, message, exchange);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleConstraintViolationException(
            ConstraintViolationException ex,
            ServerWebExchange exchange
    ) {
        String message = ex.getConstraintViolations().stream()
                .map(violation -> violation.getPropertyPath() + "：" + violation.getMessage())
                .collect(Collectors.joining("；"));
        if (message.isBlank()) {
            message = GlobalErrorCode.PARAM_VALIDATION_FAILED.getMessage();
        }
        log.warn("请求参数约束校验失败，原因={}，请求路径={}，追踪ID={}", message, path(exchange), traceId(exchange));
        return buildResponse(GlobalErrorCode.PARAM_VALIDATION_FAILED, message, exchange);
    }

    @ExceptionHandler(ServerWebInputException.class)
    public ResponseEntity<ApiErrorResponse> handleServerWebInputException(
            ServerWebInputException ex,
            ServerWebExchange exchange
    ) {
        log.warn("请求体读取或转换失败，原因={}，请求路径={}，追踪ID={}",
                ex.getReason(), path(exchange), traceId(exchange));
        return buildResponse(GlobalErrorCode.REQUEST_BODY_INVALID,
                GlobalErrorCode.REQUEST_BODY_INVALID.getMessage(), exchange);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiErrorResponse> handleIllegalArgumentException(
            IllegalArgumentException ex,
            ServerWebExchange exchange
    ) {
        log.warn("非法参数异常，原因={}，请求路径={}，追踪ID={}", ex.getMessage(), path(exchange), traceId(exchange));
        return buildResponse(GlobalErrorCode.PARAM_VALIDATION_FAILED, ex.getMessage(), exchange);
    }

    @ExceptionHandler(Throwable.class)
    public ResponseEntity<ApiErrorResponse> handleThrowable(Throwable ex, ServerWebExchange exchange) {
        log.error("系统未处理异常，请求路径={}，追踪ID={}", path(exchange), traceId(exchange), ex);
        return buildResponse(GlobalErrorCode.SYSTEM_ERROR, GlobalErrorCode.SYSTEM_ERROR.getMessage(), exchange);
    }

    private ResponseEntity<ApiErrorResponse> buildResponse(
            GlobalErrorCode errorCode,
            String message,
            ServerWebExchange exchange
    ) {
        return ResponseEntity.status(errorCode.getHttpStatus())
                .body(ApiErrorResponse.failure(errorCode, message, traceId(exchange), path(exchange)));
    }

    private String traceId(ServerWebExchange exchange) {
        Object attributeTraceId = exchange.getAttribute(LogContext.TRACE_ID);
        if (attributeTraceId != null) {
            return String.valueOf(attributeTraceId);
        }
        String responseTraceId = exchange.getResponse().getHeaders().getFirst(LogContext.TRACE_HEADER);
        if (responseTraceId != null && !responseTraceId.isBlank()) {
            return responseTraceId;
        }
        String requestTraceId = exchange.getRequest().getHeaders().getFirst(LogContext.TRACE_HEADER);
        return requestTraceId == null ? "" : requestTraceId;
    }

    private String path(ServerWebExchange exchange) {
        return exchange.getRequest().getURI().getRawPath();
    }
}
