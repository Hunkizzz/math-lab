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
 * B-tree of order 4 (2-3-4 tree): insertion into a leaf and node splits.
 * Nodes are drawn as a graph with all keys of a node in one vertex.
 */
public final class BTreeVisualizer extends AbstractVisualizer {

    private static final int MAX_KEYS = 3;

    private static final String CODE = """
            void insert(int key) {
                if (root == null) root = new Node();
                if (root.keys.size() == MAX_KEYS) {
                    Node newRoot = new Node();
                    newRoot.children.add(root);
                    splitChild(newRoot, 0);
                    root = newRoot;
                }
                insertNonFull(root, key);
            }
            
            void insertNonFull(Node node, int key) {
                int i = upperBound(node.keys, key);
                if (node.leaf) {
                    node.keys.add(i, key);
                    return;
                }
                if (node.children.get(i).keys.size() == MAX_KEYS) {
                    splitChild(node, i);
                    if (key > node.keys.get(i)) i++;
                }
                insertNonFull(node.children.get(i), key);
            }
            
            void splitChild(Node parent, int index) {
                Node child = parent.children.get(index);
                Node right = new Node();
                int median = child.keys.get(1);
                right.keys.addAll(child.keys.subList(2, 4));
                child.keys.subList(1, 4).clear();
                if (!child.leaf) {
                    right.children.addAll(child.children.subList(2, 4));
                    child.children.subList(2, 4).clear();
                }
                parent.keys.add(index, median);
                parent.children.add(index + 1, right);
            }""";

    private static Scene render(Node root, Set<String> active, Set<String> visited, String caption) {
        List<Scene.Vertex> vertices = new ArrayList<>();
        List<Scene.Edge> edges = new ArrayList<>();
        if (root != null) {
            Layout layout = new Layout();
            layout.walk(root, "n", 0);
            double maxX = layout.vertices.stream().mapToDouble(Scene.Vertex::x).max().orElse(1);
            double minX = layout.vertices.stream().mapToDouble(Scene.Vertex::x).min().orElse(0);
            double maxY = layout.vertices.stream().mapToDouble(Scene.Vertex::y).max().orElse(1);
            double minY = layout.vertices.stream().mapToDouble(Scene.Vertex::y).min().orElse(0);
            for (Scene.Vertex vertex : layout.vertices) {
                double x = maxX - minX < 0.001 ? 0.5 : 0.06 + 0.88 * ((vertex.x() - minX) / (maxX - minX));
                double y = maxY - minY < 0.001 ? 0.1 : 0.08 + 0.84 * ((vertex.y() - minY) / (maxY - minY));
                vertices.add(new Scene.Vertex(vertex.id(), vertex.label(), x, y, vertex.sublabel()));
            }
            edges.addAll(layout.edges);
        }
        return new Scene.Graph(vertices, edges, active, visited, caption);
    }

    @Override
    public String id() {
        return "b-tree";
    }

    @Override
    public String title() {
        return "B-дерево: вставка и расщепление";
    }

    @Override
    public String category() {
        return "Advanced Structures";
    }

    @Override
    public int level() {
        return 4;
    }

    @Override
    public String summary() {
        return "B-дерево порядка 4 хранит несколько ключей в узле. Вставка идёт в лист, а переполненный "
                + "узел расщепляется: медиана уходит в родителя. Видно каждый спуск и split.";
    }

    @Override
    public String inputHint() {
        return "уникальные числа через запятую — например: 10,20,5,6,12,30,7,17";
    }

    @Override
    public String defaultInput() {
        return "10,20,5,6,12,30,7,17";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "Поиск/вставка O(log n); split узла O(m) для порядка m. Здесь m = 4, максимум 3 ключа.";
    }

    @Override
    public String caveat() {
        return "Модель фиксированного порядка 4 (2-3-4 дерево). Реальные B-деревья имеют настраиваемый "
                + "порядок, страницы и работу с диском.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        int[] values = Inputs.ints(input);
        if (values.length == 0) {
            throw new VisualizerInputException("Нужен хотя бы один ключ");
        }
        Set<Integer> unique = new LinkedHashSet<>();
        for (int value : values) {
            if (!unique.add(value)) {
                throw new VisualizerInputException("Ключи должны быть уникальны: " + value);
            }
        }
        Tree tree = new Tree();
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        trace.line(1).var("порядок", 4).var("max ключей", MAX_KEYS)
                .add(render(tree.root, Set.of(), Set.of(), "старт: дерево пустое"),
                        "Инициализация",
                        "B-дерево порядка 4: в узле до 3 ключей, при переполнении — split.");
        for (int value : values) {
            trace.line(2).var("вставляем", value)
                    .add(render(tree.root, Set.of(), Set.of(), "вставка " + value),
                            "Новая вставка", "Спускаемся к листу, разбивая полные узлы по пути.");
            tree.insert(value, trace);
            trace.line(14).var("готово", value)
                    .add(render(tree.root, Set.of(), Set.of(), "дерево после " + value),
                            "Вставка завершена", "Все узлы содержат не более " + MAX_KEYS + " ключей.");
        }
        trace.line(20).var("итог", values.length)
                .add(render(tree.root, Set.of(), Set.of(), "итоговое B-дерево"),
                        "Ответ", "Дерево сбалансировано: все листья на одной глубине.");
        return trace.build();
    }

    private static final class Node {
        private final List<Integer> keys = new ArrayList<>();
        private final List<Node> children = new ArrayList<>();
        private boolean leaf = true;
    }

    private static final class Layout {
        private final List<Scene.Vertex> vertices = new ArrayList<>();
        private final List<Scene.Edge> edges = new ArrayList<>();
        private int nextLeafX = 40;
        private double lastX;

        private void walk(Node node, String id, int depth) {
            List<String> childIds = new ArrayList<>();
            if (!node.leaf) {
                for (int i = 0; i < node.children.size(); i++) {
                    String childId = id + "." + i;
                    walk(node.children.get(i), childId, depth + 1);
                    childIds.add(childId);
                    edges.add(new Scene.Edge(id, childId, "", true, false));
                }
                lastX = (vertexX(childIds.get(0)) + vertexX(childIds.get(childIds.size() - 1))) / 2;
            } else {
                lastX = nextLeafX;
                nextLeafX += 130;
            }
            String label = node.keys.stream().map(String::valueOf)
                    .reduce((left, right) -> left + " | " + right).orElse("∅");
            vertices.add(new Scene.Vertex(id, label, lastX, 40 + depth * 100.0,
                    node.keys.size() + " ключ(а)"));
        }

        private double vertexX(String id) {
            for (Scene.Vertex vertex : vertices) {
                if (vertex.id().equals(id)) {
                    return vertex.x();
                }
            }
            return 0;
        }
    }

    private static final class Tree {
        private Node root;

        private void insert(int key, TraceBuilder<Scene> trace) {
            if (root == null) {
                root = new Node();
                root.keys.add(key);
                trace.line(2).var("корень", key)
                        .add(render(root, Set.of("n"), Set.of("n"), "первый ключ " + key),
                                "Корень", "Создаём корень с ключом " + key + ".");
                return;
            }
            if (root.keys.size() == MAX_KEYS) {
                Node oldRoot = root;
                Node newRoot = new Node();
                newRoot.leaf = false;
                newRoot.children.add(oldRoot);
                root = newRoot;
                trace.line(5).var("корень", "переполнен")
                        .add(render(root, Set.of("n"), Set.of(), "корень переполнен — создаём новый"),
                                "Рост дерева", "Корень был полон; создаём новый корень и расщепляем старый.");
                splitChild(newRoot, 0, trace);
            }
            insertNonFull(root, key, trace, new LinkedHashSet<>());
        }

        private void insertNonFull(Node node, int key, TraceBuilder<Scene> trace, Set<String> path) {
            String id = idOf(node);
            if (id != null) {
                path.add(id);
            }
            int index = 0;
            while (index < node.keys.size() && key > node.keys.get(index)) {
                index++;
            }
            trace.line(12).var("узел", node.keys.toString()).var("позиция", index)
                    .add(render(root, Set.of(id), Set.copyOf(path), "спуск: " + node.keys),
                            "Спуск",
                            node.leaf ? "Лист: вставляем " + key + " в позицию " + index + "."
                                    : "Идём в ребёнка " + index + ".");
            if (node.leaf) {
                node.keys.add(index, key);
                trace.line(14).var("вставлен", key)
                        .add(render(root, Set.of(id), Set.copyOf(path), "вставлен " + key),
                                "Вставка в лист", "Ключ " + key + " добавлен в лист.");
                if (node.keys.size() > MAX_KEYS) {
                    trace.line(20).var("переполнение", node.keys)
                            .add(render(root, Set.of(id), Set.copyOf(path), "узел переполнен: " + node.keys),
                                    "Переполнение", "В узле " + node.keys.size()
                                            + " ключей — нужен split (медиана уйдёт в родителя).");
                }
                return;
            }
            if (node.children.get(index).keys.size() == MAX_KEYS) {
                trace.line(17).var("ребёнок", node.children.get(index).keys.toString())
                        .add(render(root, Set.of(id), Set.copyOf(path), "ребёнок полон — split"),
                                "Split ребёнка",
                                "У ребёнка уже " + MAX_KEYS + " ключа; расщепляем до спуска.");
                splitChild(node, index, trace);
                if (key > node.keys.get(index)) {
                    index++;
                }
            }
            insertNonFull(node.children.get(index), key, trace, path);
        }

        private void splitChild(Node parent, int index, TraceBuilder<Scene> trace) {
            Node child = parent.children.get(index);
            Node right = new Node();
            right.leaf = child.leaf;
            int median = child.keys.get(1);
            right.keys.addAll(child.keys.subList(2, child.keys.size()));
            child.keys.subList(1, child.keys.size()).clear();
            if (!child.leaf) {
                right.children.addAll(child.children.subList(2, child.children.size()));
                child.children.subList(2, child.children.size()).clear();
            }
            parent.keys.add(index, median);
            parent.children.add(index + 1, right);
            trace.line(20).var("медиана", median).var("родитель", parent.keys.toString())
                    .add(render(root, Set.of(idOf(parent)), Set.of(), "split: медиана " + median
                                    + " → родитель"),
                            "Split",
                            "Медиана " + median + " поднята в родителя; узел разделён на два.");
        }

        private String idOf(Node target) {
            return find(root, target, "n");
        }

        private String find(Node node, Node target, String id) {
            if (node == null) {
                return null;
            }
            if (node == target) {
                return id;
            }
            for (int i = 0; i < node.children.size(); i++) {
                String found = find(node.children.get(i), target, id + "." + i);
                if (found != null) {
                    return found;
                }
            }
            return null;
        }
    }
}
