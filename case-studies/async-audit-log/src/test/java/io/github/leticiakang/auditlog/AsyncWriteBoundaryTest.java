package io.github.leticiakang.auditlog;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "spring.datasource.generate-unique-name=true")
@AutoConfigureMockMvc
class AsyncWriteBoundaryTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    @Qualifier("logExecutor")
    private ThreadPoolTaskExecutor logExecutor;

    @Test
    void httpRequestCompletesWhileTheAuditWorkerWaitsToWrite() throws Exception {
        CountDownLatch workerStarted = new CountDownLatch(1);
        CountDownLatch allowWrite = new CountDownLatch(1);
        CountDownLatch workerFinished = new CountDownLatch(1);
        AtomicReference<String> workerName = new AtomicReference<>();

        logExecutor.setTaskDecorator(task -> () -> {
            workerName.set(Thread.currentThread().getName());
            workerStarted.countDown();
            try {
                if (!allowWrite.await(10, SECONDS)) {
                    throw new IllegalStateException("Timed out waiting to write the audit record");
                }
                task.run();
            } catch (InterruptedException failure) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Audit worker was interrupted", failure);
            } finally {
                workerFinished.countDown();
            }
        });

        try (var requests = Executors.newSingleThreadExecutor()) {
            try {
                Future<Integer> status = requests.submit(
                        () -> mvc.perform(get("/api/catalog")).andReturn().getResponse().getStatus());

                assertThat(workerStarted.await(5, SECONDS)).isTrue();
                assertThat(status.get(5, SECONDS)).isEqualTo(200);
                assertThat(workerName.get()).startsWith("AuditLog-");
                assertThat(countRecords()).isZero();
            } finally {
                allowWrite.countDown();
            }
        }

        assertThat(workerFinished.await(5, SECONDS)).isTrue();
        assertThat(countRecords()).isEqualTo(1);
    }

    private int countRecords() {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM audit_log WHERE path = ?", Integer.class, "/api/catalog");
    }
}
