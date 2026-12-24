package io.github.leticiakang.auditlog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("baseline")
class SynchronousAuditTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void oneRequestPersistsFiveAuditRecordsBeforeReturning() throws Exception {
        mvc.perform(get("/api/catalog"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(2));

        List<String> operations = jdbc.queryForList("""
                SELECT operation FROM audit_log WHERE path = ? ORDER BY id
                """, String.class, "/api/catalog");

        assertThat(operations).containsExactly(
                "CatalogData.findAll",
                "CatalogData.count",
                "CatalogData.findCategories",
                "CatalogService.list",
                "CatalogController.list");
    }
}
