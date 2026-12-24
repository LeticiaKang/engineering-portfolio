package io.github.leticiakang.auditlog.logging;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Profile("!baseline")
public class ControllerAuditAspect {

    private final AsyncAuditWriter writer;

    public ControllerAuditAspect(AsyncAuditWriter writer) {
        this.writer = writer;
    }

    @Around("""
            execution(public * io.github.leticiakang.auditlog.catalog..*Controller.*(..))
            && !@within(io.github.leticiakang.auditlog.logging.NoLogging)
            && !@annotation(io.github.leticiakang.auditlog.logging.NoLogging)
            """)
    public Object logRequest(ProceedingJoinPoint invocation) throws Throwable {
        return AuditInvocation.proceed(invocation, writer::save);
    }
}
