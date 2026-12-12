package com.ruoyi.framework.aspectj;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.ServletUtils;
import com.ruoyi.system.domain.SysOperLog;
import com.ruoyi.system.service.ISysOperLogService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 若依 @Log 操作日志切面：异步/容错写入 sys_oper_log
 */
@Aspect
@Component
public class LogAspect {

    private static final Logger log = LoggerFactory.getLogger(LogAspect.class);
    private static final ThreadLocal<Long> TIME_HOLDER = new ThreadLocal<>();

    private final ISysOperLogService operLogService;
    private final ObjectMapper objectMapper;

    public LogAspect(ISysOperLogService operLogService, ObjectMapper objectMapper) {
        this.operLogService = operLogService;
        this.objectMapper = objectMapper;
    }

    @Before("@annotation(controllerLog)")
    public void doBefore(JoinPoint joinPoint, Log controllerLog) {
        TIME_HOLDER.set(System.currentTimeMillis());
    }

    @AfterReturning(pointcut = "@annotation(controllerLog)", returning = "jsonResult")
    public void doAfterReturning(JoinPoint joinPoint, Log controllerLog, Object jsonResult) {
        handleLog(joinPoint, controllerLog, null, jsonResult);
    }

    @AfterThrowing(value = "@annotation(controllerLog)", throwing = "e")
    public void doAfterThrowing(JoinPoint joinPoint, Log controllerLog, Exception e) {
        handleLog(joinPoint, controllerLog, e, null);
    }

    private void handleLog(JoinPoint joinPoint, Log controllerLog, Exception e, Object jsonResult) {
        try {
            SysOperLog operLog = new SysOperLog();
            operLog.setStatus(e == null ? 0 : 1);
            operLog.setTitle(controllerLog.title());
            operLog.setBusinessType(controllerLog.businessType().ordinal());
            operLog.setOperatorType(controllerLog.operatorType().ordinal());
            operLog.setOperTime(LocalDateTime.now());

            Long start = TIME_HOLDER.get();
            if (start != null) {
                operLog.setCostTime(System.currentTimeMillis() - start);
            }

            LoginUser loginUser = SecurityUtils.getLoginUserOrNull();
            if (loginUser != null) {
                operLog.setOperName(loginUser.getUsername());
            }

            HttpServletRequest request = ServletUtils.getRequest();
            if (request != null) {
                operLog.setOperIp(ServletUtils.getClientIp(request));
                operLog.setOperUrl(truncate(request.getRequestURI(), 255));
                operLog.setRequestMethod(request.getMethod());
            }

            String className = joinPoint.getTarget().getClass().getName();
            String methodName = joinPoint.getSignature().getName();
            operLog.setMethod(truncate(className + "." + methodName + "()", 100));

            if (controllerLog.isSaveRequestData()) {
                operLog.setOperParam(truncate(serializeArgs(joinPoint.getArgs()), 2000));
            }
            if (controllerLog.isSaveResponseData() && jsonResult != null) {
                operLog.setJsonResult(truncate(safeJson(jsonResult), 2000));
            }
            if (e != null) {
                operLog.setErrorMsg(truncate(e.getMessage(), 2000));
            }

            operLogService.insertOperlog(operLog);
        } catch (Exception ex) {
            log.warn("写入 sys_oper_log 失败: {}", ex.getMessage());
        } finally {
            TIME_HOLDER.remove();
        }
    }

    private String serializeArgs(Object[] args) {
        if (args == null || args.length == 0) {
            return "";
        }
        List<Object> safe = new ArrayList<>();
        for (Object arg : args) {
            if (arg == null
                    || arg instanceof HttpServletRequest
                    || arg instanceof HttpServletResponse
                    || arg instanceof MultipartFile
                    || arg instanceof byte[]) {
                continue;
            }
            safe.add(arg);
        }
        return safeJson(safe);
    }

    private String safeJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception ignored) {
            return String.valueOf(obj);
        }
    }

    private String truncate(String str, int maxLen) {
        if (str == null || str.length() <= maxLen) {
            return str;
        }
        return str.substring(0, maxLen);
    }
}
