package kz.agromarket.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/** Дерекқор: Flyway миграциялары қолданылды, Hibernate кестелерді тексеріп (validate) қабылдады */
@DisplayName("Integration · Дерекқор схемасы")
class SchemaIntegrationTest extends IntegrationTestBase {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    @DisplayName("V1, V2, V3 миграциялары сәтті орындалды, 15 кесте бар")
    void migrationsApplied() {
        Integer applied = jdbc.queryForObject(
                "select count(*) from flyway_schema_history where success", Integer.class);
        Integer tables = jdbc.queryForObject("""
                select count(*) from information_schema.tables
                where table_schema = 'public' and table_name <> 'flyway_schema_history'
                """, Integer.class);

        assertTrue(applied >= 3);
        assertEquals(15, tables.intValue());
    }

    @Test
    @DisplayName("Seed-деректер: 4 өңір, 6 санат, 3 промокод, демо пайдаланушылар")
    void seedData() {
        assertEquals(4, count("regions"));
        assertEquals(6, count("categories"));
        assertEquals(3, count("promo_codes"));
        assertEquals(1, jdbc.queryForObject("select count(*) from users where email = 'admin@agromarket.kz'",
                Integer.class).intValue());
    }

    private int count(String table) {
        return jdbc.queryForObject("select count(*) from " + table, Integer.class);
    }
}
