package com.hydro.common.exception;

import com.hydro.common.core.Result;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(Exception.class)
    public Object handleException(Exception e) {
        log.error("Global Exception Captured: ", e);
        // SSE 端点不走 JSON 响应，直接返回 SseEmitter 让 Spring 处理默认错误
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs != null) {
            String accept = attrs.getRequest().getHeader("Accept");
            if (accept != null && accept.contains("text/event-stream")) {
                return new SseEmitter(0L);
            }
        }
        return Result.error(500, "服务器内部错误，请稍后重试");
    }

    // 这里以后可以补充更多的自定义异常抓取，如 BusinessException
}
