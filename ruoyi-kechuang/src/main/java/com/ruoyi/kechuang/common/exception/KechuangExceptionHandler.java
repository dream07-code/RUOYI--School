package com.ruoyi.kechuang.common.exception;

import com.ruoyi.kechuang.common.api.ApiResponse;
import com.ruoyi.kechuang.common.api.ErrorCode;
import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * 仅作用于 {@code com.ruoyi.kechuang.controller} 的异常处理器，不影响若依原有的全局异常处理。
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(basePackages = "com.ruoyi.kechuang.controller")
public class KechuangExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(KechuangExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiResponse<Void>> apiException(ApiException exception) {
        var builder = ResponseEntity.status(exception.status()).cacheControl(CacheControl.noStore());
        if (exception.status() == 429) {
            builder.header("Retry-After", "60");
        }
        // 这两种码的 message 是"给用户看的可执行提示"（字段名/合法范围、去成员管理建档），
        // 内容是固定的，不含用户输入，因此可以直接回显；其余码只回错误码，避免泄露内部信息。
        if (exception.code() == ErrorCode.INVALID_REQUEST
                || exception.code() == ErrorCode.IDENTITY_NOT_PROVISIONED) {
            log.warn("Request payload rejected: {}", exception.getMessage());
            return builder.body(ApiResponse.failure(exception.code(), exception.getMessage()));
        }
        log.debug("Request rejected status={} code={}", exception.status(), exception.code());
        return builder.body(ApiResponse.failure(exception.code()));
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        String detail = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return handleExceptionInternal(
                exception, ApiResponse.failure(ErrorCode.INVALID_REQUEST, detail), headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        String detail = Stream.concat(
                        exception.getParameterValidationResults().stream()
                                .flatMap(result -> result.getResolvableErrors().stream()),
                        exception.getCrossParameterValidationResults().stream())
                .map(MessageSourceResolvable::getDefaultMessage)
                .filter(Objects::nonNull)
                .collect(Collectors.joining("; "));
        return handleExceptionInternal(
                exception, ApiResponse.failure(ErrorCode.INVALID_REQUEST, detail), headers, status, request);
    }

    @ExceptionHandler(DuplicateKeyException.class)
    public ResponseEntity<ApiResponse<Void>> duplicateKey(DuplicateKeyException exception) {
        String cause = String.valueOf(exception.getMostSpecificCause()).toLowerCase(Locale.ROOT);
        ErrorCode error;
        if (cause.contains("uk_app_user") || cause.contains("member")) {
            error = ErrorCode.ACCOUNT_ALREADY_EXISTS;
        } else if (cause.contains("uk_report") || cause.contains("report")) {
            error = ErrorCode.REPORT_ALREADY_EXISTS;
        } else {
            error = ErrorCode.INVALID_STATE;
        }
        return ResponseEntity.status(409).body(ApiResponse.failure(error));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception exception,
            Object body,
            HttpHeaders headers,
            HttpStatusCode statusCode,
            WebRequest request) {
        ErrorCode error = switch (statusCode.value()) {
            case 404 -> ErrorCode.NOT_FOUND;
            case 405 -> ErrorCode.METHOD_NOT_ALLOWED;
            default -> statusCode.is5xxServerError() ? ErrorCode.INTERNAL_ERROR : ErrorCode.INVALID_REQUEST;
        };
        return super.handleExceptionInternal(exception, ApiResponse.failure(error), headers, statusCode, request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception exception) {
        log.error(
                "Unhandled exception type={} stack={}",
                exception.getClass().getName(),
                Arrays.toString(exception.getStackTrace()));
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.failure(ErrorCode.INTERNAL_ERROR));
    }
}
