package io.github.leticiakang.auditlog.logging;

import java.time.Instant;

public record AuditEvent(
        String method,
        String path,
        String operation,
        Instant calledAt,
        long durationMillis
) {
}
