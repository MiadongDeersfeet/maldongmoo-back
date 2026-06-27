package com.maldongmu.api.global.exception;

import com.maldongmu.api.global.response.ApiResponse;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusinessException(BusinessException exception) {
        ErrorCode errorCode = exception.getErrorCode();
        ApiResponse<Void> body = new ApiResponse<>(
                false,
                errorCode.getCode(),
                exception.getMessage(),
                null,
                LocalDateTime.now()
        );
        return ResponseEntity.status(errorCode.getHttpStatus()).body(body);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Map<String, String>>> handleMethodArgumentNotValidException(
            MethodArgumentNotValidException exception
    ) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError fieldError : exception.getBindingResult().getFieldErrors()) {
            fieldErrors.put(fieldError.getField(), fieldError.getDefaultMessage());
        }

        ApiResponse<Map<String, String>> body = ApiResponse.fail(ErrorCode.COMMON_INVALID_INPUT, fieldErrors);
        return ResponseEntity.status(ErrorCode.COMMON_INVALID_INPUT.getHttpStatus()).body(body);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Map<String, String>>> handleConstraintViolationException(
            ConstraintViolationException exception
    ) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        exception.getConstraintViolations().forEach(violation -> {
            String fieldName = violation.getPropertyPath().toString();
            fieldErrors.put(fieldName, violation.getMessage());
        });

        ApiResponse<Map<String, String>> body = ApiResponse.fail(ErrorCode.COMMON_INVALID_INPUT, fieldErrors);
        return ResponseEntity.status(ErrorCode.COMMON_INVALID_INPUT.getHttpStatus()).body(body);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleHttpMessageNotReadableException(
            HttpMessageNotReadableException exception
    ) {
        log.warn("Invalid request body", exception);
        ApiResponse<Void> body = ApiResponse.fail(ErrorCode.COMMON_INVALID_REQUEST);
        return ResponseEntity.status(ErrorCode.COMMON_INVALID_REQUEST.getHttpStatus()).body(body);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> handleHttpRequestMethodNotSupportedException(
            HttpRequestMethodNotSupportedException exception
    ) {
        ApiResponse<Void> body = ApiResponse.fail(ErrorCode.COMMON_METHOD_NOT_ALLOWED);
        return ResponseEntity.status(ErrorCode.COMMON_METHOD_NOT_ALLOWED.getHttpStatus()).body(body);
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ApiResponse<Void>> handleMissingServletRequestPart(
            MissingServletRequestPartException exception
    ) {
        if ("voiceFile".equals(exception.getRequestPartName())) {
            ApiResponse<Void> body = ApiResponse.fail(ErrorCode.CHECK_IN_INVALID_REQUEST);
            return ResponseEntity.status(ErrorCode.CHECK_IN_INVALID_REQUEST.getHttpStatus()).body(body);
        }

        ApiResponse<Void> body = ApiResponse.fail(ErrorCode.COMMON_INVALID_REQUEST);
        return ResponseEntity.status(ErrorCode.COMMON_INVALID_REQUEST.getHttpStatus()).body(body);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<Void>> handleMaxUploadSizeExceededException(
            MaxUploadSizeExceededException exception
    ) {
        log.warn("Voice upload exceeded multipart size limit", exception);
        ApiResponse<Void> body = ApiResponse.fail(ErrorCode.CHECK_IN_INVALID_REQUEST);
        return ResponseEntity.status(ErrorCode.CHECK_IN_INVALID_REQUEST.getHttpStatus()).body(body);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleException(Exception exception) {
        log.error("Unexpected server error", exception);
        ApiResponse<Void> body = ApiResponse.fail(ErrorCode.COMMON_INTERNAL_ERROR);
        return ResponseEntity.status(ErrorCode.COMMON_INTERNAL_ERROR.getHttpStatus()).body(body);
    }
}
