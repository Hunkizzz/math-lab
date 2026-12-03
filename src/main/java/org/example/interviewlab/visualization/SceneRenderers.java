package org.example.interviewlab.visualization;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import org.example.interviewlab.ui.CodeView;

import java.util.*;

/**
 * Renders each {@link Scene} variant with a layout that fits the data structure.
 *
 * <p>All rendering is static: it draws one immutable snapshot. Playback and navigation live in
 * {@link org.example.interviewlab.stepengine}; the renderer never mutates algorithm state.</p>
 */
public final class SceneRenderers {

    private static final double CELL_H = 40;
    private static final double GAP = 6;

    private SceneRenderers() {
    }

    public static Node render(Scene scene) {
        return switch (scene) {
            case Scene.Array s -> array(s);
            case Scene.ListNodes s -> list(s);
            case Scene.StackQueue s -> stackQueue(s);
            case Scene.HashTable s -> hashTable(s);
            case Scene.Tree s -> tree(s);
            case Scene.Graph s -> graph(s);
            case Scene.Matrix s -> matrix(s);
            case Scene.Heap s -> heap(s);
            case Scene.Bars s -> bars(s);
            case Scene.Timeline s -> timeline(s);
            case Scene.Table s -> table(s);
            case Scene.CodeText s -> code(s);
            case Scene.Text s -> text(s);
            case Scene.Composite s -> composite(s);
        };
    }

    private static Node frame(Region content, String caption) {
        VBox box = new VBox(6);
        box.setFillWidth(true);
        box.setAlignment(Pos.TOP_LEFT);
        if (content != null) {
            box.getChildren().add(content);
        }
        if (caption != null && !caption.isBlank()) {
            Label label = new Label(caption);
            label.getStyleClass().add("viz-caption");
            label.setWrapText(true);
            box.getChildren().add(label);
        }
        return box;
    }

    private static Label valueLabel(String text, double x, double y, double w, double h, String... styles) {
        Label label = new Label(text);
        label.getStyleClass().addAll(styles);
        label.setAlignment(Pos.CENTER);
        label.setPrefSize(w, h);
        label.setMinSize(w, h);
        label.setMaxSize(w, h);
        label.setLayoutX(x);
        label.setLayoutY(y);
        return label;
    }

    private static Rectangle cell(double x, double y, double w, double h, String... styles) {
        Rectangle rect = new Rectangle(x, y, w, h);
        rect.setArcWidth(6);
        rect.setArcHeight(6);
        rect.getStyleClass().addAll(styles);
        return rect;
    }

    private static String cellStyle(Scene.Array scene, int index) {
        if (scene.active().contains(index)) {
            return "viz-cell-active";
        }
        if (scene.secondary().contains(index)) {
            return "viz-cell-secondary";
        }
        if (scene.muted().contains(index)) {
            return "viz-cell-muted";
        }
        return "viz-cell";
    }

    private static String cellTextStyle(Scene.Array scene, int index) {
        if (scene.active().contains(index)) {
            return "viz-value-on";
        }
        if (scene.secondary().contains(index)) {
            return "viz-value-warn";
        }
        if (scene.muted().contains(index)) {
            return "viz-index";
        }
        return "viz-value";
    }

    // ------------------------------------------------------------------ array

    private static Node array(Scene.Array scene) {
        int n = scene.values().length;
        int maxLen = 1;
        for (int i = 0; i < n; i++) {
            String text = scene.texts() != null && i < scene.texts().length && scene.texts()[i] != null
                    ? scene.texts()[i] : String.valueOf(scene.values()[i]);
            maxLen = Math.max(maxLen, text.length());
        }
        double cellW = Math.max(34, Math.min(78, 18 + 8.5 * maxLen));
        double top = 36;
        double startX = 14;
        double width = Math.max(440, startX * 2 + Math.max(1, n) * (cellW + GAP));
        double height = top + CELL_H + 18 + (scene.spans().isEmpty() ? 6 : 30);

        Pane pane = new Pane();
        pane.setPrefSize(width, height);
        pane.setMinSize(width, height);

        for (Scene.Span span : scene.spans()) {
            double x = startX + span.from() * (cellW + GAP);
            double spanW = (Math.min(span.to(), n - 1) - span.from() + 1) * (cellW + GAP) - GAP;
            String style = switch (span.style()) {
                case SECONDARY -> "viz-cell-secondary";
                case MUTED -> "viz-cell-muted";
                case SUCCESS -> "viz-cell-done";
                default -> "viz-cell-active";
            };
            Rectangle bar = new Rectangle(x, top + CELL_H + 20, spanW, 18);
            bar.setArcWidth(9);
            bar.setArcHeight(9);
            bar.getStyleClass().add(style);
            bar.setOpacity(0.28);
            pane.getChildren().add(bar);
            if (span.label() != null && !span.label().isBlank()) {
                Label label = valueLabel(span.label(), x, top + CELL_H + 20, spanW, 18, "viz-label");
                pane.getChildren().add(label);
            }
        }

        for (int i = 0; i < n; i++) {
            double x = startX + i * (cellW + GAP);
            pane.getChildren().add(cell(x, top, cellW, CELL_H, cellStyle(scene, i)));
            String display = scene.texts() != null && i < scene.texts().length && scene.texts()[i] != null
                    ? scene.texts()[i] : String.valueOf(scene.values()[i]);
            pane.getChildren().add(valueLabel(display, x, top, cellW, CELL_H, cellTextStyle(scene, i)));
            pane.getChildren().add(valueLabel(String.valueOf(i), x, top + CELL_H + 1, cellW, 14, "viz-index"));
        }

        Map<Integer, Integer> slotByIndex = new HashMap<>();
        for (Scene.Pointer pointer : scene.pointers()) {
            if (pointer.index() < 0 || pointer.index() >= n) {
                continue;
            }
            int slot = slotByIndex.merge(pointer.index(), 1, Integer::sum) - 1;
            double x = startX + pointer.index() * (cellW + GAP);
            String style = switch (pointer.style()) {
                case SECONDARY -> "viz-pointer-warn";
                case MUTED -> "viz-pointer-muted";
                default -> "viz-pointer";
            };
            Label label = valueLabel(pointer.label(), x, 2 + slot * 14, cellW, 14, style);
            pane.getChildren().add(label);
            if (pointer.style() != Scene.Style.MUTED) {
                double cx = x + cellW / 2;
                Polygon arrow = new Polygon(cx - 4, top - 7, cx + 4, top - 7, cx, top - 1);
                arrow.getStyleClass().add(pointer.style() == Scene.Style.SECONDARY ? "viz-cell-secondary" : "viz-cell-active");
                pane.getChildren().add(arrow);
            }
        }
        return frame(pane, scene.caption());
    }

    // ------------------------------------------------------------------ linked list

    private static Node list(Scene.ListNodes scene) {
        double nodeW = 78;
        double nodeH = 44;
        double arrow = 34;
        double startX = 14;
        double top = 18;
        int n = scene.items().size();
        double width = Math.max(440, startX * 2 + n * (nodeW + arrow) + 60);
        double height = top + nodeH + 40;

        Pane pane = new Pane();
        pane.setPrefSize(width, height);
        pane.setMinSize(width, height);

        for (int i = 0; i < n; i++) {
            double x = startX + i * (nodeW + arrow);
            String style = scene.active().contains(i) ? "viz-cell-active"
                    : scene.visited().contains(i) ? "viz-cell-done" : "viz-cell";
            pane.getChildren().add(cell(x, top, nodeW, nodeH, style));
            Scene.Item item = scene.items().get(i);
            String textStyle = scene.active().contains(i) ? "viz-value-on" : "viz-value";
            pane.getChildren().add(valueLabel(item.label(), x, top + 4, nodeW, 18, textStyle));
            if (item.sublabel() != null && !item.sublabel().isBlank()) {
                pane.getChildren().add(valueLabel(item.sublabel(), x, top + 22, nodeW, 14,
                        scene.active().contains(i) ? "viz-value-on" : "viz-index"));
            }
            if (i < n - 1) {
                double y = top + nodeH / 2;
                Line line = new Line(x + nodeW, y, x + nodeW + arrow - 9, y);
                line.getStyleClass().add("viz-edge");
                pane.getChildren().add(line);
                Polygon head = new Polygon(
                        x + nodeW + arrow - 9, y - 4,
                        x + nodeW + arrow - 9, y + 4,
                        x + nodeW + arrow - 2, y);
                head.getStyleClass().add("viz-cell-active");
                pane.getChildren().add(head);
            }
        }
        double endX = startX + n * (nodeW + arrow);
        Label tail = new Label(scene.cycleTo() == null ? "null" : "→ узел #" + scene.cycleTo() + " (цикл)");
        tail.getStyleClass().add(scene.cycleTo() == null ? "viz-index" : "viz-pointer-warn");
        tail.setLayoutX(endX);
        tail.setLayoutY(top + nodeH / 2 - 8);
        pane.getChildren().add(tail);

        return frame(pane, scene.caption());
    }

    // ------------------------------------------------------------------ stack / queue

    private static Node stackQueue(Scene.StackQueue scene) {
        VBox root = new VBox(8);
        root.setFillWidth(false);
        HBox row = new HBox(28);
        row.setAlignment(Pos.TOP_LEFT);

        if (!scene.stack().isEmpty()) {
            VBox stack = new VBox(4);
            stack.getChildren().add(title(scene.stackTitle() + " · top сверху"));
            for (int i = 0; i < scene.stack().size(); i++) {
                boolean active = scene.stackTop() != null && scene.stackTop() == i;
                String text = scene.stack().get(i);
                Label box = valueLabel(text, 0, 0, 150, 28,
                        active ? "viz-cell-active" : "viz-cell", active ? "viz-value-on" : "viz-value");
                box.getStyleClass().remove("viz-cell-active");
                StackPane wrapper = new StackPane();
                Rectangle rect = new Rectangle(150, 28);
                rect.setArcWidth(6);
                rect.setArcHeight(6);
                rect.getStyleClass().add(active ? "viz-cell-active" : "viz-cell");
                Label label = new Label(text);
                label.getStyleClass().add(active ? "viz-value-on" : "viz-value");
                wrapper.getChildren().addAll(rect, label);
                stack.getChildren().add(wrapper);
            }
            row.getChildren().add(stack);
        }

        if (!scene.queue().isEmpty()) {
            VBox queue = new VBox(4);
            queue.getChildren().add(title(scene.queueTitle() + " · front слева"));
            HBox boxes = new HBox(6);
            for (int i = 0; i < scene.queue().size(); i++) {
                boolean active = scene.queueFront() != null && scene.queueFront() == i;
                StackPane wrapper = new StackPane();
                Rectangle rect = new Rectangle(62, 28);
                rect.setArcWidth(6);
                rect.setArcHeight(6);
                rect.getStyleClass().add(active ? "viz-cell-active" : "viz-cell");
                Label label = new Label(scene.queue().get(i));
                label.getStyleClass().add(active ? "viz-value-on" : "viz-value");
                wrapper.getChildren().addAll(rect, label);
                boxes.getChildren().add(wrapper);
            }
            queue.getChildren().add(boxes);
            row.getChildren().add(queue);
        }

        if (row.getChildren().isEmpty()) {
            row.getChildren().add(new Label("(пусто)"));
        }
        root.getChildren().add(row);
        if (scene.caption() != null && !scene.caption().isBlank()) {
            Label caption = new Label(scene.caption());
            caption.getStyleClass().add("viz-caption");
            caption.setWrapText(true);
            root.getChildren().add(caption);
        }
        return root;
    }

    private static Label title(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("viz-box-title");
        return label;
    }

    // ------------------------------------------------------------------ hash table

    private static Node hashTable(Scene.HashTable scene) {
        double rowH = 30;
        double entryW = 74;
        double entryGap = 26;
        double width = 660;
        double height = 34 + Math.max(1, scene.buckets().size()) * rowH + 12;

        Pane pane = new Pane();
        pane.setPrefSize(width, height);
        pane.setMinSize(width, height);

        if (scene.hashNote() != null && !scene.hashNote().isBlank()) {
            Label note = new Label(scene.hashNote());
            note.getStyleClass().add("viz-note");
            note.setLayoutX(10);
            note.setLayoutY(2);
            pane.getChildren().add(note);
        }
        Label load = new Label(String.format("load factor: %.2f   size: %d", scene.loadFactor(), scene.size()));
        load.getStyleClass().add("viz-index");
        load.setLayoutX(width - 220);
        load.setLayoutY(4);
        pane.getChildren().add(load);

        for (Scene.Bucket bucket : scene.buckets()) {
            double y = 28 + bucket.index() * rowH;
            boolean active = scene.activeBuckets().contains(bucket.index());
            if (active) {
                Rectangle bg = new Rectangle(0, y - 2, width - 4, rowH - 2);
                bg.setArcWidth(6);
                bg.setArcHeight(6);
                bg.getStyleClass().add("viz-cell-active");
                bg.setOpacity(0.14);
                pane.getChildren().add(bg);
            }
            Label index = valueLabel("[" + bucket.index() + "]", 4, y + 2, 42, 22, "viz-index");
            index.setAlignment(Pos.CENTER_RIGHT);
            pane.getChildren().add(index);

            double x = 56;
            for (int e = 0; e < bucket.entries().size(); e++) {
                Scene.Entry entry = bucket.entries().get(e);
                Rectangle rect = cell(x, y + 1, entryW, 22, entry.active() ? "viz-cell-active" : "viz-cell");
                pane.getChildren().add(rect);
                Label text = valueLabel(entry.key() + "=" + entry.value(), x, y + 1, entryW, 22,
                        entry.active() ? "viz-value-on" : "viz-value");
                pane.getChildren().add(text);
                x += entryW;
                if (e < bucket.entries().size() - 1) {
                    Line line = new Line(x + 3, y + 12, x + entryGap - 6, y + 12);
                    line.getStyleClass().add("viz-edge");
                    pane.getChildren().add(line);
                    x += entryGap;
                }
            }
        }
        return frame(pane, scene.caption());
    }

    // ------------------------------------------------------------------ tree

    private static void place(Scene.Node node, int depth, int[] counter, List<TreePos> out) {
        if (node == null) {
            return;
        }
        place(node.left(), depth + 1, counter, out);
        out.add(new TreePos(node, counter[0]++, depth));
        place(node.right(), depth + 1, counter, out);
    }

    private static Node tree(Scene.Tree scene) {
        List<TreePos> positions = new ArrayList<>();
        place(scene.root(), 0, new int[]{0}, positions);
        double stepX = 58;
        double radius = 19;
        double top = 26;
        double stepY = 66;
        int maxDepth = 0;
        for (TreePos pos : positions) {
            maxDepth = Math.max(maxDepth, pos.depth());
        }
        double width = Math.max(460, 40 + Math.max(1, positions.size()) * stepX);
        double height = top + maxDepth * stepY + 54 + scene.annotations().size() * 16;

        Pane pane = new Pane();
        pane.setPrefSize(width, height);
        pane.setMinSize(width, height);

        Map<Scene.Node, double[]> coords = new IdentityHashMap<>();
        for (TreePos pos : positions) {
            coords.put(pos.node(), new double[]{40 + pos.ordinal() * stepX, top + pos.depth() * stepY});
        }
        for (TreePos pos : positions) {
            double[] from = coords.get(pos.node());
            for (Scene.Node child : new Scene.Node[]{pos.node().left(), pos.node().right()}) {
                if (child != null) {
                    double[] to = coords.get(child);
                    Line line = new Line(from[0], from[1] + radius, to[0], to[1] - radius);
                    line.getStyleClass().add("viz-edge");
                    pane.getChildren().add(line);
                }
            }
        }
        for (TreePos pos : positions) {
            double[] at = coords.get(pos.node());
            String id = pos.node().id();
            boolean active = scene.active().contains(id);
            boolean visited = scene.visited().contains(id);
            Circle circle = new Circle(at[0], at[1], radius);
            circle.getStyleClass().add(active ? "viz-node-active" : visited ? "viz-node-visited" : "viz-node");
            pane.getChildren().add(circle);
            Label label = valueLabel(pos.node().label(), at[0] - radius, at[1] - 9, radius * 2, 18,
                    active ? "viz-value-on" : "viz-value");
            pane.getChildren().add(label);
        }
        double y = height - 18 - scene.annotations().size() * 16;
        for (String annotation : scene.annotations()) {
            Label note = new Label(annotation);
            note.getStyleClass().add("viz-note");
            note.setLayoutX(14);
            note.setLayoutY(y);
            pane.getChildren().add(note);
            y += 16;
        }
        return frame(pane, scene.caption());
    }

    private static Node graph(Scene.Graph scene) {
        double width = 620;
        double height = 360;
        double pad = 46;
        double radius = 22;
        Pane pane = new Pane();
        pane.setPrefSize(width, height);
        pane.setMinSize(width, height);

        Map<String, double[]> positions = new HashMap<>();
        for (Scene.Vertex vertex : scene.vertices()) {
            positions.put(vertex.id(), new double[]{
                    pad + vertex.x() * (width - pad * 2),
                    pad + vertex.y() * (height - pad * 2)});
        }
        for (Scene.Edge edge : scene.edges()) {
            double[] from = positions.get(edge.from());
            double[] to = positions.get(edge.to());
            if (from == null || to == null) {
                continue;
            }
            double dx = to[0] - from[0];
            double dy = to[1] - from[1];
            double length = Math.max(1, Math.hypot(dx, dy));
            double ux = dx / length;
            double uy = dy / length;
            double x1 = from[0] + ux * radius;
            double y1 = from[1] + uy * radius;
            double x2 = to[0] - ux * radius;
            double y2 = to[1] - uy * radius;
            Line line = new Line(x1, y1, x2, y2);
            line.getStyleClass().add(edge.active() ? "viz-edge-active" : "viz-edge");
            pane.getChildren().add(line);
            if (edge.directed()) {
                Polygon head = new Polygon(
                        x2, y2,
                        x2 - ux * 10 - uy * 5, y2 - uy * 10 + ux * 5,
                        x2 - ux * 10 + uy * 5, y2 - uy * 10 - ux * 5);
                head.getStyleClass().add(edge.active() ? "viz-cell-active" : "viz-edge");
                pane.getChildren().add(head);
            }
            if (edge.label() != null && !edge.label().isBlank()) {
                Label label = new Label(edge.label());
                label.getStyleClass().add("viz-index");
                label.setLayoutX((x1 + x2) / 2 - 10);
                label.setLayoutY((y1 + y2) / 2 - 16);
                pane.getChildren().add(label);
            }
        }
        for (Scene.Vertex vertex : scene.vertices()) {
            double[] at = positions.get(vertex.id());
            boolean active = scene.active().contains(vertex.id());
            boolean visited = scene.visited().contains(vertex.id());
            Circle circle = new Circle(at[0], at[1], radius);
            circle.getStyleClass().add(active ? "viz-node-active" : visited ? "viz-node-visited" : "viz-node");
            pane.getChildren().add(circle);
            pane.getChildren().add(valueLabel(vertex.label(), at[0] - radius, at[1] - 9, radius * 2, 18,
                    active ? "viz-value-on" : "viz-value"));
            if (vertex.sublabel() != null && !vertex.sublabel().isBlank()) {
                pane.getChildren().add(valueLabel(vertex.sublabel(), at[0] - 40, at[1] + 22, 80, 14, "viz-index"));
            }
        }
        return frame(pane, scene.caption());
    }

    // ------------------------------------------------------------------ graph

    private static Node matrix(Scene.Matrix scene) {
        int rows = scene.values().length;
        int cols = rows == 0 ? 0 : scene.values()[0].length;
        double cellW = 38;
        double cellH = 28;
        double left = 52;
        double top = 26;
        double width = Math.max(420, left + Math.max(1, cols) * cellW + 20);
        double height = top + Math.max(1, rows) * cellH + 20;

        Pane pane = new Pane();
        pane.setPrefSize(width, height);
        pane.setMinSize(width, height);

        for (int c = 0; c < cols; c++) {
            String label = scene.colLabels() != null && c < scene.colLabels().length ? scene.colLabels()[c] : String.valueOf(c);
            pane.getChildren().add(valueLabel(label, left + c * cellW, 4, cellW, 18, "viz-index"));
        }
        for (int r = 0; r < rows; r++) {
            String label = scene.rowLabels() != null && r < scene.rowLabels().length ? scene.rowLabels()[r] : String.valueOf(r);
            Label rowLabel = valueLabel(label, 2, top + r * cellH, 44, cellH, "viz-index");
            rowLabel.setAlignment(Pos.CENTER_RIGHT);
            pane.getChildren().add(rowLabel);
            for (int c = 0; c < cols; c++) {
                double x = left + c * cellW;
                double y = top + r * cellH;
                Scene.Cell cellKey = new Scene.Cell(r, c);
                String style = scene.active().contains(cellKey) ? "viz-cell-active"
                        : scene.secondary().contains(cellKey) ? "viz-cell-secondary" : "viz-cell";
                pane.getChildren().add(cell(x + 1, y + 1, cellW - 2, cellH - 2, style));
                String text = scene.labels().getOrDefault(cellKey, String.valueOf(scene.values()[r][c]));
                pane.getChildren().add(valueLabel(text, x, y + 1, cellW, cellH - 2,
                        scene.active().contains(cellKey) ? "viz-value-on" : "viz-value"));
            }
        }
        return frame(pane, scene.caption());
    }

    // ------------------------------------------------------------------ matrix

    private static Node heap(Scene.Heap scene) {
        int n = scene.values().length;
        double width = Math.max(460, 80 + n * 42);
        int levels = n == 0 ? 1 : (int) (Math.log(n) / Math.log(2)) + 1;
        double height = 40 + levels * 64;
        Pane pane = new Pane();
        pane.setPrefSize(width, height);
        pane.setMinSize(width, height);

        double[] xs = new double[n];
        double[] ys = new double[n];
        for (int i = 0; i < n; i++) {
            int depth = (int) (Math.log(i + 1) / Math.log(2));
            int levelStart = (1 << depth) - 1;
            int inLevel = i - levelStart;
            int levelCount = 1 << depth;
            xs[i] = 30 + (inLevel + 0.5) * (width - 60) / levelCount;
            ys[i] = 30 + depth * 64;
        }
        for (int i = 0; i < n; i++) {
            int left = 2 * i + 1;
            int right = 2 * i + 2;
            for (int child : new int[]{left, right}) {
                if (child < n) {
                    Line line = new Line(xs[i], ys[i] + 19, xs[child], ys[child] - 19);
                    line.getStyleClass().add("viz-edge");
                    pane.getChildren().add(line);
                }
            }
        }
        for (int i = 0; i < n; i++) {
            Circle circle = new Circle(xs[i], ys[i], 19);
            circle.getStyleClass().add(scene.active().contains(i) ? "viz-node-active" : "viz-node");
            pane.getChildren().add(circle);
            pane.getChildren().add(valueLabel(String.valueOf(scene.values()[i]), xs[i] - 19, ys[i] - 9, 38, 18,
                    scene.active().contains(i) ? "viz-value-on" : "viz-value"));
            pane.getChildren().add(valueLabel("#" + i, xs[i] - 22, ys[i] + 18, 44, 12, "viz-index"));
        }
        return frame(pane, scene.caption());
    }

    // ------------------------------------------------------------------ heap

    private static Node bars(Scene.Bars scene) {
        int n = scene.values().length;
        double width = Math.max(460, 40 + n * 58);
        double height = 240;
        Pane pane = new Pane();
        pane.setPrefSize(width, height);
        pane.setMinSize(width, height);

        double max = 1;
        for (double value : scene.values()) {
            max = Math.max(max, Math.abs(value));
        }
        double baseline = height - 40;
        double usable = 150;
        double slot = (width - 30) / Math.max(1, n);
        double barW = Math.min(46, slot - 12);

        Line axis = new Line(12, baseline, width - 10, baseline);
        axis.getStyleClass().add("viz-edge");
        pane.getChildren().add(axis);

        for (int i = 0; i < n; i++) {
            double value = scene.values()[i];
            double h = Math.max(2, Math.abs(value) / max * usable);
            double x = 18 + i * slot + (slot - barW) / 2;
            String style = scene.active().contains(i) ? "viz-cell-active"
                    : scene.secondary().contains(i) ? "viz-cell-secondary" : "viz-cell";
            Rectangle bar = cell(x, baseline - h, barW, h, style);
            pane.getChildren().add(bar);
            String display = value == Math.rint(value) ? String.valueOf((long) value) : String.format("%.1f", value);
            pane.getChildren().add(valueLabel(display, x - 8, baseline - h - 16, barW + 16, 14, "viz-index"));
            String label = scene.labels() != null && i < scene.labels().length ? scene.labels()[i] : String.valueOf(i);
            pane.getChildren().add(valueLabel(label, x - 8, baseline + 4, barW + 16, 14, "viz-index"));
        }
        if (scene.unit() != null && !scene.unit().isBlank()) {
            Label unit = new Label(scene.unit());
            unit.getStyleClass().add("viz-index");
            unit.setLayoutX(14);
            unit.setLayoutY(10);
            pane.getChildren().add(unit);
        }
        return frame(pane, scene.caption());
    }

    // ------------------------------------------------------------------ bars

    private static Node timeline(Scene.Timeline scene) {
        double width = 660;
        double left = 56;
        double top = 26;
        double rowHeight = 30;
        double height = top + Math.max(1, scene.bars().size()) * rowHeight + 30;
        Pane pane = new Pane();
        pane.setPrefSize(width, height);
        pane.setMinSize(width, height);

        long from = scene.axisStart();
        long to = Math.max(scene.axisEnd(), from + 1);
        for (Scene.Bar bar : scene.bars()) {
            if (bar.start() < from) {
                from = bar.start();
            }
            if (bar.end() > to) {
                to = bar.end();
            }
        }
        long span = Math.max(1, to - from);
        double plotWidth = width - left - 28;

        Line axis = new Line(left, height - 22, width - 20, height - 22);
        axis.getStyleClass().add("viz-edge");
        pane.getChildren().add(axis);
        for (int tick = 0; tick <= 4; tick++) {
            long value = from + span * tick / 4;
            Label label = new Label(String.valueOf(value));
            label.getStyleClass().add("viz-index");
            label.setLayoutX(left + plotWidth * tick / 4 - 10);
            label.setLayoutY(height - 20);
            pane.getChildren().add(label);
        }

        for (int i = 0; i < scene.bars().size(); i++) {
            Scene.Bar bar = scene.bars().get(i);
            double y = top + i * rowHeight;
            double x = left + plotWidth * (bar.start() - from) / (double) span;
            double w = Math.max(3, plotWidth * (bar.end() - bar.start()) / (double) span);
            boolean active = scene.active().contains(bar.label());
            Rectangle rect = cell(x, y, w, 20, active ? "viz-cell-active" : bar.merged() ? "viz-cell-done" : "viz-cell");
            pane.getChildren().add(rect);
            Label label = new Label(bar.label());
            label.getStyleClass().add(active || bar.merged() ? "viz-value-on" : "viz-value");
            label.setLayoutX(x + 5);
            label.setLayoutY(y + 2);
            pane.getChildren().add(label);
        }
        return frame(pane, scene.caption());
    }

    // ------------------------------------------------------------------ timeline

    private static Node table(Scene.Table scene) {
        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(5);
        grid.setPadding(new javafx.geometry.Insets(4, 8, 6, 4));
        for (int c = 0; c < scene.headers().size(); c++) {
            Label header = new Label(scene.headers().get(c));
            header.getStyleClass().add("viz-box-title");
            grid.add(header, c, 0);
        }
        for (int r = 0; r < scene.rows().size(); r++) {
            List<String> row = scene.rows().get(r);
            boolean active = scene.activeRows().contains(r);
            for (int c = 0; c < row.size(); c++) {
                Label cell = new Label(row.get(c));
                cell.getStyleClass().addAll("viz-value");
                if (active) {
                    cell.setStyle("-fx-text-fill: -c-accent; -fx-font-weight: bold;");
                }
                grid.add(cell, c, r + 1);
            }
        }
        VBox box = new VBox(4, grid);
        if (scene.caption() != null && !scene.caption().isBlank()) {
            Label caption = new Label(scene.caption());
            caption.getStyleClass().add("viz-caption");
            caption.setWrapText(true);
            box.getChildren().add(caption);
        }
        return box;
    }

    // ------------------------------------------------------------------ table

    private static Node code(Scene.CodeText scene) {
        VBox box = new VBox(4);
        CodeView view = new CodeView(scene.code());
        view.highlight(scene.activeLine());
        box.getChildren().add(view);
        if (scene.caption() != null && !scene.caption().isBlank()) {
            Label caption = new Label(scene.caption());
            caption.getStyleClass().add("viz-caption");
            caption.setWrapText(true);
            box.getChildren().add(caption);
        }
        return box;
    }

    // ------------------------------------------------------------------ code / text / composite

    private static Node text(Scene.Text scene) {
        Label label = new Label(scene.text());
        label.setWrapText(true);
        label.getStyleClass().add("viz-note");
        return frame(new VBox(label), scene.caption());
    }

    private static Node composite(Scene.Composite scene) {
        VBox box = new VBox(12);
        box.setFillWidth(true);
        for (Scene part : scene.parts()) {
            box.getChildren().add(render(part));
        }
        if (scene.caption() != null && !scene.caption().isBlank()) {
            Label caption = new Label(scene.caption());
            caption.getStyleClass().add("viz-caption");
            caption.setWrapText(true);
            box.getChildren().add(caption);
        }
        return box;
    }

    private record TreePos(Scene.Node node, int ordinal, int depth) {
    }
}
