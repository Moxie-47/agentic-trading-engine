package com.agentic.trading.support;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

/**
 * Base for full-Spring integration tests. Uses the docker-compose stack already
 * running on the developer machine (Postgres :5432, Redis :6380). Schema is
 * managed by Flyway at app boot; tests TRUNCATE transactional + hypertable data
 * before each method but leave Flyway-seeded reference tables intact (see
 * {@link TestSchemaReset}).
 */
@SpringBootTest(webEnvironment = RANDOM_PORT)
@ActiveProfiles("test")
public abstract class AbstractIntegrationTest {

    private static final String JDBC_URL =
        System.getenv().getOrDefault("TEST_DB_URL", "jdbc:postgresql://localhost:5432/trading");
    private static final String JDBC_USER =
        System.getenv().getOrDefault("TEST_DB_USER", "trading");
    private static final String JDBC_PASS =
        System.getenv().getOrDefault("TEST_DB_PASS", "trading");
    private static final String REDIS_HOST =
        System.getenv().getOrDefault("TEST_REDIS_HOST", "localhost");
    private static final String REDIS_PORT =
        System.getenv().getOrDefault("TEST_REDIS_PORT", "6380");

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @BeforeEach
    void truncateAll() {
        try {
            redisTemplate.getConnectionFactory().getConnection().serverCommands().flushDb();
        } catch (Exception ignored) { }
        TestSchemaReset.truncateAll(jdbcTemplate);
    }

    @DynamicPropertySource
    static void registerProps(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", () -> JDBC_URL);
        r.add("spring.datasource.username", () -> JDBC_USER);
        r.add("spring.datasource.password", () -> JDBC_PASS);
        r.add("spring.data.redis.host", () -> REDIS_HOST);
        r.add("spring.data.redis.port", () -> REDIS_PORT);
        r.add("trading.searxng.base-url", WireMockHolder::baseUrl);
        r.add("trading.synthetic-feed.seed", () -> "42");
    }
}
