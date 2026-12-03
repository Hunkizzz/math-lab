package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Inputs;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Segment tree for range sums: recursive build and one range query.
 */
public final class SegmentTreeVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            int build(int[] a, int node, int left, int right) {
                if (left == right) return tree[node] = a[left];
                int mid = (left + right) / 2;
                tree[node] = build(a, 2 * node, left, mid)
                           + build(a, 2 * node + 1, mid + 1, right);
                return tree[node];
            }
            
            int query(int node, int left, int right, int ql, int qr) {
                if (qr < left || right < ql) return 0;
                if (ql <= left && right <= qr) return tree[node];
                int mid = (left + right) / 2;
                return query(2 * node, left, mid, ql, qr)
                     + query(2 * node + 1, mid + 1, right, ql, qr);
            }""";

    @Override
    public String id() {
        return "segment-tree";
    }

    @Override
    public String title() {
        return "Segment Tree: range sum";
    }

    @Override
    public String category() {
        return "Advanced Structures";
    }

    @Override
    public int level() {
        return 3;
    }

    @Override
    public String summary() {
        return "Дерево отрезков: каждый узел — сумма своего диапазона. Запрос либо берёт узел целиком, "
                + "либо спускается к детям; видно, какие узлы покрывают диапазон.";
    }

    @Override
    public String inputHint() {
        return "значения; left; right — например: 1,3,5,7,9,11; 1; 4";
    }

    @Override
    public String defaultInput() {
        return "1,3,5,7,9,11; 1; 4";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "Построение O(n), запрос O(log n), память O(4n).";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        String[] parts = Inputs.parts(input, 3);
        int[] values = Inputs.ints(parts[0]);
        int ql = Inputs.integer(parts[1]);
        int qr = Inputs.integer(parts[2]);
        if (values.length == 0) {
            throw new VisualizerInputException("Нужен непустой массив");
        }
        if (ql < 0 || qr >= values.length || ql > qr) {
            throw new VisualizerInputException("Диапазон должен быть внутри массива и left ≤ right");
        }
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        List<String> active = new ArrayList<>();
        trace.line(1).var("n", values.length).var("запрос", "[" + ql + ".." + qr + "]")
                .add(render(null, values, Set.of(), "строим дерево"), "Инициализация",
                        "Листья — элементы массива, внутренние узлы — суммы диапазонов.");
        Node root = build(values, 1, 0, values.length - 1, trace, active);
        trace.line(5).add(render(root, values, Set.of(), "дерево построено"),
                "Построение завершено", "Корень — сумма всего массива: " + root.sum + ".");
        Set<String> visited = new LinkedHashSet<>();
        int sum = query(root, ql, qr, visited, trace, values);
        trace.line(12).var("результат", sum)
                .add(render(root, values, visited, "sum[" + ql + ".." + qr + "] = " + sum),
                        "Ответ", "Сумма диапазона [" + ql + ".." + qr + "] = " + sum + ".");
        return trace.build();
    }

    private Node build(int[] values, int node, int left, int right,
                       TraceBuilder<Scene> trace, List<String> active) {
        if (left == right) {
            Node leaf = new Node(String.valueOf(node), left, right, values[left]);
            active.add(leaf.id);
            trace.line(2).vars(java.util.Map.of("лист", "[" + left + "]", "значение", values[left]))
                    .add(render(leaf, values, Set.copyOf(new LinkedHashSet<>(active)),
                                    "лист [" + left + "] = " + values[left]),
                            "Лист", "Диапазон из одного элемента: " + values[left] + ".");
            return leaf;
        }
        int mid = (left + right) / 2;
        Node leftNode = build(values, 2 * node, left, mid, trace, active);
        Node rightNode = build(values, 2 * node + 1, mid + 1, right, trace, active);
        Node parent = new Node(String.valueOf(node), left, right, leftNode.sum + rightNode.sum);
        parent.leftNode = leftNode;
        parent.rightNode = rightNode;
        leftNode.parent = parent;
        rightNode.parent = parent;
        trace.line(4).vars(java.util.Map.of("узел", "[" + left + ".." + right + "]",
                        "сумма", parent.sum))
                .add(render(parent, values, Set.of(parent.id), "узел [" + left + ".." + right
                                + "] = " + parent.sum),
                        "Внутренний узел", leftNode.sum + " + " + rightNode.sum + " = " + parent.sum + ".");
        return parent;
    }

    private int query(Node node, int ql, int qr, Set<String> visited,
                      TraceBuilder<Scene> trace, int[] values) {
        String range = "[" + node.left + ".." + node.right + "]";
        if (qr < node.left || node.right < ql) {
            visited.add(node.id);
            trace.line(12).var("узел", range).var("решение", "вне запроса")
                    .add(render(node, values, visited, "пропускаем " + range),
                            "Пропуск", "Узел " + range + " не пересекается с запросом.");
            return 0;
        }
        if (ql <= node.left && node.right <= qr) {
            visited.add(node.id);
            trace.line(13).var("узел", range).var("берём", node.sum)
                    .add(render(node, values, visited, "берём " + range + " целиком"),
                            "Узел целиком", "Диапазон " + range + " полностью покрыт: +" + node.sum + ".");
            return node.sum;
        }
        trace.line(15).var("узел", range)
                .add(render(node, values, visited, "частичное пересечение " + range),
                        "Спуск", "Нужно спуститься к детям узла " + range + ".");
        return query(node.leftNode, ql, qr, visited, trace, values)
                + query(node.rightNode, ql, qr, visited, trace, values);
    }

    private Scene.Node findRoot(Node node) {
        Node current = node;
        while (current.parent != null) {
            current = current.parent;
        }
        return current.toScene();
    }

    private Scene render(Node node, int[] values, Set<String> active, String note) {
        Scene.Node root = node == null ? null : findRoot(node);
        Scene.Tree tree = new Scene.Tree(root, active, active, note, List.of());
        List<List<String>> rows = new ArrayList<>();
        collectRows(root, rows);
        if (rows.isEmpty()) {
            rows.add(List.of("—", "—"));
        }
        Scene.Table table = new Scene.Table(List.of("узел", "сумма"), rows, Set.of(), note);
        return new Scene.Composite(List.of(tree, table), "");
    }

    private void collectRows(Scene.Node node, List<List<String>> rows) {
        if (node == null) {
            return;
        }
        collectRows(node.left(), rows);
        rows.add(List.of(node.label(), node.id()));
        collectRows(node.right(), rows);
    }

    private static final class Node {
        private final String id;
        private final int left;
        private final int right;
        private final int sum;
        private Node leftNode;
        private Node rightNode;
        private Node parent;

        private Node(String id, int left, int right, int sum) {
            this.id = id;
            this.left = left;
            this.right = right;
            this.sum = sum;
        }

        private Scene.Node toScene() {
            Scene.Node leftScene = leftNode == null ? null : leftNode.toScene();
            Scene.Node rightScene = rightNode == null ? null : rightNode.toScene();
            return new Scene.Node(id, String.valueOf(sum), leftScene, rightScene);
        }
    }
}
