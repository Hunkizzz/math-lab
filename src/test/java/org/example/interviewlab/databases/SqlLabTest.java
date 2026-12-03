package org.example.interviewlab.databases;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SqlLabTest {

    private static SqlLab lab;

    @BeforeAll
    static void setUp() {
        lab = new SqlLab();
    }

    @AfterAll
    static void tearDown() {
        lab.close();
    }

    @Test
    void schemaAndSeedDataAreQueryable() {
        SqlLab.QueryResult count = lab.execute("SELECT COUNT(*) FROM orders");
        assertNull(count.error(), "Неожиданная ошибка SQL: " + count.error());
        assertEquals("3000", count.rows().get(0).get(0));
        assertTrue(lab.tables().contains("customers"));
        assertTrue(lab.columnsOf("orders").containsKey("customer_id"));
    }

    @Test
    void joinAndGroupByWork() {
        SqlLab.QueryResult result = lab.execute("""
                SELECT c.city, COUNT(*) AS cnt
                FROM orders o JOIN customers c ON c.id = o.customer_id
                GROUP BY c.city
                ORDER BY cnt DESC
                """);
        assertNull(result.error(), "Неожиданная ошибка SQL: " + result.error());
        assertEquals(2, result.columns().size());
        assertFalse(result.rows().isEmpty());
        assertTrue(result.rows().size() <= 10);
    }

    @Test
    void explainReturnsAPlan() {
        SqlLab.QueryResult plan = lab.explain("SELECT * FROM orders WHERE customer_id = 7");
        assertNull(plan.error());
        assertFalse(plan.rows().isEmpty());
        assertNotNull(plan.rows().get(0).get(0));
    }

    @Test
    void isolationDemoShowsRealReads() {
        SqlLab.DemoResult demo = lab.nonRepeatableRead(false);
        assertTrue(demo.steps().size() >= 4);
        assertTrue(demo.steps().stream().anyMatch(step -> step.detail().contains("total =")));
        assertFalse(demo.takeaway().isBlank());
    }

    @Test
    void indexDemoMeasuresBeforeAndAfter() {
        SqlLab.DemoResult demo = lab.indexEffect();
        assertTrue(demo.steps().size() >= 4);
        assertTrue(demo.steps().stream().anyMatch(step -> step.label().contains("До индекса")));
        assertTrue(demo.steps().stream().anyMatch(step -> step.label().contains("После индекса")));
    }

    @Test
    void lostUpdateAndNPlusOneRun() {
        SqlLab.DemoResult lost = lab.lostUpdate();
        assertTrue(lost.steps().size() >= 4);
        SqlLab.DemoResult nPlusOne = lab.nPlusOne();
        assertEquals(2, nPlusOne.steps().size());
    }

    @Test
    void invalidSqlReturnsErrorInsteadOfThrowing() {
        SqlLab.QueryResult result = lab.execute("SELECT * FROM missing_table");
        assertNotNull(result.error());
    }

    @Test
    void resetRestoresTheDataset() {
        lab.execute("DELETE FROM orders");
        assertEquals("0", lab.execute("SELECT COUNT(*) FROM orders").rows().get(0).get(0));
        lab.reset();
        assertEquals("3000", lab.execute("SELECT COUNT(*) FROM orders").rows().get(0).get(0));
    }
}
