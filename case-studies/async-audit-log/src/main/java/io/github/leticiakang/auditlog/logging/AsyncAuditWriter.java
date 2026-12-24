package io.github.leticiakang.auditlog.logging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class AsyncAuditWriter {

    private static final Logger logger = LoggerFactory.getLogger(AsyncAuditWriter.class);

    private final AuditStore auditStore;

    public AsyncAuditWriter(AuditStore auditStore) {
        this.auditStore = auditStore;
    }

    @Async("logExecutor")
    public void save(AuditEvent event) {
        try {
            auditStore.save(event);
        } catch (RuntimeException failure) {
            logger.error("Audit write failed for {}", event.operation(), failure);
        }
    }
}
