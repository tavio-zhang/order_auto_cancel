package com.demo.om.common;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    // 1. 处理ApiException
    @ExceptionHandler(ApiException.class)
    public ApiResp<Void> handleApiException(ApiException e) {
        log.warn("业务异常: {}", e.getMessage(), e);
        return ApiResp.fail(e);
    }

    // 2. 处理@Valid 校验失败异常
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ApiResp<Void> handleValidException(MethodArgumentNotValidException e) {
        String errorMsg = e.getBindingResult().getFieldError().getDefaultMessage();
        log.warn("参数校验异常: {}", errorMsg);
        return ApiResp.fail(400, errorMsg);
    }

    // 3. 处理所有未捕获的系统异常,兜底
    @ExceptionHandler(Exception.class)
    public ApiResp<Void> handleSystemException(Exception e) {
        log.error("系统异常", e);
        return ApiResp.fail(500, "系统繁忙，请稍后重试");
    }
}