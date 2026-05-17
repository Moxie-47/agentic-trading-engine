package com.agentic.trading.support;

import com.agentic.trading.config.JpaAuditingConfig;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase.Replace;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.Commit;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Repository slice base. Uses dev docker-compose Postgres directly.
 *
 * @Commit + TRUNCATE before each test is essential:
 *   - @DataJpaTest's default rollback hits a Timescale chunk-visibility hazard
 *     where Hibernate's composite-key load (WHERE (a,b) IN ((?,?))) fails with
 *     "could not open relation with OID N" on the same-transaction chunk.
 *   - TRUNCATE keeps the parent hypertable OID stable (only chunks drop), so
 *     Hibernate's cached prepared statements stay valid across tests.
 *
 * Tests must still use unique IDs (UUID.randomUUID()) to avoid PK collisions
 * within a single test method.
 */
@DataJpaTest(properties = {
    "spring.jpa.hibernate.ddl-auto=validate",
    "spring.flyway.enabled=true"
})
@AutoConfigureTestDatabase(replace = Replace.NONE)
@Import(JpaAuditingConfig.class)
@Commit
public abstract class AbstractDataJpaTest {

    private static final String JDBC_URL =
        System.getenv().getOrDefault("TEST_DB_URL", "jdbc:postgresql://localhost:5432/trading");
    private static final String JDBC_USER =
        System.getenv().getOrDefault("TEST_DB_USER", "trading");
    private static final String JDBC_PASS =
        System.getenv().getOrDefault("TEST_DB_PASS", "trading");

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void truncateAll() {
        TestSchemaReset.truncateAll(jdbcTemplate);
    }

    @DynamicPropertySource
    static void registerProps(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", () -> JDBC_URL);
        r.add("spring.datasource.username", () -> JDBC_USER);
        r.add("spring.datasource.password", () -> JDBC_PASS);
    }
}
