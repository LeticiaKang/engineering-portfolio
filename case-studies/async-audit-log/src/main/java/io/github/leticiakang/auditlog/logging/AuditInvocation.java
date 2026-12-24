package io.github.leticiakang.auditlog.logging;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

final class AuditInvocation {

    private AuditInvocation() {
    }

    static Object proceed(ProceedingJoinPoint invocation, Consumer<AuditEvent> save)
            throws Throwable {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs)) {
            return invocation.proceed();
        }

        HttpServletRequest request = attrs.getRequest();
        String method = request.getMethod();
        String path = request.getRequestURI();
        Instant calledAt = Instant.now();
        long startedAt = System.nanoTime();

        Object result = invocation.proceed();
        long durationMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt);
        Signature signature = invocation.getSignature();
        String operation = signature.getDeclaringType().getSimpleName() + "." + signature.getName();

        // 요청이 끝나기 전에 저장에 필요한 값만 꺼내 워커로 전달한다.
        // Capture only the values needed by the worker while the request is active.
        save.accept(new AuditEvent(method, path, operation, calledAt, durationMillis));
        return result;
    }
}
