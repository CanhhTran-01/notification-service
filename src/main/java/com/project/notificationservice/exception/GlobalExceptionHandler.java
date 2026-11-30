package com.project.notificationservice.exception;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import com.project.notificationservice.response.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.apache.catalina.connector.ClientAbortException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.async.AsyncRequestTimeoutException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {
    private static final String SSE_PATH_SEGMENT = "/stream/";

    // Xử lý riêng cho exception từ SSE/Async streaming; (client tự disconnect, timeout do EventSource tự reconnect...)
    @ExceptionHandler({
        AsyncRequestTimeoutException.class, // ít xảy ra do SseEmitter(0L)
        ClientAbortException.class, // Tomcat ném khi client đóng kết nối đột ngột
        IOException.class
    })
    public ResponseEntity<ApiResponse<?>> handleAsyncStreamException(Exception exception, HttpServletRequest request) {
        // chỉ xét request URI chứa "/stream/"
        if (request.getRequestURI().contains(SSE_PATH_SEGMENT)) {
            // đây là exception bình thường của SSE (client tự ngắt/reconnect), chỉ log
            log.debug("SSE stream interrupted at [{}]: {}", request.getRequestURI(), exception.getMessage());
            // trả về response rỗng
            return ResponseEntity.status(HttpStatus.OK).build();
        }
        // Đây là Exception xảy ra ở API khác không phải SSE, log error để giám sát
        log.error("Unexpected I/O error at [{}]: {}", request.getRequestURI(), exception.getMessage(), exception);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error(ErrorCode.UNEXPECTED_ERROR));
    }

    @ExceptionHandler(BaseException.class)
    public ResponseEntity<?> handlingBaseException(BaseException exception) {
        log.error(
                "Business Exception: code={}, message={}",
                exception.getErrorCode().getCode(),
                exception.getMessage());
        return ResponseEntity.status(exception.getErrorCode().getHttpStatus())
                .body(ApiResponse.error(exception.getErrorCode()));
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
    public ResponseEntity<?> handlingValidationException(BindException exception) {
        String detail = exception.getBindingResult().getAllErrors().stream()
                .map(error -> {
                    if (error instanceof FieldError fieldError) {
                        if (fieldError.isBindingFailure()) {
                            return invalidValueMessage(
                                    fieldError.getField(),
                                    exception.getBindingResult().getFieldType(fieldError.getField()));
                        }
                        return fieldError.getField() + ": " + fieldError.getDefaultMessage();
                    }
                    return error.getDefaultMessage();
                })
                .collect(Collectors.joining(", "));
        log.warn("Validation failed: {}", detail);
        return validationError(detail);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<?> handlingParameterValidation(HandlerMethodValidationException exception) {
        String detail = exception.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(error ->
                                result.getMethodParameter().getParameterName() + ": " + error.getDefaultMessage()))
                .collect(Collectors.joining(", "));
        return validationError(detail);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<?> handlingTypeMismatch(MethodArgumentTypeMismatchException exception) {
        return validationError(invalidValueMessage(exception.getName(), exception.getRequiredType()));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<?> handlingMissingParameter(MissingServletRequestParameterException exception) {
        return validationError(exception.getParameterName() + ": tham số bắt buộc");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<?> handlingUnreadableBody(HttpMessageNotReadableException exception) {
        Throwable cause = exception.getMostSpecificCause();
        // Date/time parsing can wrap the Jackson exception in a more specific cause.
        for (Throwable current = exception.getCause(); current != null; current = current.getCause()) {
            if (current instanceof InvalidFormatException invalidFormat) {
                return validationError(
                        invalidValueMessage(jsonFieldPath(invalidFormat), invalidFormat.getTargetType()));
            }
            if (current instanceof MismatchedInputException) {
                cause = current;
            }
        }
        if (cause instanceof MismatchedInputException mismatch) {
            return validationError(jsonFieldPath(mismatch) + ": sai kiểu dữ liệu JSON");
        }
        return validationError("Body JSON không hợp lệ hoặc thiếu nội dung");
    }

    private ResponseEntity<ApiResponse<?>> validationError(String detail) {
        return ResponseEntity.badRequest()
                .body(ApiResponse.builder()
                        .success(false)
                        .code(ErrorCode.VALIDATION_ERROR.getCode())
                        .message(detail == null || detail.isBlank() ? ErrorCode.VALIDATION_ERROR.getMessage() : detail)
                        .build());
    }

    private String invalidValueMessage(String field, Class<?> type) {
        if (type != null && type.isEnum()) {
            String values = Arrays.stream(type.getEnumConstants())
                    .map(value -> ((Enum<?>) value).name())
                    .collect(Collectors.joining(", "));
            return field + ": giá trị không hợp lệ. Chấp nhận: " + values;
        }
        if (type == UUID.class) {
            return field + ": phải là UUID hợp lệ";
        }
        if (type == LocalDateTime.class) {
            return field + ": phải là thời gian ISO không có múi giờ, ví dụ 2026-11-30T09:00:00";
        }
        if (type == Boolean.class || type == boolean.class) {
            return field + ": phải là true hoặc false";
        }
        if (type == Integer.class || type == int.class || type == Long.class || type == long.class) {
            return field + ": phải là số nguyên hợp lệ";
        }
        return field + ": giá trị không đúng kiểu dữ liệu yêu cầu";
    }

    private String jsonFieldPath(JsonMappingException exception) {
        String path = exception.getPath().stream()
                .map(reference ->
                        reference.getFieldName() != null ? reference.getFieldName() : "[" + reference.getIndex() + "]")
                .collect(Collectors.joining("."));
        return path.isBlank() ? "body" : path;
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> handlingRuntimeException(Exception exception) {
        log.error("Unexpected Exception: ", exception);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error(ErrorCode.UNEXPECTED_ERROR));
    }
}
