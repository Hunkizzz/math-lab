package org.example.interviewlab.math.ui;

import javafx.geometry.Point2D;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;

import java.util.ArrayList;
import java.util.List;

/**
 * Click-driven graph editor: add vertices, connect them with weights, delete vertices.
 */
public final class GraphEditor extends Pane {

    private final Canvas canvas = new Canvas();
    private final double baseWidth;
    private final double baseHeight;
    private final List<Point2D> nodes = new ArrayList<>();
    private final List<List<Double>> weights = new ArrayList<>();
    private final List<Integer> selected = new ArrayList<>();
    private final TextField weightField;
    private double zoom = 1.0;
    private Mode mode = Mode.ADD;
    private int dragIndex = -1;
    private boolean dragMoved;
    private Runnable onChange = () -> {
    };
    public GraphEditor(TextField weightField) {
        this(weightField, 640, 300);
    }

    public GraphEditor(TextField weightField, double width, double height) {
        this.weightField = weightField;
        this.baseWidth = width;
        this.baseHeight = height;
        canvas.setWidth(width);
        canvas.setHeight(height);
        getChildren().add(canvas);
        setPrefSize(width, height);
        setMinSize(0, 0);
        // A small default graph so the algorithms can be tried immediately.
        addNode(70, 60);
        addNode(260, 50);
        addNode(450, 90);
        addNode(260, 220);
        connect(0, 1, 1);
        connect(1, 2, 2);
        connect(1, 3, 4);
        connect(2, 3, 1);
        canvas.setOnMousePressed(event -> {
            if (event.getButton() != MouseButton.PRIMARY) {
                return;
            }
            dragIndex = nearest(toBaseX(event.getX()), toBaseY(event.getY()));
            dragMoved = false;
        });
        canvas.setOnMouseDragged(event -> {
            if (dragIndex >= 0) {
                double x = toBaseX(event.getX());
                double y = toBaseY(event.getY());
                nodes.set(dragIndex, new Point2D(
                        Math.max(24, Math.min(baseWidth - 24, x)),
                        Math.max(24, Math.min(baseHeight - 24, y))));
                dragMoved = true;
                draw();
            }
        });
        canvas.setOnMouseReleased(event -> {
            if (event.getButton() != MouseButton.PRIMARY) {
                return;
            }
            int index = dragIndex;
            boolean moved = dragMoved;
            dragIndex = -1;
            dragMoved = false;
            if (!moved) {
                handleClick(toBaseX(event.getX()), toBaseY(event.getY()));
            }
        });
        draw();
    }

    private static String trim(double value) {
        return Math.abs(value - Math.rint(value)) < 1e-9
                ? Long.toString(Math.round(value))
                : String.format(java.util.Locale.ROOT, "%.2f", value);
    }

    private double toBaseX(double canvasX) {
        return canvasX / zoom;
    }

    private double toBaseY(double canvasY) {
        return canvasY / zoom;
    }

    public void zoomIn() {
        setZoom(zoom * 1.25);
    }

    public void zoomOut() {
        setZoom(zoom / 1.25);
    }

    public void resetZoom() {
        setZoom(1.0);
    }

    public double zoom() {
        return zoom;
    }

    public void setZoom(double value) {
        zoom = Math.max(0.5, Math.min(3.0, value));
        canvas.setWidth(baseWidth * zoom);
        canvas.setHeight(baseHeight * zoom);
        setPrefSize(baseWidth * zoom, baseHeight * zoom);
        draw();
    }

    public void setMode(Mode mode) {
        this.mode = mode;
        selected.clear();
        draw();
    }

    public void setOnChange(Runnable onChange) {
        this.onChange = onChange == null ? () -> {
        } : onChange;
    }

    private void changed() {
        onChange.run();
    }

    public double[][] graph() {
        int n = nodes.size();
        double[][] result = new double[n][n];
        for (int r = 0; r < n; r++) {
            for (int c = 0; c < n; c++) {
                result[r][c] = weights.get(r).get(c);
            }
        }
        return result;
    }

    public void setGraph(double[][] graph) {
        if (graph == null || graph.length == 0) {
            throw new IllegalArgumentException("Пустой граф");
        }
        for (double[] row : graph) {
            if (row.length != graph.length) {
                throw new IllegalArgumentException("Матрица смежности должна быть квадратной");
            }
        }
        nodes.clear();
        weights.clear();
        selected.clear();
        int n = graph.length;
        for (int i = 0; i < n; i++) {
            double angle = 2 * Math.PI * i / n - Math.PI / 2;
            double radius = Math.min(baseWidth, baseHeight) * 0.33;
            nodes.add(new Point2D(baseWidth / 2 + radius * Math.cos(angle),
                    baseHeight / 2 + radius * Math.sin(angle)));
        }
        for (int r = 0; r < n; r++) {
            List<Double> row = new ArrayList<>();
            for (int c = 0; c < n; c++) {
                row.add(graph[r][c]);
            }
            weights.add(row);
        }
        draw();
    }

    public int nodeCount() {
        return nodes.size();
    }

    public void clear() {
        nodes.clear();
        weights.clear();
        selected.clear();
        draw();
    }

    private void handleClick(double x, double y) {
        int hit = nearest(x, y);
        if (hit < 0) {
            if (mode == Mode.ADD) {
                addNode(x, y);
            }
            return;
        }
        if (mode == Mode.DELETE) {
            removeNode(hit);
            return;
        }
        if (mode == Mode.CONNECT) {
            if (!selected.contains(hit)) {
                selected.add(hit);
            }
            if (selected.size() == 2) {
                double weight = parseWeight();
                connect(selected.get(0), selected.get(1), weight);
                selected.clear();
            }
            draw();
        }
    }

    private void addNode(double x, double y) {
        nodes.add(new Point2D(Math.max(30, Math.min(baseWidth - 30, x)),
                Math.max(30, Math.min(baseHeight - 30, y))));
        for (List<Double> row : weights) {
            row.add(0.0);
        }
        List<Double> row = new ArrayList<>();
        for (int i = 0; i < nodes.size(); i++) {
            row.add(0.0);
        }
        weights.add(row);
        draw();
        changed();
    }

    private void connect(int a, int b, double weight) {
        if (a == b || a < 0 || b < 0 || a >= nodes.size() || b >= nodes.size()) {
            return;
        }
        weights.get(a).set(b, weight);
        weights.get(b).set(a, weight);
        draw();
        changed();
    }

    private void removeNode(int index) {
        nodes.remove(index);
        weights.remove(index);
        for (List<Double> row : weights) {
            row.remove(index);
        }
        selected.clear();
        draw();
        changed();
    }

    private double parseWeight() {
        try {
            double value = Double.parseDouble(weightField.getText().strip());
            return value > 0 ? value : 1;
        } catch (RuntimeException e) {
            return 1;
        }
    }

    private int nearest(double x, double y) {
        for (int i = 0; i < nodes.size(); i++) {
            if (nodes.get(i).distance(x, y) <= 22) {
                return i;
            }
        }
        return -1;
    }

    public void draw() {
        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.setFill(Color.web("#0f141b"));
        gc.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());
        gc.save();
        gc.scale(zoom, zoom);
        gc.setStroke(Color.web("#22303d"));
        gc.setLineWidth(1);
        for (int x = 0; x <= baseWidth; x += 40) {
            gc.strokeLine(x, 0, x, baseHeight);
        }
        for (int y = 0; y <= baseHeight; y += 40) {
            gc.strokeLine(0, y, baseWidth, y);
        }
        gc.setFont(Font.font("Cascadia Mono", 11));
        for (int a = 0; a < nodes.size(); a++) {
            for (int b = a + 1; b < nodes.size(); b++) {
                double weight = weights.get(a).get(b);
                if (weight <= 0) {
                    continue;
                }
                Point2D from = nodes.get(a);
                Point2D to = nodes.get(b);
                gc.setStroke(Color.web("#4a6b82"));
                gc.setLineWidth(2);
                gc.strokeLine(from.getX(), from.getY(), to.getX(), to.getY());
                gc.setFill(Color.web("#9fb3c8"));
                gc.fillText(trim(weight), (from.getX() + to.getX()) / 2 + 4,
                        (from.getY() + to.getY()) / 2 - 4);
            }
        }
        for (int i = 0; i < nodes.size(); i++) {
            Point2D node = nodes.get(i);
            boolean isSelected = selected.contains(i);
            gc.setFill(isSelected ? Color.web("#f0b429") : Color.web("#1f6f99"));
            gc.fillOval(node.getX() - 18, node.getY() - 18, 36, 36);
            gc.setFill(Color.WHITE);
            gc.setFont(Font.font("System", 12));
            gc.fillText(Integer.toString(i), node.getX() - 4, node.getY() + 4);
        }
        gc.setFill(Color.web("#8e9bb3"));
        gc.setFont(Font.font("System", 11));
        gc.fillText("Клик: " + mode.label() + " · выберите две вершины для ребра",
                10, baseHeight - 10);
        gc.restore();
    }

    public enum Mode {
        ADD("Вершина"), CONNECT("Ребро"), DELETE("Удалить");
        private final String label;

        Mode(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }
}
