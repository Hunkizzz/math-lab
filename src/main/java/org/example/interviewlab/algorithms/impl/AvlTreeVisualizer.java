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
 * AVL insertion with height updates and LL/RR/LR/RL rotations.
 */
public final class AvlTreeVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            int height(Node n) { return n == null ? 0 : n.height; }
            void update(Node n) { n.height = 1 + Math.max(height(n.left), height(n.right)); }
            int balance(Node n) { return height(n.left) - height(n.right); }
            
            Node insert(Node node, int value) {
                if (node == null) return new Node(value);
                if (value < node.value) node.left = insert(node.left, value);
                else node.right = insert(node.right, value);
            
                update(node);
                int b = balance(node);
                if (b > 1 && value < node.left.value) return rotateRight(node);
                if (b < -1 && value > node.right.value) return rotateLeft(node);
                if (b > 1 && value > node.left.value) {
                    node.left = rotateLeft(node.left);
                    return rotateRight(node);
                }
                if (b < -1 && value < node.right.value) {
                    node.right = rotateRight(node.right);
                    return rotateLeft(node);
                }
                return node;
            }""";

    private static Scene render(Node root, Set<String> active, Set<String> visited, String caption) {
        return new Scene.Tree(toScene(root), active, visited, caption, List.of());
    }

    private static Scene.Node toScene(Node node) {
        if (node == null) {
            return null;
        }
        return new Scene.Node(String.valueOf(node.value), String.valueOf(node.value),
                toScene(node.left), toScene(node.right));
    }

    @Override
    public String id() {
        return "avl-tree";
    }

    @Override
    public String title() {
        return "AVL-дерево: вставка и балансировка";
    }

    @Override
    public String category() {
        return "Trees";
    }

    @Override
    public int level() {
        return 3;
    }

    @Override
    public String summary() {
        return "AVL держит для каждого узла высоту и баланс. После вставки высоты обновляются вверх; "
                + "если баланс вышел за [-1, 1], выполняется LL/RR/LR/RL-поворот. Видно каждое сравнение и поворот.";
    }

    @Override
    public String inputHint() {
        return "уникальные числа через запятую — например: 30,20,40,10,25,50,5";
    }

    @Override
    public String defaultInput() {
        return "30,20,40,10,25,50,5";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "Вставка и поиск O(log n); каждый поворот O(1), но требует обновления высот вдоль пути.";
    }

    @Override
    public String caveat() {
        return "Показаны вставки уникальных ключей. Удаление в AVL сложнее и здесь не моделируется.";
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
        trace.line(6).var("ключи", values.length)
                .add(render(tree.root, Set.of(), Set.of(), "старт: дерево пустое"),
                        "Инициализация", "AVL-дерево пустое. Вставляем ключи по одному.");
        for (int value : values) {
            trace.line(7).var("вставляем", value)
                    .add(render(tree.root, Set.of(), Set.of(), "вставка " + value),
                            "Новая вставка", "Ищем место для " + value + " как в обычном BST.");
            tree.insert(value, trace);
            trace.line(20).var("готово", value)
                    .add(render(tree.root, Set.of(), Set.of(),
                                    "дерево после " + value + ": высота " + tree.height(tree.root)),
                            "Вставка завершена",
                            "Все балансы восстановлены. Высота дерева: " + tree.height(tree.root) + ".");
        }
        trace.line(26).var("итог", tree.inorder())
                .add(render(tree.root, Set.of(), Set.of(), "итоговое AVL-дерево"),
                        "Ответ", "In-order: " + tree.inorder() + " (отсортировано, как и должно быть в BST).");
        return trace.build();
    }

    private static final class Node {
        private final int value;
        private int height = 1;
        private Node left;
        private Node right;

        private Node(int value) {
            this.value = value;
        }
    }

    private static final class Tree {
        private Node root;

        private int height(Node node) {
            return node == null ? 0 : node.height;
        }

        private void update(Node node) {
            node.height = 1 + Math.max(height(node.left), height(node.right));
        }

        private int balance(Node node) {
            return height(node.left) - height(node.right);
        }

        private Node rotateRight(Node y, TraceBuilder<Scene> trace, String reason) {
            Node x = y.left;
            y.left = x.right;
            x.right = y;
            update(y);
            update(x);
            if (root == y) {
                root = x;
            }
            trace.line(14).var("поворот", reason)
                    .add(render(root, Set.of(String.valueOf(x.value), String.valueOf(y.value)),
                                    Set.of(), "правый поворот вокруг " + y.value + ": " + reason),
                            "Поворот", reason + ". " + x.value + " поднимается над " + y.value + ".");
            return x;
        }

        private Node rotateLeft(Node x, TraceBuilder<Scene> trace, String reason) {
            Node y = x.right;
            x.right = y.left;
            y.left = x;
            update(x);
            update(y);
            if (root == x) {
                root = y;
            }
            trace.line(15).var("поворот", reason)
                    .add(render(root, Set.of(String.valueOf(x.value), String.valueOf(y.value)),
                                    Set.of(), "левый поворот вокруг " + x.value + ": " + reason),
                            "Поворот", reason + ". " + y.value + " поднимается над " + x.value + ".");
            return y;
        }

        private void insert(int value, TraceBuilder<Scene> trace) {
            if (root == null) {
                root = new Node(value);
                trace.line(7).var("корень", value)
                        .add(render(root, Set.of(String.valueOf(value)), Set.of(),
                                        "новый корень " + value),
                                "Корень", "Дерево было пустым — " + value + " становится корнем.");
                return;
            }
            insert(root, value, trace, new LinkedHashSet<>());
        }

        private Node insert(Node node, int value, TraceBuilder<Scene> trace, Set<String> visited) {
            if (node == null) {
                Node created = new Node(value);
                trace.line(7).var("лист", value)
                        .add(render(root, Set.of(String.valueOf(value)), Set.copyOf(visited),
                                        "вставлен лист " + value),
                                "Лист",
                                "Дошли до null — создаём лист " + value + " и поднимаемся обратно, "
                                        + "обновляя высоты.");
                return created;
            }
            visited.add(String.valueOf(node.value));
            trace.line(8).var("узел", node.value).var("сравнение", value + " ? " + node.value)
                    .add(render(root, Set.of(String.valueOf(node.value)), Set.copyOf(visited),
                                    "сравниваем " + value + " с " + node.value),
                            "Спуск",
                            value < node.value ? value + " < " + node.value + " → влево."
                                    : value + " > " + node.value + " → вправо.");
            if (value < node.value) {
                node.left = insert(node.left, value, trace, visited);
            } else {
                node.right = insert(node.right, value, trace, visited);
            }
            update(node);
            int balance = balance(node);
            if (Math.abs(balance) > 1) {
                trace.line(11).vars(java.util.Map.of("узел", node.value, "balance", balance))
                        .add(render(root, Set.of(String.valueOf(node.value)), Set.copyOf(visited),
                                        "дисбаланс в " + node.value + ": " + balance),
                                "Дисбаланс",
                                "Баланс " + node.value + " = " + balance + " — нужен поворот.");
            }
            boolean isRoot = node == root;
            if (balance > 1 && value < node.left.value) {
                trace.line(14).var("случай", "LL")
                        .add(render(root, Set.of(String.valueOf(node.value)), Set.copyOf(visited),
                                        "LL в " + node.value), "Случай LL",
                                "Левый ребёнок перегружен слева — один правый поворот.");
                Node result = rotateRight(node, trace, "LL");
                if (isRoot) {
                    root = result;
                }
                return result;
            }
            if (balance < -1 && value > node.right.value) {
                trace.line(15).var("случай", "RR")
                        .add(render(root, Set.of(String.valueOf(node.value)), Set.copyOf(visited),
                                        "RR в " + node.value), "Случай RR",
                                "Правый ребёнок перегружен справа — один левый поворот.");
                Node result = rotateLeft(node, trace, "RR");
                if (isRoot) {
                    root = result;
                }
                return result;
            }
            if (balance > 1 && value > node.left.value) {
                trace.line(16).var("случай", "LR")
                        .add(render(root, Set.of(String.valueOf(node.value)), Set.copyOf(visited),
                                        "LR в " + node.value), "Случай LR",
                                "Сначала левый поворот у левого ребёнка, затем правый у узла.");
                node.left = rotateLeft(node.left, trace, "LR: внутренний");
                Node result = rotateRight(node, trace, "LR: внешний");
                if (isRoot) {
                    root = result;
                }
                return result;
            }
            if (balance < -1 && value < node.right.value) {
                trace.line(18).var("случай", "RL")
                        .add(render(root, Set.of(String.valueOf(node.value)), Set.copyOf(visited),
                                        "RL в " + node.value), "Случай RL",
                                "Сначала правый поворот у правого ребёнка, затем левый у узла.");
                node.right = rotateRight(node.right, trace, "RL: внутренний");
                Node result = rotateLeft(node, trace, "RL: внешний");
                if (isRoot) {
                    root = result;
                }
                return result;
            }
            trace.line(26).var("высота", node.height).var("balance", balance)
                    .add(render(root, Set.of(String.valueOf(node.value)), Set.copyOf(visited),
                                    "узел " + node.value + " сбалансирован"),
                            "Баланс в норме",
                            "Высота " + node.value + " = " + node.height + ", balance = " + balance + ".");
            return node;
        }

        private List<Integer> inorder() {
            List<Integer> values = new ArrayList<>();
            inorder(root, values);
            return values;
        }

        private void inorder(Node node, List<Integer> values) {
            if (node == null) {
                return;
            }
            inorder(node.left, values);
            values.add(node.value);
            inorder(node.right, values);
        }
    }
}
