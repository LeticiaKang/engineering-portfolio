package io.github.leticiakang.auditlog;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ControllerAuditTest {

    private final AtomicInteger submittedTasks = new AtomicInteger();

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    @Qualifier("logExecutor")
    private ThreadPoolTaskExecutor logExecutor;

    @BeforeEach
    void trackEachSubmission() {
        logExecutor.setTaskDecorator(task -> {
            submittedTasks.incrementAndGet();
            return task;
        });
    }

    @Test
    void oneRequestSubmitsAndPersistsOneControllerAuditRecord() throws Exception {
        mvc.perform(get("/api/catalog"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(2));

        assertThat(submittedTasks.get()).isEqualTo(1);
        await().atMost(5, SECONDS).untilAsserted(() -> assertThat(jdbc.queryForList("""
                SELECT operation FROM audit_log WHERE path = ? ORDER BY id
                """, String.class, "/api/catalog")).containsExactly("CatalogController.list"));
    }

    @Test
    void noLoggingEndpointDoesNotSubmitAnAuditTask() throws Exception {
        mvc.perform(get("/api/catalog/options"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value("books"));

        assertThat(submittedTasks.get()).isZero();
    }
}
