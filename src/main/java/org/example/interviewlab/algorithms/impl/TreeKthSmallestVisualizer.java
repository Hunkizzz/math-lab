package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Inputs;
import org.example.interviewlab.algorithms.Trees;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Kth smallest value in a BST: in-order traversal with an explicit counter.
 */
public final class TreeKthSmallestVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            int kthSmallest(TreeNode node, int k) {
                Deque<TreeNode> stack = new ArrayDeque<>();
                while (node != null || !stack.isEmpty()) {
                    while (node != null) {
                        stack.push(node);
                        node = node.left;
                    }
                    node = stack.pop();
                    if (--k == 0) return node.val;
                    node = node.right;
                }
                return -1;
            }""";

    private static Scene.Node find(Scene.Node root, String label) {
        if (root == null) {
            return null;
        }
        if (root.label().equals(label)) {
            return root;
        }
        Scene.Node left = find(root.left(), label);
        return left != null ? left : find(root.right(), label);
    }

    private static List<String> frames(List<String> stack) {
        List<String> copy = new ArrayList<>(stack);
        java.util.Collections.reverse(copy);
        return copy;
    }

    private static Scene render(Scene.Node root, Scene.Node active, Set<String> visited,
                                List<String> stack, String note) {
        Set<String> activeIds = active == null ? Set.of() : Set.of(active.id());
        Scene.Tree tree = new Scene.Tree(root, activeIds, visited, note,
                List.of("stack: " + stack));
        return tree;
    }

    @Override
    public String id() {
        return "tree-kth-smallest";
    }

    @Override
    public String title() {
        return "Kth Smallest in BST";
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
        return "In-order обход BST даёт возрастающий порядок. Счётчик уменьшается на каждом посещении, "
                + "поэтому k-й элемент находится без полной сортировки.";
    }

    @Override
    public String inputHint() {
        return "BST в level-order; k — например: [5,3,8,2,4,7,9]; 3";
    }

    @Override
    public String defaultInput() {
        return "[5,3,8,2,4,7,9]; 3";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(h + k) время, O(h) память стека (h — высота дерева).";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        String[] parts = Inputs.parts(input, 2);
        Scene.Node root = Trees.build(Trees.parseLevelOrder(parts[0]));
        int k = Inputs.integer(parts[1]);
        if (root == null) {
            throw new VisualizerInputException("Дерево пусто");
        }
        if (k < 1 || k > Trees.size(root)) {
            throw new VisualizerInputException("k должно быть в диапазоне 1.." + Trees.size(root));
        }
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        List<String> stack = new ArrayList<>();
        Set<String> visited = new LinkedHashSet<>();
        int[] counter = {k};
        trace.line(1).var("k", k).var("stack", "[]")
                .add(render(root, null, visited, stack, "старт: k=" + k),
                        "Инициализация",
                        "Идём в самый левый узел: в BST это минимум.");
        Scene.Node node = root;
        while (node != null || !stack.isEmpty()) {
            while (node != null) {
                stack.add(node.label());
                trace.line(3).var("push", node.label())
                        .call(frames(stack))
                        .add(render(root, node, visited, stack, "спускаемся влево: " + node.label()),
                                "Спуск влево",
                                "Кладём " + node.label() + " в стек и идём к левому ребёнку.");
                node = node.left();
            }
            String label = stack.remove(stack.size() - 1);
            Scene.Node current = find(root, label);
            visited.add(label);
            counter[0]--;
            trace.line(6).var("узел", label).var("осталось k", counter[0])
                    .counter("посещено", k - counter[0])
                    .call(frames(stack))
                    .add(render(root, current, visited, stack,
                                    "посещаем " + label + ", k=" + counter[0]),
                            "Посещение",
                            "In-order: " + label + ". Счётчик k стал " + counter[0] + ".");
            if (counter[0] == 0) {
                trace.line(7).var("результат", label)
                        .add(render(root, current, visited, stack, "k-й элемент: " + label),
                                "Найдено", "Это " + k + "-й по возрастанию элемент BST — " + label + ".");
                return trace.build();
            }
            node = current == null ? null : current.right();
        }
        trace.line(10).var("результат", -1)
                .add(render(root, null, visited, stack, "не найдено"),
                        "Не найдено", "k вне диапазона — возвращаем -1.");
        return trace.build();
    }
}
