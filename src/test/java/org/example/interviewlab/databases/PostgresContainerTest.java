package org.example.interviewlab.databases;

import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integration test for the real PostgreSQL mode against a Testcontainers-managed server.
 *
 * <p>It is skipped automatically on machines without Docker. On a Docker-enabled machine it proves
 * that the optional PostgreSQL path really executes queries and returns real EXPLAIN plans.</p>
 */
@Testcontainers(disabledWithoutDocker = true)
class PostgresContainerTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine");

    @Test
    void realPostgresExecutesQueriesAndExplains() {
        try (PostgresLab lab = new PostgresLab()) {
            try {
                lab.connect(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
            } catch (Exception e) {
                throw new AssertionError("Не удалось подключиться к контейнеру PostgreSQL: " + e.getMessage(), e);
            }
            assertTrue(lab.connected());
            assertTrue(lab.label().toLowerCase().contains("postgresql"), lab.label());

            SqlLab.QueryResult create = lab.execute("""
                    CREATE TABLE orders (
                        id INT PRIMARY KEY,
                        customer_id INT NOT NULL,
                        total NUMERIC(12,2) NOT NULL
                    )""");
            assertNull(create.error(), "CREATE: " + create.error());
            lab.execute("INSERT INTO orders(id, customer_id, total) VALUES (1, 42, 99.50), (2, 42, 10.00)");
            lab.execute("CREATE INDEX idx_orders_customer ON orders(customer_id)");

            SqlLab.QueryResult sum = lab.execute(
                    "SELECT customer_id, SUM(total) FROM orders GROUP BY customer_id");
            assertNull(sum.error(), "SELECT: " + sum.error());
            assertEquals(1, sum.rows().size());
            assertEquals("109.50", sum.rows().get(0).get(1));

            SqlLab.QueryResult plan = lab.explain("SELECT * FROM orders WHERE customer_id = 42", false);
            assertNull(plan.error(), "EXPLAIN: " + plan.error());
            assertFalse(plan.rows().isEmpty());
            assertTrue(plan.rows().stream().anyMatch(row -> row.get(0).contains("Scan")),
                    "Ожидался план PostgreSQL: " + plan.rows());
        }
    }
}
