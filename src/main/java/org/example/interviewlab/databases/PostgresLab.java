package org.example.interviewlab.databases;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * Optional real PostgreSQL execution for the SQL Playground.
 *
 * <p>No server is bundled: the learner supplies a JDBC URL and credentials. When connected, queries
 * and EXPLAIN run on the real server, so plans match that PostgreSQL version instead of H2.</p>
 */
public final class PostgresLab implements AutoCloseable {

    private Connection connection;
    private String label = "PostgreSQL";

    public boolean connected() {
        try {
            return connection != null && !connection.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }

    public String label() {
        return label;
    }

    public void connect(String url, String user, String password) throws SQLException {
        close();
        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("Драйвер PostgreSQL не найден в classpath", e);
        }
        Properties properties = new Properties();
        if (user != null) {
            properties.setProperty("user", user);
        }
        if (password != null) {
            properties.setProperty("password", password);
        }
        properties.setProperty("loginTimeout", "5");
        properties.setProperty("connectTimeout", "5");
        connection = DriverManager.getConnection(url, properties);
        try (Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT version()")) {
            label = rs.next() ? rs.getString(1) : "PostgreSQL";
        }
    }

    public SqlLab.QueryResult execute(String sql) {
        if (!connected()) {
            return new SqlLab.QueryResult(List.of(), List.of(), 0,
                    "Нет подключения к PostgreSQL", 0, true);
        }
        long started = System.nanoTime();
        String trimmed = sql == null ? "" : sql.strip();
        if (trimmed.isEmpty()) {
            return new SqlLab.QueryResult(List.of(), List.of(), 0, "Пустой запрос", 0, true);
        }
        try (Statement statement = connection.createStatement()) {
            boolean hasResult = statement.execute(trimmed);
            long duration = (System.nanoTime() - started) / 1_000_000;
            if (!hasResult) {
                return new SqlLab.QueryResult(List.of(), List.of(), statement.getUpdateCount(),
                        null, duration, false);
            }
            try (ResultSet rs = statement.getResultSet()) {
                ResultSetMetaData meta = rs.getMetaData();
                List<String> columns = new ArrayList<>();
                for (int i = 1; i <= meta.getColumnCount(); i++) {
                    columns.add(meta.getColumnLabel(i));
                }
                List<List<String>> rows = new ArrayList<>();
                while (rs.next()) {
                    List<String> row = new ArrayList<>();
                    for (int i = 1; i <= meta.getColumnCount(); i++) {
                        Object value = rs.getObject(i);
                        row.add(value == null ? "NULL" : String.valueOf(value));
                    }
                    rows.add(row);
                }
                return new SqlLab.QueryResult(columns, rows, rows.size(), null, duration, true);
            }
        } catch (SQLException e) {
            long duration = (System.nanoTime() - started) / 1_000_000;
            return new SqlLab.QueryResult(List.of(), List.of(), 0, e.getMessage(), duration, true);
        }
    }

    /**
     * Real PostgreSQL plan: EXPLAIN (FORMAT TEXT), optionally with ANALYZE.
     */
    public SqlLab.QueryResult explain(String sql, boolean analyze) {
        String prefix = analyze ? "EXPLAIN (ANALYZE, BUFFERS, FORMAT TEXT) " : "EXPLAIN (FORMAT TEXT) ";
        return execute(prefix + sql);
    }

    @Override
    public void close() {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException ignored) {
                // closing best effort
            }
            connection = null;
        }
    }
}
