package io.github.leticiakang.auditlog.logging;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Profile("baseline")
public class SynchronousAuditAspect {

    private final AuditStore auditStore;

    public SynchronousAuditAspect(AuditStore auditStore) {
        this.auditStore = auditStore;
    }

    @Around("execution(public * io.github.leticiakang.auditlog.catalog..*(..))")
    public Object logInvocation(ProceedingJoinPoint invocation) throws Throwable {
        return AuditInvocation.proceed(invocation, auditStore::save);
    }
}
