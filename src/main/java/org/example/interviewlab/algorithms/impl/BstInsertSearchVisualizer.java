package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Inputs;
import org.example.interviewlab.algorithms.Trees;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * BST search and insert share one traversal; the tree snapshot is rebuilt per step.
 */
public final class BstInsertSearchVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            boolean searchBST(TreeNode node, int value) {
                while (node != null) {
                    if (value == node.val) return true;
                    node = value < node.val ? node.left : node.right;
                }
                return false;
            }
            
            TreeNode insertIntoBST(TreeNode node, int value) {
                if (node == null) return new TreeNode(value);
                if (value < node.val) node.left = insertIntoBST(node.left, value);
                else if (value > node.val) node.right = insertIntoBST(node.right, value);
                return node;
            }""";

    private static Scene render(MutableNode root, MutableNode active, String note) {
        Scene.Node scene = root == null ? null : root.toScene();
        Set<String> activeIds = active == null ? Set.of() : Set.of(String.valueOf(active.value));
        return new Scene.Tree(scene, activeIds, Set.of(), note, List.of());
    }

    @Override
    public String id() {
        return "bst-insert-search";
    }

    @Override
    public String title() {
        return "BST: поиск и вставка";
    }

    @Override
    public String category() {
        return "Trees";
    }

    @Override
    public int level() {
        return 2;
    }

    @Override
    public String summary() {
        return "Один и тот же спуск по инварианту BST: меньше — влево, больше — вправо. "
                + "Если значение найдено — это поиск; если дошли до null — вставка нового листа.";
    }

    @Override
    public String inputHint() {
        return "BST в level-order; значение — например: [8,3,10,1,6,null,14]; 5";
    }

    @Override
    public String defaultInput() {
        return "[8,3,10,1,6,null,14]; 5";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(h) время; O(1) итеративно, O(h) рекурсивно. В вырожденном дереве h = n.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        String[] parts = Inputs.parts(input, 2);
        Scene.Node parsed = Trees.build(Trees.parseLevelOrder(parts[0]));
        int value = Inputs.integer(parts[1]);
        MutableNode root = MutableNode.from(parsed);
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        trace.line(2).var("вставляем/ищем", value)
                .add(render(root, null, "старт в корне"),
                        "Инициализация",
                        "Спускаемся от корня, сравнивая значение с узлами. В BST это O(h).");
        if (root == null) {
            root = new MutableNode(value);
            trace.line(11).var("корень", value)
                    .add(render(root, null, "дерево было пустым"),
                            "Новый корень", "Вставляем " + value + " как корень.");
            return trace.build();
        }
        MutableNode node = root;
        Set<String> visited = new LinkedHashSet<>();
        while (node != null) {
            visited.add(String.valueOf(node.value));
            trace.line(3).var("узел", node.value).var("сравнение", value + " ? " + node.value)
                    .call("searchBST")
                    .add(render(root, node, "сравниваем " + value + " с " + node.value),
                            "Сравнение",
                            value == node.value ? "Значения равны." : value < node.value
                                    ? value + " < " + node.value + " → идём влево."
                                    : value + " > " + node.value + " → идём вправо.");
            if (value == node.value) {
                trace.line(4).var("результат", true)
                        .add(render(root, node, "найдено: " + value),
                                "Найдено", "Значение уже есть в дереве — для поиска true, вставка не нужна.");
                return trace.build();
            }
            if (value < node.value) {
                if (node.left == null) {
                    node.left = new MutableNode(value);
                    trace.line(13).var("вставлен", value + " слева от " + node.value)
                            .add(render(root, node.left, "вставка"),
                                    "Вставка",
                                    "Левый ребёнок отсутствует — создаём лист " + value + ".");
                    return trace.build();
                }
                trace.line(6).var("направление", "влево")
                        .add(render(root, node, "влево"),
                                "Шаг влево", "Переходим к левому поддереву.");
                node = node.left;
            } else {
                if (node.right == null) {
                    node.right = new MutableNode(value);
                    trace.line(14).var("вставлен", value + " справа от " + node.value)
                            .add(render(root, node.right, "вставка"),
                                    "Вставка",
                                    "Правый ребёнок отсутствует — создаём лист " + value + ".");
                    return trace.build();
                }
                trace.line(7).var("направление", "вправо")
                        .add(render(root, node, "вправо"),
                                "Шаг вправо", "Переходим к правому поддереву.");
                node = node.right;
            }
        }
        return trace.build();
    }

    /**
     * Mutable tree used only to build snapshots.
     */
    private static final class MutableNode {
        private final int value;
        private MutableNode left;
        private MutableNode right;

        private MutableNode(int value) {
            this.value = value;
        }

        private static MutableNode from(Scene.Node node) {
            if (node == null) {
                return null;
            }
            MutableNode created = new MutableNode(Integer.parseInt(node.label()));
            created.left = from(node.left());
            created.right = from(node.right());
            return created;
        }

        private Scene.Node toScene() {
            return new Scene.Node(String.valueOf(value), String.valueOf(value),
                    left == null ? null : left.toScene(),
                    right == null ? null : right.toScene());
        }
    }
}
