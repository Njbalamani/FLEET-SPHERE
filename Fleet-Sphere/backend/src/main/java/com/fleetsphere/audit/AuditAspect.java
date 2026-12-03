package com.fleetsphere.audit;

import com.fleetsphere.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class AuditAspect {

    private final AuditService auditService;

    public AuditAspect(AuditService auditService) {
        this.auditService = auditService;
    }

    @Around("@annotation(audited)")
    public Object record(ProceedingJoinPoint joinPoint, Audited audited) throws Throwable {
        Object result = joinPoint.proceed();
        String entityId = extractEntityId(joinPoint.getArgs(), result);
        auditService.log(audited.action(), audited.entityType(), entityId, describe(joinPoint.getArgs()));
        return result;
    }

    private String extractEntityId(Object[] args, Object result) {
        Object value = result;
        if (value instanceof com.fleetsphere.common.ApiResponse<?> response) {
            value = response.data();
        }
        if (value instanceof BaseEntity entity && entity.getId() != null) {
            return entity.getId().toString();
        }
        for (Object arg : args) {
            if (arg instanceof java.util.UUID uuid) {
                return uuid.toString();
            }
            if (arg instanceof BaseEntity entity && entity.getId() != null) {
                return entity.getId().toString();
            }
        }
        return null;
    }

    private String describe(Object[] args) {
        StringBuilder builder = new StringBuilder();
        for (Object arg : args) {
            if (arg == null || arg instanceof java.util.UUID || arg instanceof org.springframework.data.domain.Pageable) {
                continue;
            }
            String text = arg.toString();
            builder.append(arg.getClass().getSimpleName()).append('=')
                    .append(text.length() > 500 ? text.substring(0, 500) : text).append(';');
        }
        return builder.toString();
    }
}
