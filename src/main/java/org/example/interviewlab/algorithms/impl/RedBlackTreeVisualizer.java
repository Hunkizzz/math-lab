package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Inputs;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Red-black tree insertion with recolouring and rotations (CLRS fix-up).
 */
public final class RedBlackTreeVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            void insert(int value) {
                Node z = new Node(value);          // новый узел всегда красный
                bstInsert(z);
                while (z.parent != null && z.parent.red) {
                    if (z.parent == z.parent.parent.left) {
                        Node uncle = z.parent.parent.right;
                        if (red(uncle)) {
                            z.parent.red = false; uncle.red = false;
                            z.parent.parent.red = true; z = z.parent.parent;
                        } else {
                            if (z == z.parent.right) { z = z.parent; rotateLeft(z); }
                            z.parent.red = false; z.parent.parent.red = true;
                            rotateRight(z.parent.parent);
                        }
                    } else { /* зеркально */ }
                }
                root.red = false;
            }""";

    private static Scene render(Node root, Set<String> active, String caption) {
        return new Scene.Tree(toScene(root), active, Set.of(), caption, List.of());
    }

    private static Scene.Node toScene(Node node) {
        if (node == null) {
            return null;
        }
        String label = node.value + (node.red ? " R" : " B");
        return new Scene.Node(String.valueOf(node.value), label, toScene(node.left), toScene(node.right));
    }

    private static boolean red(Node node) {
        return node != null && node.red;
    }

    @Override
    public String id() {
        return "red-black-tree";
    }

    @Override
    public String title() {
        return "Красно-чёрное дерево: вставка";
    }

    @Override
    public String category() {
        return "Trees";
    }

    @Override
    public int level() {
        return 4;
    }

    @Override
    public String summary() {
        return "Вставка в RB-дерево: новый узел красный, затем fix-up перекрашивает родственников "
                + "и делает повороты. Корень всегда чёрный; видно каждое нарушение и его исправление.";
    }

    @Override
    public String inputHint() {
        return "уникальные числа через запятую — например: 10,20,30,15,25,5";
    }

    @Override
    public String defaultInput() {
        return "10,20,30,15,25,5";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "Вставка O(log n); каждый fix-up делает O(1) перекрасок и не более двух поворотов.";
    }

    @Override
    public String caveat() {
        return "Это вставка (без удаления). Удаление в RB-дереве заметно сложнее и здесь не моделируется.";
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
        trace.line(2).var("ключи", values.length)
                .add(render(tree.root, Set.of(), "старт: корень null"),
                        "Инициализация",
                        "Каждый новый узел красный. После вставки запускается fix-up, чтобы восстановить свойства.");
        for (int value : values) {
            trace.line(2).var("вставляем", value)
                    .add(render(tree.root, Set.of(), "вставка " + value),
                            "Новая вставка", "Вставляем " + value + " как красный лист в BST.");
            tree.insert(value, trace);
            trace.line(17).var("корень", tree.root == null ? "null" : tree.root.value)
                    .add(render(tree.root, Set.of(), "дерево после " + value),
                            "Вставка завершена",
                            "Корень чёрный. Высота не больше 2·log₂(n+1).");
        }
        trace.line(18).var("итог", values.length)
                .add(render(tree.root, Set.of(), "итоговое RB-дерево"),
                        "Ответ", "Все свойства RB-дерева восстановлены.");
        return trace.build();
    }

    private static final class Node {
        private final int value;
        private boolean red = true;
        private Node left;
        private Node right;
        private Node parent;

        private Node(int value) {
            this.value = value;
        }
    }

    private static final class Tree {
        private Node root;

        private void insert(int value, TraceBuilder<Scene> trace) {
            Node z = new Node(value);
            Node y = null;
            Node x = root;
            Set<String> path = new LinkedHashSet<>();
            while (x != null) {
                y = x;
                path.add(String.valueOf(x.value));
                trace.line(4).var("узел", x.value).var("сравнение", value + " ? " + x.value)
                        .add(render(root, Set.of(String.valueOf(x.value)), "спуск: " + x.value),
                                "Спуск",
                                value < x.value ? value + " < " + x.value + " → влево."
                                        : value + " > " + x.value + " → вправо.");
                x = value < x.value ? x.left : x.right;
            }
            z.parent = y;
            if (y == null) {
                root = z;
            } else if (value < y.value) {
                y.left = z;
            } else {
                y.right = z;
            }
            trace.line(5).var("новый узел", value).var("цвет", "красный")
                    .add(render(root, Set.of(String.valueOf(value)), "вставлен красный " + value),
                            "Красный лист",
                            "Нарушение может быть только из-за красного родителя. Запускаем fix-up.");
            fixup(z, trace, path);
            root.red = false;
        }

        private void fixup(Node z, TraceBuilder<Scene> trace, Set<String> path) {
            while (z.parent != null && z.parent.red) {
                Node parent = z.parent;
                Node grand = parent.parent;
                if (grand == null) {
                    break;
                }
                path.add(String.valueOf(grand.value));
                if (parent == grand.left) {
                    Node uncle = grand.right;
                    if (red(uncle)) {
                        trace.line(9).var("случай", "дядя красный").var("узел", z.value)
                                .add(render(root, Set.of(String.valueOf(z.value), String.valueOf(parent.value),
                                                        String.valueOf(grand.value)),
                                                "перекраска: дядя " + (uncle == null ? "null" : uncle.value) + " красный"),
                                        "Перекраска",
                                        "Родитель и дядя становятся чёрными, дед — красным. Проверяем деда.");
                        parent.red = false;
                        uncle.red = false;
                        grand.red = true;
                        z = grand;
                    } else {
                        if (z == parent.right) {
                            trace.line(11).var("случай", "LR").var("узел", z.value)
                                    .add(render(root, Set.of(String.valueOf(z.value), String.valueOf(parent.value)),
                                                    "z — правый ребёнок: левый поворот"),
                                            "Внутренний случай", "Сначала поворот вокруг родителя, чтобы получить LL.");
                            z = parent;
                            rotateLeft(z, trace);
                            parent = z.parent;
                            grand = parent == null ? null : parent.parent;
                        }
                        trace.line(13).var("случай", "LL").var("узел", z.value)
                                .add(render(root, Set.of(String.valueOf(z.value), String.valueOf(grand.value)),
                                                "перекраска и правый поворот"),
                                        "Перекраска + поворот",
                                        "Родитель чёрный, дед красный, правый поворот вокруг деда.");
                        if (parent != null) {
                            parent.red = false;
                        }
                        grand.red = true;
                        rotateRight(grand, trace);
                    }
                } else {
                    Node uncle = grand.left;
                    if (red(uncle)) {
                        trace.line(9).var("случай", "дядя красный (зеркально)").var("узел", z.value)
                                .add(render(root, Set.of(String.valueOf(z.value), String.valueOf(parent.value),
                                                String.valueOf(grand.value)), "перекраска (зеркально)"),
                                        "Перекраска", "Зеркальный случай: родитель и дядя чёрные, дед красный.");
                        parent.red = false;
                        uncle.red = false;
                        grand.red = true;
                        z = grand;
                    } else {
                        if (z == parent.left) {
                            trace.line(11).var("случай", "RL").var("узел", z.value)
                                    .add(render(root, Set.of(String.valueOf(z.value), String.valueOf(parent.value)),
                                                    "z — левый ребёнок: правый поворот"),
                                            "Внутренний случай", "Поворот вокруг родителя, чтобы получить RR.");
                            z = parent;
                            rotateRight(z, trace);
                            parent = z.parent;
                            grand = parent == null ? null : parent.parent;
                        }
                        trace.line(13).var("случай", "RR").var("узел", z.value)
                                .add(render(root, Set.of(String.valueOf(z.value), String.valueOf(grand.value)),
                                                "перекраска и левый поворот"),
                                        "Перекраска + поворот",
                                        "Родитель чёрный, дед красный, левый поворот вокруг деда.");
                        if (parent != null) {
                            parent.red = false;
                        }
                        grand.red = true;
                        rotateLeft(grand, trace);
                    }
                }
            }
            root.red = false;
        }

        private void rotateLeft(Node x, TraceBuilder<Scene> trace) {
            Node y = x.right;
            if (y == null) {
                return;
            }
            x.right = y.left;
            if (y.left != null) {
                y.left.parent = x;
            }
            y.parent = x.parent;
            if (x.parent == null) {
                root = y;
            } else if (x == x.parent.left) {
                x.parent.left = y;
            } else {
                x.parent.right = y;
            }
            y.left = x;
            x.parent = y;
            trace.line(11).var("поворот", "влево вокруг " + x.value)
                    .add(render(root, Set.of(String.valueOf(x.value), String.valueOf(y.value)),
                                    "левый поворот вокруг " + x.value),
                            "Поворот", "Левый поворот: " + y.value + " поднимается над " + x.value + ".");
        }

        private void rotateRight(Node x, TraceBuilder<Scene> trace) {
            Node y = x.left;
            if (y == null) {
                return;
            }
            x.left = y.right;
            if (y.right != null) {
                y.right.parent = x;
            }
            y.parent = x.parent;
            if (x.parent == null) {
                root = y;
            } else if (x == x.parent.right) {
                x.parent.right = y;
            } else {
                x.parent.left = y;
            }
            y.right = x;
            x.parent = y;
            trace.line(13).var("поворот", "вправо вокруг " + x.value)
                    .add(render(root, Set.of(String.valueOf(x.value), String.valueOf(y.value)),
                                    "правый поворот вокруг " + x.value),
                            "Поворот", "Правый поворот: " + y.value + " поднимается над " + x.value + ".");
        }
    }
}
