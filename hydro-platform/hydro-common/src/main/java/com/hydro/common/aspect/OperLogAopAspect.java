package com.hydro.common.aspect;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hydro.common.context.UserContext;
import com.hydro.common.entity.SysOperLog;
import com.hydro.common.service.SysOperLogService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.concurrent.Executor;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 操作日志 AOP 切面
 * 自动拦截带有 @Operation 注解的 Controller 方法，记录操作日志到 sys_oper_log
 */
@Aspect
@Component
public class OperLogAopAspect {

    private static final Logger log = LoggerFactory.getLogger(OperLogAopAspect.class);

    @Autowired
    private SysOperLogService operLogService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired(required = false)
    @Qualifier("taskExecutor")
    private Executor taskExecutor;

    @Around("@annotation(operation)")
    public Object recordOperLog(ProceedingJoinPoint joinPoint, Operation operation) throws Throwable {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            return joinPoint.proceed();
        }

        HttpServletRequest request = attrs.getRequest();

        // 跳过健康检查、Swagger、静态资源
        String uri = request.getRequestURI();
        if (uri.startsWith("/actuator") || uri.startsWith("/swagger") || uri.startsWith("/v3/api-docs")
                || uri.startsWith("/doc.html") || uri.startsWith("/webjars") || uri.startsWith("/api/ws/")) {
            return joinPoint.proceed();
        }

        long startTime = System.currentTimeMillis();
        SysOperLog operLog = new SysOperLog();

        try {
            // 填充基本信息
            UserContext.LoginUser user = UserContext.get();
            if (user != null) {
                operLog.setTenantId(user.getTenantId());
                operLog.setUserId(user.getUserId());
                operLog.setUsername(user.getUsername());
            } else {
                operLog.setTenantId(0L);
                operLog.setUserId(0L);
                operLog.setUsername("anonymous");
            }

            operLog.setRequestUrl(uri);
            operLog.setRequestMethod(request.getMethod());
            operLog.setModule(resolveModule(uri));
            operLog.setOperType(resolveOperType(request.getMethod()));
            operLog.setOperDesc(operation.summary());

            // 请求参数（截断到 2000 字符）
            try {
                String params = buildParams(joinPoint);
                if (params.length() > 2000) {
                    params = params.substring(0, 2000) + "...";
                }
                operLog.setRequestBody(params);
            } catch (Exception e) {
                // 忽略参数序列化异常
            }

            // 执行目标方法
            Object result = joinPoint.proceed();

            // 响应结果（截断到 2000 字符）
            try {
                String respStr = objectMapper.writeValueAsString(result);
                if (respStr.length() > 2000) {
                    respStr = respStr.substring(0, 2000) + "...";
                }
                operLog.setResponseBody(respStr);
            } catch (Exception e) {
                // 忽略序列化异常
            }

            long cost = System.currentTimeMillis() - startTime;
            operLog.setCostMs(cost);
            operLog.setStatus(0); // 成功
            operLog.setCreateTime(LocalDateTime.now());

            // 检查响应是否失败
            if (result instanceof Map<?, ?> mapResult) {
                Object code = mapResult.get("code");
                if (code != null && !Integer.valueOf(200).equals(code)) {
                    operLog.setStatus(1);
                }
            }

            return result;

        } catch (Throwable e) {
            long cost = System.currentTimeMillis() - startTime;
            operLog.setCostMs(cost);
            operLog.setStatus(1);
            String msg = e.getMessage();
            if (msg != null && msg.length() > 500) {
                msg = msg.substring(0, 500);
            }
            operLog.setErrorMsg(msg);
            operLog.setCreateTime(LocalDateTime.now());

            throw e;

        } finally {
            // 异步保存到数据库（使用线程池，不阻塞主流程）
            try {
                final SysOperLog finalLog = operLog;
                Runnable task = () -> {
                    try {
                        operLogService.save(finalLog);
                    } catch (Exception e) {
                        log.error("【操作日志】 保存失败: {}", e.getMessage());
                    }
                };
                if (taskExecutor != null) {
                    taskExecutor.execute(task);
                } else {
                    new Thread(task).start();
                }
            } catch (Exception e) {
                log.error("【操作日志】 提交保存任务失败: {}", e.getMessage());
            }
        }
    }

    /**
     * 根据请求参数构建参数 JSON
     */
    private String buildParams(ProceedingJoinPoint joinPoint) {
        Map<String, Object> params = new LinkedHashMap<>();
        String[] paramNames = null;
        try {
            var signature = (org.aspectj.lang.reflect.MethodSignature) joinPoint.getSignature();
            paramNames = signature.getParameterNames();
        } catch (Exception e) {
            // 忽略
        }

        Object[] args = joinPoint.getArgs();
        for (int i = 0; i < args.length; i++) {
            String key = paramNames != null && i < paramNames.length ? paramNames[i] : "arg" + i;
            Object arg = args[i];
            // 跳过 Servlet 相关类型
            if (arg instanceof HttpServletRequest || arg instanceof HttpServletResponse) {
                continue;
            }
            // 脱敏处理：密码/密钥/Token 等敏感参数
            if (isSensitiveParam(key)) {
                params.put(key, "***");
                continue;
            }
            params.put(key, arg);
        }
        try {
            return objectMapper.writeValueAsString(params);
        } catch (Exception e) {
            return params.toString();
        }
    }

    /**
     * 判断参数名是否为敏感信息（密码/密钥/Token等）
     */
    private boolean isSensitiveParam(String paramName) {
        if (paramName == null) return false;
        String lower = paramName.toLowerCase();
        return lower.contains("password") || lower.contains("pwd")
            || lower.contains("secret") || lower.contains("token")
            || lower.contains("key") || lower.contains("code");
    }

    /**
     * 根据 URI 路径解析所属模块
     */
    private String resolveModule(String uri) {
        if (uri.contains("/market/")) return "MARKET";
        if (uri.contains("/order/")) return "ORDER";
        if (uri.contains("/resource/")) return "RESOURCE";
        if (uri.contains("/iot/")) return "IOT";
        if (uri.contains("/user/")) return "USER";
        if (uri.contains("/tenant/")) return "TENANT";
        if (uri.contains("/role/")) return "ROLE";
        if (uri.contains("/report/")) return "REPORT";
        if (uri.contains("/dashboard/")) return "DASHBOARD";
        if (uri.contains("/notification/")) return "NOTIFICATION";
        if (uri.contains("/audit/")) return "AUDIT";
        if (uri.contains("/system/")) return "SYSTEM";
        if (uri.contains("/auth/")) return "AUTH";
        if (uri.contains("/file/")) return "FILE";
        return "OTHER";
    }

    /**
     * 根据 HTTP 方法解析操作类型
     */
    private String resolveOperType(String method) {
        return switch (method) {
            case "POST" -> "CREATE";
            case "PUT" -> "UPDATE";
            case "DELETE" -> "DELETE";
            case "GET" -> "QUERY";
            default -> "HANDLE";
        };
    }
}
