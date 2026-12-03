package org.example.interviewlab.math.ui;

import com.fasterxml.jackson.databind.ObjectMapper;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.example.interviewlab.AppContext;
import org.example.interviewlab.math.core.Expr;
import org.example.interviewlab.ui.Ui;

import java.util.ArrayList;
import java.util.List;

/**
 * Local mathematical notebook: text and evaluable expression cells stored in the progress file.
 */
public final class NotebookPanel {

    private final AppContext context;
    private final ObjectMapper mapper = new ObjectMapper();
    private final List<Cell> cells = new ArrayList<>();
    private final VBox cellsBox = new VBox(8);
    private final Label status = MathWidgets.status();
    private javafx.scene.control.ScrollPane scroller;

    public NotebookPanel(AppContext context) {
        this.context = context;
    }

    private static ToggleButton modeButton(String text, GraphEditor editor,
                                           GraphEditor.Mode mode, ToggleGroup group, boolean selected) {
        ToggleButton button = new ToggleButton(text);
        button.setToggleGroup(group);
        button.setSelected(selected);
        button.setOnAction(event -> {
            if (!button.isSelected()) {
                button.setSelected(true);
                return;
            }
            group.selectToggle(button);
            editor.setMode(mode);
        });
        return button;
    }

    public Node build() {
        load();
        VBox card = MathWidgets.card("Mathematical Notebook",
                "Ячейки сохраняются локально в прогрессе. Формулы вычисляются встроенным движком; "
                        + "строка вида `r = 2.5` задаёт переменную для следующих ячеек при "
                        + "«Выполнить все». Это не исполнение произвольного кода.");
        javafx.scene.layout.FlowPane actions = MathWidgets.flowButtons(
                Ui.button("+ Текст", () -> {
                    cells.add(new Cell("text", "", ""));
                    rebuild();
                }),
                Ui.button("+ Формула", () -> {
                    cells.add(new Cell("math", "", ""));
                    rebuild();
                }),
                Ui.button("+ График", () -> {
                    cells.add(new Cell("plot", "sin(x)", ""));
                    rebuild();
                }),
                Ui.button("+ Граф", () -> {
                    cells.add(new Cell("graph", "[[0,1,0,0],[1,0,1,0],[0,1,0,1],[0,0,1,0]]", ""));
                    rebuild();
                }),
                Ui.button("+ Поверхность", () -> {
                    cells.add(new Cell("surface", "sin(x)*cos(y)", ""));
                    rebuild();
                }),
                MathWidgets.run("Выполнить все", this::runAll),
                Ui.button("Сохранить", this::save),
                Ui.button("Экспорт в файл", this::exportMarkdown),
                Ui.button("Экспорт в текст", this::exportText));
        actions.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        card.getChildren().addAll(actions, cellsBox, status);
        rebuild();
        scroller = MathWidgets.scroll(MathWidgets.page("Mathematical Notebook",
                "Последовательность текстовых и вычислительных ячеек — минимальная рабочая "
                        + "область для экспериментов и сохранения хода решения.", card));
        scroller.setVbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.ALWAYS);
        scroller.setHbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.NEVER);
        scroller.setPannable(true);
        return scroller;
    }

    private void revealLastCell() {
        if (scroller != null) {
            javafx.application.Platform.runLater(() -> scroller.setVvalue(scroller.getVmax()));
        }
    }

    private void rebuild() {
        cellsBox.getChildren().clear();
        for (int i = 0; i < cells.size(); i++) {
            cellsBox.getChildren().add(cellView(i));
        }
        if (cells.isEmpty()) {
            cellsBox.getChildren().add(Ui.label("Добавьте текстовую или формульную ячейку.",
                    "muted", "small"));
        }
        revealLastCell();
    }

    private Node cellView(int index) {
        Cell cell = cells.get(index);
        VBox box = new VBox(4);
        box.getStyleClass().add("card-flat");
        HBox header = new HBox(8, Ui.label((cell.type.equals("text") ? "Текст "
                : cell.type.equals("plot") ? "График "
                : cell.type.equals("graph") ? "Граф "
                : cell.type.equals("surface") ? "Поверхность " : "Формула ") + (index + 1), "small"));
        Button remove = Ui.small("Удалить", () -> {
            cells.remove(index);
            rebuild();
        });
        header.getChildren().addAll(Ui.hSpacer(), remove);
        if (cell.type.equals("text")) {
            TextArea area = new TextArea(cell.content);
            area.setPrefRowCount(3);
            area.setWrapText(true);
            area.textProperty().addListener((observable, old, value) -> cell.content = value);
            box.getChildren().addAll(header, area);
        } else if (cell.type.equals("graph")) {
            TextField weight = new TextField("1");
            weight.setPrefColumnCount(4);
            GraphEditor editor = new GraphEditor(weight, 480, 220);
            ToggleGroup modes = new ToggleGroup();
            ToggleButton add = modeButton("Вершина", editor, GraphEditor.Mode.ADD, modes, true);
            ToggleButton link = modeButton("Ребро", editor, GraphEditor.Mode.CONNECT, modes, false);
            ToggleButton erase = modeButton("Удалить", editor, GraphEditor.Mode.DELETE, modes, false);
            Button zoomOut = Ui.small("−", editor::zoomOut);
            Button zoomIn = Ui.small("+", editor::zoomIn);
            Button resetZoom = Ui.small("Сброс", editor::resetZoom);
            zoomOut.setTooltip(new javafx.scene.control.Tooltip("Уменьшить граф"));
            zoomIn.setTooltip(new javafx.scene.control.Tooltip("Увеличить граф"));
            resetZoom.setTooltip(new javafx.scene.control.Tooltip("Вернуть масштаб 100%"));
            javafx.scene.layout.FlowPane controls = new javafx.scene.layout.FlowPane(6, 6,
                    Ui.label("Вес", "small"), weight, add, link, erase,
                    zoomOut, zoomIn, resetZoom);
            controls.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            try {
                editor.setGraph(mapper.readValue(cell.content, double[][].class));
            } catch (Exception ignored) {
                // keep the default graph for a malformed cell
            }
            editor.setOnChange(() -> {
                try {
                    cell.content = mapper.writeValueAsString(editor.graph());
                } catch (Exception ignored) {
                    // the notebook keeps the previous JSON
                }
            });
            javafx.scene.control.ScrollPane graphScroll =
                    new javafx.scene.control.ScrollPane(editor);
            graphScroll.setPannable(true);
            graphScroll.setFitToWidth(false);
            graphScroll.setFitToHeight(false);
            graphScroll.setPrefViewportWidth(480);
            graphScroll.setPrefViewportHeight(240);
            graphScroll.setHbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.AS_NEEDED);
            graphScroll.setVbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.AS_NEEDED);
            graphScroll.getStyleClass().add("transparent-scroll");
            box.getChildren().addAll(header, controls, graphScroll);
        } else if (cell.type.equals("surface")) {
            TextField expression = new TextField(cell.content);
            expression.setPromptText("например sin(x)*cos(y)");
            expression.setMinWidth(0);
            expression.setMaxWidth(Double.MAX_VALUE);
            expression.textProperty().addListener((observable, old, value) -> cell.content = value);
            SurfacePlot plot = new SurfacePlot(500, 240);
            Button draw = Ui.small("Построить", () -> {
                try {
                    plot.plot(Expr.parse(expression.getText()), -3, 3, -3, 3, 45);
                } catch (RuntimeException e) {
                    cell.result = "Ошибка: " + e.getMessage();
                }
            });
            HBox row = new HBox(8, expression, draw);
            HBox.setHgrow(expression, Priority.ALWAYS);
            box.getChildren().addAll(header, row, plot);
            draw.fire();
        } else if (cell.type.equals("plot")) {
            TextField expression = new TextField(cell.content);
            expression.setPromptText("например sin(x)");
            expression.setMinWidth(0);
            expression.setMaxWidth(Double.MAX_VALUE);
            expression.textProperty().addListener((observable, old, value) -> cell.content = value);
            FunctionPlot plot = new FunctionPlot(520, 220);
            Button draw = Ui.small("Построить", () -> {
                plot.clear();
                try {
                    Expr parsed = Expr.parse(expression.getText());
                    plot.setRange(-Math.PI * 2, Math.PI * 2, -2, 2);
                    plot.addFunction(parsed, javafx.scene.paint.Color.web("#4cc2ff"), "f(x)");
                } catch (RuntimeException e) {
                    cell.result = "Ошибка: " + e.getMessage();
                }
            });
            HBox row = new HBox(8, expression, draw);
            HBox.setHgrow(expression, Priority.ALWAYS);
            box.getChildren().addAll(header, row, plot);
            draw.fire();
        } else {
            TextField expression = new TextField(cell.content);
            expression.setPromptText("например sin(x)^2 + cos(x)^2");
            expression.setMinWidth(0);
            expression.setMaxWidth(Double.MAX_VALUE);
            expression.textProperty().addListener((observable, old, value) -> cell.content = value);
            Label result = Ui.label(cell.result.isBlank() ? "—" : cell.result, "mono");
            Button run = Ui.small("Выполнить", () -> {
                cell.result = evaluate(cell.content);
                result.setText(cell.result);
            });
            HBox row = new HBox(8, expression, run);
            HBox.setHgrow(expression, Priority.ALWAYS);
            box.getChildren().addAll(header, row, result);
        }
        return box;
    }

    private void runAll() {
        java.util.Map<String, Double> variables = new java.util.LinkedHashMap<>();
        for (Cell cell : cells) {
            if (cell.type.equals("math")) {
                cell.result = evaluate(cell.content, variables);
            }
        }
        rebuild();
        status.setText("Выполнено ячеек: " + cells.stream().filter(c -> c.type.equals("math")).count()
                + " · переменных: " + variables.size());
    }

    private String evaluate(String text) {
        return evaluate(text, new java.util.LinkedHashMap<>());
    }

    private String evaluate(String text, java.util.Map<String, Double> variables) {
        try {
            String source = text.strip();
            int equals = source.indexOf('=');
            if (equals > 0 && !source.startsWith("=") && !source.contains("==")) {
                String name = source.substring(0, equals).strip();
                if (!name.matches("[A-Za-z_][A-Za-z0-9_]*")) {
                    return "Ошибка: имя переменной должно быть идентификатором";
                }
                double value = Expr.parse(source.substring(equals + 1)).eval(variables);
                variables.put(name, value);
                return name + " = " + value;
            }
            return Double.toString(Expr.parse(source).eval(variables));
        } catch (RuntimeException e) {
            return "Ошибка: " + e.getMessage();
        }
    }

    private void save() {
        try {
            context.progress().saveDesign("math-notebook", mapper.writeValueAsString(cells));
            status.setText("Notebook сохранён в прогрессе");
        } catch (Exception e) {
            status.setText("Не удалось сохранить: " + e.getMessage());
        }
    }

    private void load() {
        context.progress().savedDesign("math-notebook").ifPresent(json -> {
            try {
                Cell[] loaded = mapper.readValue(json, Cell[].class);
                cells.clear();
                cells.addAll(List.of(loaded));
                status.setText("Загружено ячеек: " + cells.size());
            } catch (Exception e) {
                status.setText("Не удалось прочитать notebook: " + e.getMessage());
            }
        });
    }

    private void exportMarkdown() {
        StringBuilder builder = new StringBuilder("# Mathematical Notebook\n\n");
        for (int i = 0; i < cells.size(); i++) {
            Cell cell = cells.get(i);
            builder.append("## Ячейка ").append(i + 1).append("\n\n");
            switch (cell.type) {
                case "text" -> builder.append(cell.content).append("\n\n");
                case "math" -> builder.append("```text\n> ").append(cell.content)
                        .append("\n= ").append(cell.result).append("\n```\n\n");
                case "plot" -> builder.append("График: `f(x) = ").append(cell.content)
                        .append("`\n\n");
                case "surface" -> builder.append("Поверхность: `z = ").append(cell.content)
                        .append("`\n\n");
                case "graph" -> builder.append("Граф (матрица смежности):\n\n```json\n")
                        .append(cell.content).append("\n```\n\n");
                default -> builder.append(cell.content).append("\n\n");
            }
        }
        try {
            javafx.stage.FileChooser chooser = new javafx.stage.FileChooser();
            chooser.setTitle("Экспорт notebook");
            chooser.setInitialFileName("math-notebook.md");
            chooser.getExtensionFilters().add(
                    new javafx.stage.FileChooser.ExtensionFilter("Markdown", "*.md"));
            java.io.File file = chooser.showSaveDialog(cellsBox.getScene().getWindow());
            if (file == null) {
                return;
            }
            java.nio.file.Files.writeString(file.toPath(), builder.toString(),
                    java.nio.charset.StandardCharsets.UTF_8);
            status.setText("Notebook экспортирован: " + file.getAbsolutePath());
        } catch (Exception e) {
            status.setText("Ошибка экспорта: " + e.getMessage());
        }
    }

    private void exportText() {
        StringBuilder builder = new StringBuilder();
        for (Cell cell : cells) {
            if (cell.type.equals("text")) {
                builder.append(cell.content).append("\n\n");
            } else {
                builder.append("> ").append(cell.content).append("\n= ")
                        .append(cell.result).append("\n\n");
            }
        }
        javafx.scene.input.ClipboardContent content = new javafx.scene.input.ClipboardContent();
        content.putString(builder.toString());
        javafx.scene.input.Clipboard.getSystemClipboard().setContent(content);
        status.setText("Текст notebook скопирован в буфер обмена");
    }

    public static final class Cell {
        public String type;
        public String content;
        public String result;

        public Cell() {
        }

        public Cell(String type, String content, String result) {
            this.type = type;
            this.content = content;
            this.result = result;
        }
    }
}
