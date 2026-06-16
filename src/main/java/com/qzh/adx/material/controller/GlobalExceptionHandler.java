package com.qzh.adx.material.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/**
 * 全局异常处理器
 * 使用@RestControllerAdvice注解标记为全局异常处理类
 * 使用@Slf4j注解自动生成日志记录器
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 处理IllegalStateException异常的方法
     * @ExceptionHandler注解指定该方法处理的异常类型为IllegalStateException
     * @param ex 捕获到的IllegalStateException异常对象
     * @return 返回包含错误信息的ResponseEntity，状态码为400(BAD_REQUEST)
     */
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> handleIllegalState(IllegalStateException ex) {
        // 记录警告级别的日志，输出异常信息
        log.warn("Business error: {}", ex.getMessage());
        // 返回HTTP 400状态码和包含错误信息的Map
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message", ex.getMessage()));
    }
}
