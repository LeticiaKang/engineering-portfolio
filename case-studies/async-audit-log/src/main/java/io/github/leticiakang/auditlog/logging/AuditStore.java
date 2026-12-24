package io.github.leticiakang.auditlog.logging;

import java.sql.Timestamp;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class AuditStore {

    private final JdbcTemplate jdbc;

    public AuditStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    public void save(AuditEvent event) {
        jdbc.update("""
                INSERT INTO audit_log (http_method, path, operation, called_at, duration_ms)
                VALUES (?, ?, ?, ?, ?)
                """,
                event.method(),
                event.path(),
                event.operation(),
                Timestamp.from(event.calledAt()),
                event.durationMillis());
    }
}
