package org.example.interviewlab.databases;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.example.interviewlab.AppContext;
import org.example.interviewlab.ui.Ui;

import java.util.List;

/**
 * SQL Playground: real H2 execution, EXPLAIN, transaction and index experiments.
 */
public final class SqlPlaygroundView {

    private final AppContext context;
    private final SqlLab lab;
    private final TextArea editor = new TextArea();
    private final TextArea planArea = new TextArea();
    private final Label status = new Label();
    private final TableView<ObservableList<String>> results = new TableView<>();
    private final ListView<String> history = new ListView<>();
    private final VBox demoBox = new VBox(4);
    private final ObservableList<String> historyItems = FXCollections.observableArrayList();

    public SqlPlaygroundView(AppContext context) {
        this.context = context;
        this.lab = context.sqlLab();
    }

    public Node build() {
        javafx.scene.control.TabPane engines = new javafx.scene.control.TabPane();
        engines.setTabClosingPolicy(javafx.scene.control.TabPane.TabClosingPolicy.UNAVAILABLE);
        engines.getTabs().addAll(new javafx.scene.control.Tab("H2 (встроенная)", h2Pane()),
                new javafx.scene.control.Tab("PostgreSQL (внешний сервер)", postgresPane()));
        return engines;
    }

    private Node h2Pane() {
        BorderPane root = new BorderPane();
        root.setTop(header());
        root.setLeft(sidebar());
        root.setCenter(workspace());
        root.setBottom(statusBar());
        return root;
    }

    private Node postgresPane() {
        VBox root = new VBox(10);
        root.setPadding(new javafx.geometry.Insets(16, 18, 14, 18));

        Label title = Ui.label("PostgreSQL: реальный сервер", "h1");
        Label subtitle = Ui.label("Опциональный режим: подключитесь к своему PostgreSQL, и запросы, "
                + "EXPLAIN и ANALYZE будут выполняться на нём. Сервер в поставку не входит; без "
                + "подключения используйте встроенную H2 (планы отличаются).", "muted");
        subtitle.setWrapText(true);

        TextField url = new TextField("jdbc:postgresql://localhost:5432/postgres");
        TextField user = new TextField("postgres");
        javafx.scene.control.PasswordField password = new javafx.scene.control.PasswordField();
        password.setPromptText("пароль");
        Label status = new Label("не подключено");
        status.getStyleClass().add("muted");
        PostgresLab postgres = new PostgresLab();

        TextArea editor = new TextArea("""
                SELECT table_name, table_type
                FROM information_schema.tables
                WHERE table_schema = 'public'
                ORDER BY table_name;""");
        editor.setPrefRowCount(7);
        editor.getStyleClass().add("mono");

        TableView<ObservableList<String>> results = new TableView<>();
        results.setPlaceholder(new Label("Выполните запрос"));
        results.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        TextArea plan = new TextArea();
        plan.setEditable(false);
        plan.getStyleClass().add("mono");
        plan.setPrefRowCount(10);

        Button connect = Ui.primary("Подключиться", () -> {
            try {
                postgres.connect(url.getText().strip(), user.getText().strip(), password.getText());
                status.setText("подключено: " + postgres.label());
                status.getStyleClass().setAll("ok-text", "small");
            } catch (Exception e) {
                status.setText("ошибка: " + e.getMessage());
                status.getStyleClass().setAll("error-text", "small");
            }
        });
        Button disconnect = Ui.button("Отключиться", () -> {
            postgres.close();
            status.setText("не подключено");
            status.getStyleClass().setAll("muted");
        });
        Button run = Ui.button("▶ Выполнить", () -> {
            SqlLab.QueryResult result = postgres.execute(editor.getText());
            fill(results, result);
            status.setText(result.error() == null
                    ? "строк: " + result.rows().size() + " · " + result.durationMs() + " мс"
                    : "ошибка: " + result.error());
            if (result.error() != null) {
                plan.setText(result.error());
            }
        });
        Button explain = Ui.button("EXPLAIN", () -> {
            SqlLab.QueryResult result = postgres.explain(editor.getText(), false);
            plan.setText(joinPlan(result));
        });
        Button analyze = Ui.button("EXPLAIN ANALYZE", () -> {
            SqlLab.QueryResult result = postgres.explain(editor.getText(), true);
            plan.setText(joinPlan(result));
        });

        HBox connection = new HBox(8, Ui.label("JDBC URL", "small"), url,
                Ui.label("user", "small"), user, password, connect, disconnect);
        connection.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        HBox.setHgrow(url, Priority.ALWAYS);
        HBox actions = new HBox(8, run, explain, analyze, status);
        actions.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        javafx.scene.control.TabPane resultTabs = new javafx.scene.control.TabPane();
        resultTabs.setTabClosingPolicy(javafx.scene.control.TabPane.TabClosingPolicy.UNAVAILABLE);
        resultTabs.getTabs().addAll(new javafx.scene.control.Tab("Результаты", results),
                new javafx.scene.control.Tab("План", plan));
        VBox.setVgrow(resultTabs, Priority.ALWAYS);

        Label warning = Ui.label("Ограничение: для EXPLAIN ANALYZE на реальных данных нужны права и "
                + "осторожность — запрос действительно выполняется. Не запускайте ANALYZE для UPDATE/DELETE "
                + "без понимания последствий.", "warn-text", "small");
        warning.setWrapText(true);

        root.getChildren().addAll(title, subtitle, connection, editor, actions, resultTabs, warning);
        return new javafx.scene.control.ScrollPane(root);
    }

    private void fill(TableView<ObservableList<String>> table, SqlLab.QueryResult result) {
        table.getItems().clear();
        table.getColumns().clear();
        if (result.error() != null) {
            table.setPlaceholder(new Label("Ошибка: " + result.error()));
            return;
        }
        for (int i = 0; i < result.columns().size(); i++) {
            final int index = i;
            var column = new javafx.scene.control.TableColumn<ObservableList<String>, String>(
                    result.columns().get(i));
            column.setCellValueFactory(data -> new ReadOnlyStringWrapper(
                    index < data.getValue().size() ? data.getValue().get(index) : ""));
            column.setPrefWidth(150);
            table.getColumns().add(column);
        }
        for (List<String> row : result.rows()) {
            table.getItems().add(FXCollections.observableArrayList(row));
        }
    }

    private String joinPlan(SqlLab.QueryResult result) {
        if (result.error() != null) {
            return result.error();
        }
        StringBuilder builder = new StringBuilder();
        for (List<String> row : result.rows()) {
            builder.append(String.join(" ", row)).append('\n');
        }
        return builder.toString();
    }

    private Node header() {
        Label title = Ui.label("SQL Playground", "h1");
        Label subtitle = Ui.label(lab.engineDescription() + " · запросы, EXPLAIN и транзакции выполняются "
                + "по-настоящему. Это не PostgreSQL: планы и детали изоляции отличаются.", "muted");
        subtitle.setWrapText(true);
        subtitle.setMaxWidth(980);
        VBox box = new VBox(4, title, subtitle);
        box.setPadding(new javafx.geometry.Insets(16, 18, 8, 18));
        return box;
    }

    private Node sidebar() {
        VBox box = new VBox(8);
        box.setPrefWidth(260);
        box.setPadding(new javafx.geometry.Insets(8, 10, 8, 18));

        ListView<String> tables = new ListView<>(FXCollections.observableArrayList(lab.tables()));
        tables.setPrefHeight(170);
        tables.getSelectionModel().selectedItemProperty().addListener((observable, old, table) -> {
            if (table != null) {
                editor.setText("SELECT * FROM " + table + " LIMIT 20;");
                runQuery(true);
            }
        });

        Button reset = Ui.button("Пересоздать БД", () -> {
            lab.reset();
            historyItems.clear();
            runQuery(false);
            appendStatus("База пересоздана: схема и данные восстановлены.");
        });

        VBox demos = new VBox(6,
                Ui.label("Эксперименты", "h3"),
                demoButton("Non-repeatable read (READ COMMITTED)", () -> {
                    showDemo(lab.nonRepeatableRead(false));
                }),
                demoButton("Non-repeatable read (REPEATABLE READ)", () -> {
                    showDemo(lab.nonRepeatableRead(true));
                }),
                demoButton("Lost update", () -> showDemo(lab.lostUpdate())),
                demoButton("Индекс: план и время", () -> showDemo(lab.indexEffect())),
                demoButton("N+1 vs JOIN", () -> showDemo(lab.nPlusOne())));

        box.getChildren().addAll(Ui.label("Таблицы", "h3"), tables, reset, demos);
        return new javafx.scene.control.ScrollPane(box);
    }

    private Button demoButton(String text, Runnable action) {
        Button button = Ui.button(text);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setAlignment(Pos.CENTER_LEFT);
        button.setOnAction(event -> action.run());
        return button;
    }

    private Node workspace() {
        editor.setPrefRowCount(7);
        editor.getStyleClass().add("mono");
        editor.setText("""
                SELECT c.city, COUNT(*) AS orders_count, SUM(o.total) AS revenue
                FROM orders o
                JOIN customers c ON c.id = o.customer_id
                WHERE o.status <> 'CANCELLED'
                GROUP BY c.city
                ORDER BY revenue DESC;""");

        Button run = Ui.primary("▶ Выполнить", () -> runQuery(true));
        Button explain = Ui.button("EXPLAIN", this::explainQuery);
        Button clear = Ui.button("Очистить", () -> {
            editor.clear();
            results.getItems().clear();
            planArea.clear();
        });
        HBox toolbar = new HBox(8, run, explain, clear, Ui.hSpacer(),
                Ui.label("Ctrl+Enter — выполнить", "muted", "small"));
        toolbar.setAlignment(Pos.CENTER_LEFT);
        editor.setOnKeyPressed(event -> {
            if (new KeyCodeCombination(KeyCode.ENTER, KeyCombination.CONTROL_DOWN)
                    .match(event)) {
                runQuery(true);
                event.consume();
            }
        });

        results.setPlaceholder(new Label("Выполните запрос, чтобы увидеть результат"));
        results.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(results, Priority.ALWAYS);

        planArea.setEditable(false);
        planArea.getStyleClass().add("mono");
        planArea.setPrefRowCount(10);

        history.setItems(historyItems);
        VBox historyBox = new VBox(history);
        VBox.setVgrow(history, Priority.ALWAYS);

        demoBox.setPadding(new javafx.geometry.Insets(8));

        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getTabs().addAll(
                new Tab("Результаты", results),
                new Tab("План", planArea),
                new Tab("История", historyBox),
                new Tab("Демонстрации", new javafx.scene.control.ScrollPane(demoBox)));
        VBox.setVgrow(tabs, Priority.ALWAYS);

        VBox box = new VBox(8, editor, toolbar, tabs);
        box.setPadding(new javafx.geometry.Insets(8, 18, 8, 8));
        VBox.setVgrow(box, Priority.ALWAYS);
        return box;
    }

    private Node statusBar() {
        status.getStyleClass().add("muted");
        status.getStyleClass().add("small");
        HBox bar = new HBox(8, status);
        bar.setPadding(new javafx.geometry.Insets(4, 18, 8, 18));
        return bar;
    }

    private void runQuery(boolean record) {
        String sql = editor.getText();
        if (sql == null || sql.isBlank()) {
            appendStatus("Пустой запрос.");
            return;
        }
        SqlLab.QueryResult result = lab.execute(sql);
        results.getItems().clear();
        results.getColumns().clear();
        if (result.error() != null) {
            results.setPlaceholder(new Label("Ошибка: " + result.error()));
            appendStatus("Ошибка выполнения: " + result.error());
            planArea.setText(result.error());
            return;
        }
        if (!result.query()) {
            appendStatus("Обновлено строк: " + result.updateCount() + " · " + result.durationMs() + " мс");
            return;
        }
        for (int i = 0; i < result.columns().size(); i++) {
            final int columnIndex = i;
            var column = new javafx.scene.control.TableColumn<ObservableList<String>, String>(
                    result.columns().get(i));
            column.setCellValueFactory(data -> new ReadOnlyStringWrapper(
                    columnIndex < data.getValue().size() ? data.getValue().get(columnIndex) : ""));
            column.setPrefWidth(140);
            results.getColumns().add(column);
        }
        for (List<String> row : result.rows()) {
            results.getItems().add(FXCollections.observableArrayList(row));
        }
        appendStatus("Строк: " + result.rows().size() + " · " + result.durationMs() + " мс");
        if (record) {
            historyItems.add(0, String.format("%4d ms · %s", result.durationMs(),
                    sql.replace('\n', ' ').strip()));
            if (historyItems.size() > 60) {
                historyItems.remove(60, historyItems.size());
            }
        }
    }

    private void explainQuery() {
        String sql = editor.getText();
        if (sql == null || sql.isBlank()) {
            appendStatus("Пустой запрос.");
            return;
        }
        SqlLab.QueryResult result = lab.explain(sql);
        if (result.error() != null) {
            planArea.setText("Ошибка EXPLAIN: " + result.error());
            appendStatus("EXPLAIN не удался.");
            return;
        }
        StringBuilder builder = new StringBuilder();
        for (List<String> row : result.rows()) {
            builder.append(String.join(" ", row)).append('\n');
        }
        planArea.setText(builder.toString());
        appendStatus("План получен (H2). Для PostgreSQL используйте EXPLAIN (ANALYZE, BUFFERS).");
        historyItems.add(0, "EXPLAIN · " + sql.replace('\n', ' ').strip());
    }

    private void showDemo(SqlLab.DemoResult demo) {
        demoBox.getChildren().clear();
        demoBox.getChildren().add(Ui.label(demo.title(), "h2"));
        for (SqlLab.DemoStep step : demo.steps()) {
            VBox stepBox = new VBox(2,
                    Ui.label(step.label(), "card-title"),
                    Ui.label(step.detail(), "mono", "small"));
            stepBox.getStyleClass().add("card-flat");
            demoBox.getChildren().add(stepBox);
        }
        VBox takeaway = new VBox(4, Ui.label("Вывод", "h3"), Ui.label(demo.takeaway(), "small"));
        takeaway.getStyleClass().add("card");
        demoBox.getChildren().add(takeaway);
        appendStatus("Демонстрация выполнена: " + demo.title());
        context.progress().incrementCounter("sql:scenarios", 1);
    }

    private void appendStatus(String message) {
        status.setText(message);
    }
}
