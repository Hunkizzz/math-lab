package org.example.interviewlab.math.ui;

import javafx.scene.Node;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.example.interviewlab.math.core.Combinatorics;
import org.example.interviewlab.math.core.GraphAlgorithms;
import org.example.interviewlab.math.core.Logic;
import org.example.interviewlab.ui.Ui;

/**
 * Combinatorics, propositional logic and graph algorithms.
 */
public final class DiscretePanel {

    private final org.example.interviewlab.AppContext context;
    private final com.fasterxml.jackson.databind.ObjectMapper mapper =
            new com.fasterxml.jackson.databind.ObjectMapper();
    private TextArea lastOutput;

    public DiscretePanel(org.example.interviewlab.AppContext context) {
        this.context = context;
    }

    private static String trim(double value) {
        return Math.abs(value - Math.rint(value)) < 1e-9
                ? Long.toString(Math.round(value))
                : String.format(java.util.Locale.ROOT, "%.2f", value);
    }

    private static double[][] parse(TextArea area) {
        String[] lines = area.getText().strip().split("\\R");
        double[][] result = new double[lines.length][];
        for (int i = 0; i < lines.length; i++) {
            String[] tokens = lines[i].strip().split("[,;\\s]+");
            result[i] = new double[tokens.length];
            for (int j = 0; j < tokens.length; j++) {
                result[i][j] = Double.parseDouble(tokens[j]);
            }
        }
        return result;
    }

    public Node build() {
        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getTabs().addAll(new Tab("Комбинаторика", combinatorics()),
                new Tab("Логика", logic()), new Tab("Графы", graphs()));
        return MathWidgets.scroll(MathWidgets.page("Discrete Mathematics",
                "Точные комбинаторные величины, таблицы истинности и графовые алгоритмы. "
                        + "Для больших значений перечисление вариантов не выполняется.", tabs));
    }

    private Node combinatorics() {
        TextField n = MathWidgets.field("n", "5");
        TextField k = MathWidgets.field("k", "2");
        TextArea output = MathWidgets.output(10);
        VBox card = MathWidgets.card("Комбинаторные калькуляторы",
                "Факториал, размещения и сочетания считаются в BigInteger; перестановки с повторениями "
                        + "и числа Каталана — отдельными формулами.");
        HBox fields = new HBox(8, Ui.label("n", "small"), n, Ui.label("k", "small"), k);
        card.getChildren().addAll(fields, MathWidgets.buttons(
                MathWidgets.run("Посчитать", () -> {
                    try {
                        int nn = Integer.parseInt(n.getText().strip());
                        int kk = Integer.parseInt(k.getText().strip());
                        output.setText("n! = " + Combinatorics.factorial(nn)
                                + "\nP(n,k) = " + Combinatorics.permutations(nn, kk)
                                + "\nC(n,k) = " + Combinatorics.combinations(nn, kk)
                                + "\nCatalan(n) = " + Combinatorics.catalan(nn)
                                + "\nDerangements(n) = " + Combinatorics.derangements(nn)
                                + "\nПути в сетке k×(n−k): " + Combinatorics.latticePaths(kk, nn - kk));
                    } catch (RuntimeException e) {
                        output.setText("Ошибка: " + e.getMessage());
                    }
                }),
                Ui.button("Треугольник Паскаля", () -> {
                    try {
                        int nn = Integer.parseInt(n.getText().strip());
                        StringBuilder text = new StringBuilder();
                        for (int row = 0; row <= Math.min(nn, 12); row++) {
                            text.append(Combinatorics.pascalRow(row)).append('\n');
                        }
                        output.setText(text.toString());
                    } catch (RuntimeException e) {
                        output.setText("Ошибка: " + e.getMessage());
                    }
                })), output);
        return card;
    }

    private Node logic() {
        TextField formula = MathWidgets.field("формула, например p -> q", "p -> q");
        TextField other = MathWidgets.field("вторая формула для эквивалентности", "!p | q");
        TextArea output = MathWidgets.output(14);
        VBox tableBox = new VBox(4);
        VBox card = MathWidgets.card("Логические выражения",
                "Поддерживаются переменные, !, &, |, ->, <-> и скобки. Таблица истинности строится "
                        + "полным перебором; эквивалентность проверяется на всех наборах.");
        HBox row = new HBox(8, Ui.label("F", "small"), formula);
        HBox row2 = new HBox(8, Ui.label("G", "small"), other);
        card.getChildren().addAll(row, row2, MathWidgets.buttons(
                MathWidgets.run("Таблица истинности", () -> {
                    try {
                        Logic.TruthTable table = Logic.truthTable(formula.getText());
                        tableBox.getChildren().clear();
                        GridPane grid = new GridPane();
                        grid.setHgap(14);
                        grid.setVgap(4);
                        for (int c = 0; c < table.variables().size(); c++) {
                            grid.add(Ui.label(table.variables().get(c), "small"), c, 0);
                        }
                        grid.add(Ui.label("F", "small"), table.variables().size(), 0);
                        for (int r = 0; r < table.rows().size(); r++) {
                            Logic.Row record = table.rows().get(r);
                            for (int c = 0; c < table.variables().size(); c++) {
                                grid.add(Ui.label(record.values().get(table.variables().get(c))
                                        ? "1" : "0", "mono"), c, r + 1);
                            }
                            grid.add(Ui.label(record.result() ? "1" : "0", "mono"),
                                    table.variables().size(), r + 1);
                        }
                        tableBox.getChildren().add(grid);
                        output.setText("Переменных: " + table.variables().size()
                                + "\nСтрок: " + table.rows().size()
                                + "\nТавтология: " + table.tautology()
                                + "\nПротиворечие: " + table.contradiction()
                                + "\nВыполнима: " + table.satisfiable());
                    } catch (RuntimeException e) {
                        output.setText("Ошибка: " + e.getMessage());
                    }
                }),
                Ui.button("Проверить эквивалентность", () -> {
                    try {
                        boolean equivalent = Logic.equivalent(formula.getText(), other.getText());
                        output.setText(equivalent
                                ? "Формулы эквивалентны на всех наборах значений."
                                : "Формулы не эквивалентны: существует контрпример.");
                    } catch (RuntimeException e) {
                        output.setText("Ошибка: " + e.getMessage());
                    }
                })), tableBox, output);
        return card;
    }

    private Node graphs() {
        TextField weight = MathWidgets.field("вес ребра", "1");
        TextField start = MathWidgets.field("старт", "0");
        TextArea output = MathWidgets.output(10);
        lastOutput = output;
        GraphEditor editor = new GraphEditor(weight);
        VBox card = MathWidgets.card("Графы: визуальный редактор, BFS, DFS, Дейкстра",
                "Клик по пустому месту добавляет вершину; режим «Ребро» соединяет две выбранные "
                        + "вершины весом из поля; режим «Удалить» удаляет вершину. Веса неотрицательны.");
        javafx.scene.control.ToggleGroup modes = new javafx.scene.control.ToggleGroup();
        HBox modeRow = new HBox(6);
        for (GraphEditor.Mode mode : GraphEditor.Mode.values()) {
            javafx.scene.control.ToggleButton button =
                    new javafx.scene.control.ToggleButton(mode.label());
            button.setToggleGroup(modes);
            button.setSelected(mode == GraphEditor.Mode.ADD);
            button.setOnAction(event -> editor.setMode(mode));
            modeRow.getChildren().add(button);
        }
        modeRow.getChildren().addAll(Ui.label("вес", "small"), weight);
        card.getChildren().addAll(modeRow, editor,
                new HBox(8, Ui.label("Старт", "small"), start, MathWidgets.buttons(
                        MathWidgets.run("BFS", () -> graphAction(editor, start, "bfs")),
                        Ui.button("DFS", () -> graphAction(editor, start, "dfs")),
                        Ui.button("Дейкстра", () -> graphAction(editor, start, "dijkstra")),
                        Ui.button("Компоненты", () -> {
                            try {
                                output.setText("Компоненты: "
                                        + GraphAlgorithms.components(editor.graph()));
                            } catch (RuntimeException e) {
                                output.setText("Ошибка: " + e.getMessage());
                            }
                        }),
                        Ui.button("Крускал", () -> mstAction(editor, "kruskal")),
                        Ui.button("Прим", () -> mstAction(editor, "prim")),
                        Ui.button("Двудольный", () -> {
                            try {
                                java.util.List<java.util.List<Integer>> parts =
                                        GraphAlgorithms.bipartition(editor.graph());
                                output.setText(parts.isEmpty()
                                        ? "Граф не двудольный: найден цикл нечётной длины."
                                        : "Граф двудольный. Доли: " + parts);
                            } catch (RuntimeException e) {
                                output.setText("Ошибка: " + e.getMessage());
                            }
                        }),
                        Ui.button("Эйлер", () -> {
                            try {
                                GraphAlgorithms.EulerResult result =
                                        GraphAlgorithms.eulerian(editor.graph());
                                output.setText("Эйлеров цикл: " + result.hasCircuit()
                                        + "\nЭйлеров путь: " + result.hasPath()
                                        + "\nНечётных вершин: " + result.oddVertices()
                                        + "\n" + result.note());
                            } catch (RuntimeException e) {
                                output.setText("Ошибка: " + e.getMessage());
                            }
                        }),
                        Ui.button("Паросочетание", () -> {
                            try {
                                GraphAlgorithms.MatchingResult result =
                                        GraphAlgorithms.maximumMatching(editor.graph());
                                output.setText("Максимальное паросочетание: " + result.size()
                                        + "\nПары: " + result.pairs().stream()
                                        .map(pair -> "(" + pair[0] + ", " + pair[1] + ")")
                                        .toList());
                            } catch (RuntimeException e) {
                                output.setText("Ошибка: " + e.getMessage());
                            }
                        }),
                        Ui.button("Матрица смежности", () -> {
                            double[][] graph = editor.graph();
                            StringBuilder text = new StringBuilder();
                            for (double[] row : graph) {
                                for (int c = 0; c < row.length; c++) {
                                    text.append(c == 0 ? "" : " ").append(trim(row[c]));
                                }
                                text.append('\n');
                            }
                            output.setText(text.toString());
                        }),
                        Ui.button("Сохранить граф", () -> {
                            try {
                                context.progress().saveDesign("math-graph",
                                        mapper.writeValueAsString(editor.graph()));
                                output.setText("Граф сохранён в прогрессе (math-graph).");
                            } catch (RuntimeException | com.fasterxml.jackson.core.JsonProcessingException e) {
                                output.setText("Ошибка сохранения: " + e.getMessage());
                            }
                        }),
                        Ui.button("Загрузить граф", () -> {
                            try {
                                String json = context.progress().savedDesign("math-graph")
                                        .orElseThrow(() -> new IllegalStateException("Сохранённого графа нет"));
                                editor.setGraph(mapper.readValue(json, double[][].class));
                                output.setText("Граф загружен из прогресса.");
                            } catch (Exception e) {
                                output.setText("Ошибка загрузки: " + e.getMessage());
                            }
                        }),
                        Ui.button("Экспорт в файл", () -> {
                            try {
                                javafx.stage.FileChooser chooser = new javafx.stage.FileChooser();
                                chooser.setTitle("Экспорт графа");
                                chooser.setInitialFileName("math-graph.json");
                                chooser.getExtensionFilters().add(
                                        new javafx.stage.FileChooser.ExtensionFilter("JSON", "*.json"));
                                java.io.File file = chooser.showSaveDialog(editor.getScene().getWindow());
                                if (file == null) {
                                    return;
                                }
                                java.nio.file.Files.writeString(file.toPath(),
                                        mapper.writerWithDefaultPrettyPrinter()
                                                .writeValueAsString(editor.graph()),
                                        java.nio.charset.StandardCharsets.UTF_8);
                                output.setText("Граф экспортирован: " + file.getAbsolutePath());
                            } catch (Exception e) {
                                output.setText("Ошибка экспорта: " + e.getMessage());
                            }
                        }),
                        Ui.button("Импорт из файла", () -> {
                            try {
                                javafx.stage.FileChooser chooser = new javafx.stage.FileChooser();
                                chooser.setTitle("Импорт графа");
                                chooser.getExtensionFilters().add(
                                        new javafx.stage.FileChooser.ExtensionFilter("JSON", "*.json"));
                                java.io.File file = chooser.showOpenDialog(editor.getScene().getWindow());
                                if (file == null) {
                                    return;
                                }
                                String json = java.nio.file.Files.readString(file.toPath(),
                                        java.nio.charset.StandardCharsets.UTF_8);
                                editor.setGraph(mapper.readValue(json, double[][].class));
                                output.setText("Граф импортирован: " + file.getAbsolutePath());
                            } catch (Exception e) {
                                output.setText("Ошибка импорта: " + e.getMessage());
                            }
                        }))),
                output);
        return card;
    }

    private void mstAction(GraphEditor editor, String algorithm) {
        try {
            double[][] graph = editor.graph();
            GraphAlgorithms.MstResult result = algorithm.equals("kruskal")
                    ? GraphAlgorithms.kruskal(graph)
                    : GraphAlgorithms.prim(graph, 0);
            StringBuilder text = new StringBuilder(algorithm.equals("kruskal")
                    ? "Крускал:\n" : "Прим (старт 0):\n");
            for (GraphAlgorithms.Edge edge : result.edges()) {
                text.append(edge.from()).append(" — ").append(edge.to())
                        .append("  вес ").append(trim(edge.weight())).append('\n');
            }
            text.append("Суммарный вес: ").append(trim(result.totalWeight()))
                    .append("\nСвязный граф: ").append(result.connected());
            outputText(text.toString());
        } catch (RuntimeException e) {
            outputText("Ошибка: " + e.getMessage());
        }
    }

    private void graphAction(GraphEditor editor, TextField startField, String kind) {
        try {
            double[][] graph = editor.graph();
            int start = Integer.parseInt(startField.getText().strip());
            if (kind.equals("bfs")) {
                outputText("BFS: " + GraphAlgorithms.bfs(graph, start));
            } else if (kind.equals("dfs")) {
                outputText("DFS: " + GraphAlgorithms.dfs(graph, start));
            } else {
                GraphAlgorithms.DijkstraResult result = GraphAlgorithms.dijkstra(graph, start);
                StringBuilder text = new StringBuilder("Дейкстра от " + start + ":\n");
                for (int i = 0; i < result.distance().length; i++) {
                    text.append(i).append(": ")
                            .append(Double.isInfinite(result.distance()[i]) ? "∞"
                                    : trim(result.distance()[i]))
                            .append("  путь ").append(result.pathTo(i)).append('\n');
                }
                outputText(text.toString());
            }
        } catch (RuntimeException e) {
            outputText("Ошибка: " + e.getMessage());
        }
    }

    private void outputText(String text) {
        if (lastOutput != null) {
            lastOutput.setText(text);
        }
    }
}
