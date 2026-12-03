package org.example.interviewlab.databases;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.util.*;

/**
 * Embedded SQL lab.
 *
 * <p>Runs a real H2 database in memory: queries, updates, EXPLAIN and transaction experiments are
 * executed by H2, not simulated. H2 is <em>not</em> PostgreSQL: plans, isolation details and
 * optimiser behaviour differ, and the UI states this explicitly.</p>
 */
public final class SqlLab implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(SqlLab.class);
    private final String url;
    private final Connection connection;

    public SqlLab() {
        this.url = "jdbc:h2:mem:interviewlab-" + System.nanoTime()
                + ";DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=2000";
        try {
            this.connection = DriverManager.getConnection(url, "sa", "");
            createSchema();
            seed();
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось создать учебную БД H2: " + e.getMessage(), e);
        }
    }

    public String url() {
        return url;
    }

    public String engineDescription() {
        return "H2 " + engineVersion() + " (встроенная in-memory БД)";
    }

    private String engineVersion() {
        try (Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT H2VERSION()")) {
            return rs.next() ? rs.getString(1) : "?";
        } catch (SQLException e) {
            return "?";
        }
    }

    private void createSchema() throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("""
                    CREATE TABLE customers (
                        id INT PRIMARY KEY,
                        name VARCHAR(100) NOT NULL,
                        city VARCHAR(80) NOT NULL,
                        created_at DATE NOT NULL
                    )""");
            statement.execute("""
                    CREATE TABLE products (
                        id INT PRIMARY KEY,
                        name VARCHAR(120) NOT NULL,
                        category VARCHAR(60) NOT NULL,
                        price NUMERIC(10,2) NOT NULL
                    )""");
            statement.execute("""
                    CREATE TABLE orders (
                        id INT PRIMARY KEY,
                        customer_id INT NOT NULL,
                        created_at TIMESTAMP NOT NULL,
                        status VARCHAR(20) NOT NULL,
                        total NUMERIC(12,2) NOT NULL
                    )""");
            statement.execute("""
                    CREATE TABLE order_items (
                        order_id INT NOT NULL,
                        product_id INT NOT NULL,
                        quantity INT NOT NULL,
                        unit_price NUMERIC(10,2) NOT NULL
                    )""");
            statement.execute("""
                    CREATE TABLE payments (
                        id INT PRIMARY KEY,
                        order_id INT NOT NULL,
                        paid_at TIMESTAMP NOT NULL,
                        amount NUMERIC(12,2) NOT NULL,
                        payment_method VARCHAR(20) NOT NULL
                    )""");
        }
    }

    private void seed() throws SQLException {
        Random random = new Random(42);
        String[] cities = {"Москва", "Санкт-Петербург", "Казань", "Новосибирск", "Екатеринбург",
                "Нижний Новгород", "Самара", "Омск", "Ростов-на-Дону", "Уфа"};
        String[] categories = {"Books", "Electronics", "Home", "Sports", "Toys"};
        String[] statuses = {"NEW", "PAID", "SHIPPED", "CANCELLED"};
        String[] methods = {"CARD", "SBP", "WIRE"};

        try (PreparedStatement customers = connection.prepareStatement(
                "INSERT INTO customers(id, name, city, created_at) VALUES (?, ?, ?, ?)");
             PreparedStatement products = connection.prepareStatement(
                     "INSERT INTO products(id, name, category, price) VALUES (?, ?, ?, ?)");
             PreparedStatement orders = connection.prepareStatement(
                     "INSERT INTO orders(id, customer_id, created_at, status, total) VALUES (?, ?, ?, ?, ?)");
             PreparedStatement items = connection.prepareStatement(
                     "INSERT INTO order_items(order_id, product_id, quantity, unit_price) VALUES (?, ?, ?, ?)");
             PreparedStatement payments = connection.prepareStatement(
                     "INSERT INTO payments(id, order_id, paid_at, amount, payment_method) VALUES (?, ?, ?, ?, ?)")) {

            for (int id = 1; id <= 200; id++) {
                customers.setInt(1, id);
                customers.setString(2, "Customer " + id);
                customers.setString(3, cities[random.nextInt(cities.length)]);
                customers.setDate(4, java.sql.Date.valueOf("2025-01-" + (1 + random.nextInt(28))));
                customers.addBatch();
            }
            customers.executeBatch();

            for (int id = 1; id <= 50; id++) {
                products.setInt(1, id);
                products.setString(2, "Product " + id);
                products.setString(3, categories[random.nextInt(categories.length)]);
                products.setBigDecimal(4, java.math.BigDecimal.valueOf(5 + random.nextInt(200)).setScale(2));
                products.addBatch();
            }
            products.executeBatch();

            int paymentId = 1;
            for (int id = 1; id <= 3000; id++) {
                int customerId = 1 + random.nextInt(200);
                String status = statuses[random.nextInt(statuses.length)];
                java.time.LocalDateTime createdAt = java.time.LocalDateTime.of(2025, 1, 1, 0, 0)
                        .plusDays(random.nextInt(300)).plusMinutes(random.nextInt(1440));
                int itemCount = 1 + random.nextInt(3);
                java.math.BigDecimal total = java.math.BigDecimal.ZERO;
                List<int[]> lines = new ArrayList<>();
                for (int line = 0; line < itemCount; line++) {
                    int productId = 1 + random.nextInt(50);
                    int quantity = 1 + random.nextInt(3);
                    java.math.BigDecimal price = java.math.BigDecimal.valueOf(5 + random.nextInt(200));
                    total = total.add(price.multiply(java.math.BigDecimal.valueOf(quantity)));
                    lines.add(new int[]{productId, quantity, price.intValue()});
                }
                orders.setInt(1, id);
                orders.setInt(2, customerId);
                orders.setTimestamp(3, java.sql.Timestamp.valueOf(createdAt));
                orders.setString(4, status);
                orders.setBigDecimal(5, total);
                orders.addBatch();
                for (int[] line : lines) {
                    items.setInt(1, id);
                    items.setInt(2, line[0]);
                    items.setInt(3, line[1]);
                    items.setBigDecimal(4, java.math.BigDecimal.valueOf(line[2]));
                    items.addBatch();
                }
                if (!status.equals("NEW") && !status.equals("CANCELLED")) {
                    payments.setInt(1, paymentId++);
                    payments.setInt(2, id);
                    payments.setTimestamp(3, java.sql.Timestamp.valueOf(createdAt.plusHours(1)));
                    payments.setBigDecimal(4, total);
                    payments.setString(5, methods[random.nextInt(methods.length)]);
                    payments.addBatch();
                }
            }
            orders.executeBatch();
            items.executeBatch();
            payments.executeBatch();
        }
        try (Statement statement = connection.createStatement()) {
            statement.execute("ANALYZE");
        }
    }

    public QueryResult execute(String sql) {
        long started = System.nanoTime();
        String trimmed = sql == null ? "" : sql.strip();
        if (trimmed.isEmpty()) {
            return new QueryResult(List.of(), List.of(), 0, "Пустой запрос", 0, false);
        }
        try (Statement statement = connection.createStatement()) {
            boolean hasResultSet = statement.execute(trimmed);
            long duration = (System.nanoTime() - started) / 1_000_000;
            if (!hasResultSet) {
                return new QueryResult(List.of(), List.of(), statement.getUpdateCount(), null, duration, false);
            }
            try (ResultSet resultSet = statement.getResultSet()) {
                return read(resultSet, duration);
            }
        } catch (SQLException e) {
            long duration = (System.nanoTime() - started) / 1_000_000;
            return new QueryResult(List.of(), List.of(), 0, e.getMessage(), duration, true);
        }
    }

    // ------------------------------------------------------------------ schema

    private QueryResult read(ResultSet resultSet, long duration) throws SQLException {
        ResultSetMetaData meta = resultSet.getMetaData();
        int columnCount = meta.getColumnCount();
        List<String> columns = new ArrayList<>(columnCount);
        for (int i = 1; i <= columnCount; i++) {
            columns.add(meta.getColumnLabel(i));
        }
        List<List<String>> rows = new ArrayList<>();
        while (resultSet.next()) {
            List<String> row = new ArrayList<>(columnCount);
            for (int i = 1; i <= columnCount; i++) {
                Object value = resultSet.getObject(i);
                row.add(value == null ? "NULL" : String.valueOf(value));
            }
            rows.add(row);
        }
        return new QueryResult(columns, rows, rows.size(), null, duration, true);
    }

    /**
     * EXPLAIN for the given statement; returns H2's plan text.
     */
    public QueryResult explain(String sql) {
        String trimmed = sql == null ? "" : sql.strip();
        if (trimmed.isEmpty()) {
            return new QueryResult(List.of(), List.of(), 0, "Пустой запрос", 0, true);
        }
        return execute("EXPLAIN " + trimmed);
    }

    // ------------------------------------------------------------------ queries

    public List<String> tables() {
        List<String> tables = new ArrayList<>();
        try (ResultSet rs = connection.getMetaData().getTables(null, "PUBLIC", "%", new String[]{"TABLE"})) {
            while (rs.next()) {
                tables.add(rs.getString("TABLE_NAME").toLowerCase(java.util.Locale.ROOT));
            }
        } catch (SQLException e) {
            log.warn("Не удалось прочитать список таблиц: {}", e.getMessage());
        }
        return tables;
    }

    public Map<String, String> columnsOf(String table) {
        Map<String, String> columns = new LinkedHashMap<>();
        String name = table == null ? "" : table.toUpperCase(java.util.Locale.ROOT);
        try (ResultSet rs = connection.getMetaData().getColumns(null, "PUBLIC", name, "%")) {
            while (rs.next()) {
                columns.put(rs.getString("COLUMN_NAME").toLowerCase(java.util.Locale.ROOT),
                        rs.getString("TYPE_NAME"));
            }
        } catch (SQLException e) {
            log.warn("Не удалось прочитать колонки {}: {}", table, e.getMessage());
        }
        return columns;
    }

    public QueryResult preview(String table) {
        return execute("SELECT * FROM " + table + " LIMIT 20");
    }

    public void reset() {
        try (Statement statement = connection.createStatement()) {
            statement.execute("DROP ALL OBJECTS");
        } catch (SQLException e) {
            log.warn("Не удалось очистить БД: {}", e.getMessage());
        }
        try {
            createSchema();
            seed();
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось пересоздать учебную БД: " + e.getMessage(), e);
        }
    }

    /**
     * Non-repeatable read under READ COMMITTED vs REPEATABLE READ, executed for real.
     */
    public DemoResult nonRepeatableRead(boolean repeatableRead) {
        List<DemoStep> steps = new ArrayList<>();
        String isolation = repeatableRead ? "REPEATABLE_READ" : "READ_COMMITTED";
        try (Connection reader = DriverManager.getConnection(url, "sa", "");
             Connection writer = DriverManager.getConnection(url, "sa", "")) {
            reader.setAutoCommit(false);
            reader.setTransactionIsolation(repeatableRead
                    ? Connection.TRANSACTION_REPEATABLE_READ : Connection.TRANSACTION_READ_COMMITTED);
            writer.setAutoCommit(true);

            steps.add(new DemoStep("T1 BEGIN (" + isolation + ")", "Открываем транзакцию читателя"));
            steps.add(new DemoStep("T1: SELECT total FROM orders WHERE id = 1",
                    selectTotal(reader)));
            writer.createStatement().executeUpdate("UPDATE orders SET total = total + 1000 WHERE id = 1");
            steps.add(new DemoStep("T2: UPDATE orders SET total = total + 1000 WHERE id = 1",
                    "Запись зафиксирована (autocommit)"));
            steps.add(new DemoStep("T1: повторный SELECT total FROM orders WHERE id = 1",
                    selectTotal(reader)));
            reader.commit();
            steps.add(new DemoStep("T1 COMMIT", "Транзакция завершена"));
            return new DemoResult("Non-repeatable read · " + isolation, steps,
                    repeatableRead
                            ? "В H2 при REPEATABLE_READ повторный SELECT в той же транзакции должен вернуть "
                            + "исходное значение. Сверьтесь с выводом выше: поведение зависит от версии и "
                            + "реализации MVCC, поэтому в PostgreSQL проверяйте отдельно."
                            : "В READ COMMITTED каждый SELECT видит новый снимок: повторное чтение может "
                            + "вернуть другое значение. Это non-repeatable read — не ошибка БД, а следствие "
                            + "выбранного уровня изоляции.");
        } catch (SQLException e) {
            steps.add(new DemoStep("Ошибка", e.getMessage()));
            return new DemoResult("Non-repeatable read · " + isolation, steps,
                    "Сценарий прерван ошибкой БД: " + e.getMessage());
        }
    }

    private String selectTotal(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT total FROM orders WHERE id = 1")) {
            return rs.next() ? "total = " + rs.getBigDecimal(1) : "строка не найдена";
        }
    }

    /**
     * Classic lost update: two transactions read and then overwrite each other.
     */
    public DemoResult lostUpdate() {
        List<DemoStep> steps = new ArrayList<>();
        try (Connection first = DriverManager.getConnection(url, "sa", "");
             Connection second = DriverManager.getConnection(url, "sa", "")) {
            first.setAutoCommit(false);
            second.setAutoCommit(false);
            java.math.BigDecimal firstRead = readTotal(first);
            java.math.BigDecimal secondRead = readTotal(second);
            steps.add(new DemoStep("T1: SELECT total", "прочитано " + firstRead));
            steps.add(new DemoStep("T2: SELECT total", "прочитано " + secondRead));
            updateTotal(first, firstRead.add(java.math.BigDecimal.TEN));
            first.commit();
            steps.add(new DemoStep("T1: UPDATE total = read + 10, COMMIT", "записано " + firstRead.add(java.math.BigDecimal.TEN)));
            updateTotal(second, secondRead.add(java.math.BigDecimal.ONE));
            second.commit();
            steps.add(new DemoStep("T2: UPDATE total = read + 1, COMMIT",
                    "записано " + secondRead.add(java.math.BigDecimal.ONE)));
            steps.add(new DemoStep("Итог в БД", "total = " + readTotal(DriverManager.getConnection(url, "sa", ""))));
            return new DemoResult("Lost update", steps,
                    "Оба приращения не сложились: последний COMMIT перезаписал результат первого. "
                            + "Лечится SELECT ... FOR UPDATE, оптимистической блокировкой (version) "
                            + "или атомарным UPDATE total = total + ?.");
        } catch (SQLException e) {
            steps.add(new DemoStep("Ошибка", e.getMessage()));
            return new DemoResult("Lost update", steps, "Сценарий прерван: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ demos

    private java.math.BigDecimal readTotal(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT total FROM orders WHERE id = 1")) {
            return rs.next() ? rs.getBigDecimal(1) : java.math.BigDecimal.ZERO;
        }
    }

    private void updateTotal(Connection connection, java.math.BigDecimal value) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE orders SET total = ? WHERE id = 1")) {
            statement.setBigDecimal(1, value);
            statement.executeUpdate();
        }
    }

    /**
     * Real timing/plan difference before and after creating an index.
     */
    public DemoResult indexEffect() {
        List<DemoStep> steps = new ArrayList<>();
        QueryResult beforePlan = explain("SELECT * FROM orders WHERE customer_id = 42");
        long before = averageQueryTime("SELECT COUNT(*) FROM orders WHERE customer_id = 42", 5);
        steps.add(new DemoStep("До индекса · EXPLAIN", joinPlan(beforePlan)));
        steps.add(new DemoStep("До индекса · 5 запросов", before + " мс суммарно"));
        try (Statement statement = connection.createStatement()) {
            statement.execute("CREATE INDEX IF NOT EXISTS idx_orders_customer ON orders(customer_id)");
            statement.execute("ANALYZE");
        } catch (SQLException e) {
            steps.add(new DemoStep("CREATE INDEX", "Ошибка: " + e.getMessage()));
        }
        QueryResult afterPlan = explain("SELECT * FROM orders WHERE customer_id = 42");
        long after = averageQueryTime("SELECT COUNT(*) FROM orders WHERE customer_id = 42", 5);
        steps.add(new DemoStep("После индекса · EXPLAIN", joinPlan(afterPlan)));
        steps.add(new DemoStep("После индекса · 5 запросов", after + " мс суммарно"));
        return new DemoResult("Индекс и план запроса", steps,
                "План H2 меняется с seq scan на index scan; на 3000 строках выигрыш может быть незаметен — "
                        + "эффект индекса растёт с объёмом данных и селективностью. Планы PostgreSQL "
                        + "выглядят иначе (EXPLAIN ANALYZE, cost model, buffers).");
    }

    private long averageQueryTime(String sql, int repetitions) {
        long total = 0;
        for (int i = 0; i < repetitions; i++) {
            long started = System.nanoTime();
            QueryResult result = execute(sql);
            total += (System.nanoTime() - started) / 1_000_000;
            if (result.error() != null) {
                return -1;
            }
        }
        return total;
    }

    private String joinPlan(QueryResult result) {
        if (result.error() != null) {
            return result.error();
        }
        StringBuilder builder = new StringBuilder();
        for (List<String> row : result.rows()) {
            builder.append(String.join(" ", row)).append('\n');
        }
        return builder.toString().strip();
    }

    /**
     * N+1 vs a single JOIN, measured for real.
     */
    public DemoResult nPlusOne() {
        List<DemoStep> steps = new ArrayList<>();
        long joinStart = System.nanoTime();
        int rows = 0;
        try (Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("""
                     SELECT c.id, c.name, COUNT(o.id) AS order_count
                     FROM customers c LEFT JOIN orders o ON o.customer_id = c.id
                     GROUP BY c.id, c.name
                     ORDER BY c.id
                     """)) {
            while (rs.next()) {
                rows++;
            }
        } catch (SQLException e) {
            steps.add(new DemoStep("JOIN", "Ошибка: " + e.getMessage()));
            return new DemoResult("N+1 vs JOIN", steps, "Сценарий прерван.");
        }
        long joinMs = (System.nanoTime() - joinStart) / 1_000_000;
        steps.add(new DemoStep("Один JOIN-запрос", rows + " строк за " + joinMs + " мс"));

        long loopStart = System.nanoTime();
        int queries = 0;
        try (PreparedStatement customers = connection.prepareStatement("SELECT id FROM customers ORDER BY id")) {
            try (ResultSet rs = customers.executeQuery()) {
                List<Integer> ids = new ArrayList<>();
                while (rs.next()) {
                    ids.add(rs.getInt(1));
                }
                for (int id : ids) {
                    try (PreparedStatement count = connection.prepareStatement(
                            "SELECT COUNT(*) FROM orders WHERE customer_id = ?")) {
                        count.setInt(1, id);
                        try (ResultSet countRs = count.executeQuery()) {
                            countRs.next();
                            queries++;
                        }
                    }
                }
            }
        } catch (SQLException e) {
            steps.add(new DemoStep("N+1", "Ошибка: " + e.getMessage()));
        }
        long loopMs = (System.nanoTime() - loopStart) / 1_000_000;
        steps.add(new DemoStep("N+1 запросов", queries + " запросов за " + loopMs + " мс"));
        return new DemoResult("N+1 vs JOIN", steps,
                "Разница в разы — это цена round-trip'ов. В реальном приложении добавьте сетевую задержку "
                        + "и пул соединений: N+1 становится катастрофой при 100+ строках. "
                        + "Решение: JOIN, batch-загрузка или ORM fetch join с осторожностью.");
    }

    @Override
    public void close() {
        try {
            connection.close();
        } catch (SQLException e) {
            log.debug("Не удалось закрыть учебную БД: {}", e.getMessage());
        }
    }

    public record QueryResult(List<String> columns, List<List<String>> rows, int updateCount,
                              String error, long durationMs, boolean query) {
    }

    public record DemoStep(String label, String detail) {
    }

    public record DemoResult(String title, List<DemoStep> steps, String takeaway) {
    }
}
