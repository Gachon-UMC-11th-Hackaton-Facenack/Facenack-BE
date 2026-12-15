package org.example.facenack.global.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.example.facenack.global.code.ErrorCode;
import org.example.facenack.global.common.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    // 비즈니스 예외
    @ExceptionHandler(CustomException.class)
    public ResponseEntity<ApiResponse<Void>> handleCustomException(CustomException e, HttpServletRequest request) {
        log.warn("[CustomException] {} {} - {}",
                request.getMethod(),
                request.getRequestURI(),
                e.getMessage());

        return ApiResponse.failure(e.getBaseCode());
    }

    // @Valid @RequestBody 검증 실패
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Map<String, String>>> handleMethodArgumentNotValid(
            MethodArgumentNotValidException e, HttpServletRequest request) {

        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError fe : e.getBindingResult().getFieldErrors()) {
            errors.merge(fe.getField(), fe.getDefaultMessage(), (a, b) -> a + ", " + b);
        }

        log.warn("[Validation] {} {} - {}", request.getMethod(), request.getRequestURI(), errors);

        return ApiResponse.failure(ErrorCode.VALIDATION_ERROR, errors);
    }

    // @Validated 파라미터 검증 실패 (@PathVariable, @RequestParam)
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Map<String, String>>> handleConstraintViolation(
            ConstraintViolationException e, HttpServletRequest request) {

        Map<String, String> errors = new LinkedHashMap<>();
        e.getConstraintViolations().forEach(v ->
                errors.merge(v.getPropertyPath().toString(), v.getMessage(), (a, b) -> a + ", " + b));

        log.warn("[Validation] {} {} - {}", request.getMethod(), request.getRequestURI(), errors);

        return ApiResponse.failure(ErrorCode.VALIDATION_ERROR, errors);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Void>> handleTypeMismatch(
            MethodArgumentTypeMismatchException e, HttpServletRequest request) {
        log.warn("[TypeMismatch] {} {} - {}", request.getMethod(), request.getRequestURI(), e.getName());
        return ApiResponse.failure(ErrorCode.INVALID_TYPE_VALUE);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiResponse<Void>> handleMissingParameter(
            MissingServletRequestParameterException e, HttpServletRequest request) {
        log.warn("[MissingParameter] {} {} - {}", request.getMethod(), request.getRequestURI(), e.getParameterName());
        return ApiResponse.failure(ErrorCode.MISSING_PARAMETER);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleNotReadable(
            HttpMessageNotReadableException e, HttpServletRequest request) {
        log.warn("[NotReadable] {} {} - {}", request.getMethod(), request.getRequestURI(), e.getMessage());
        return ApiResponse.failure(ErrorCode.INVALID_JSON);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethodNotSupported(
            HttpRequestMethodNotSupportedException e, HttpServletRequest request) {
        log.warn("[MethodNotSupported] {} {}", request.getMethod(), request.getRequestURI());
        return ApiResponse.failure(ErrorCode.METHOD_NOT_ALLOWED);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNoResource(
            NoResourceFoundException e, HttpServletRequest request) {
        log.warn("[NoResource] {} {}", request.getMethod(), request.getRequestURI());
        return ApiResponse.failure(ErrorCode.NOT_FOUND);
    }

    // 그 외 예상하지 못한 예외
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleException(Exception e, HttpServletRequest request) {
        log.error("[Exception] {} {}", request.getMethod(), request.getRequestURI(), e);
        return ApiResponse.failure(ErrorCode.INTERNAL_SERVER_ERROR);
    }
}
