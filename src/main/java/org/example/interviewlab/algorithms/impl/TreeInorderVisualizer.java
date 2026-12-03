package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Trees;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Recursive in-order traversal with the real call stack shown at every step.
 */
public final class TreeInorderVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            void inorder(TreeNode node, List<Integer> out) {
                if (node == null) return;
                inorder(node.left, out);
                out.add(node.val);
                inorder(node.right, out);
            }""";

    private static String frame(Scene.Node node) {
        return "inorder(" + node.label() + ")";
    }

    private static List<String> callStack(List<String> stack) {
        List<String> frames = new ArrayList<>(stack);
        java.util.Collections.reverse(frames);
        return frames;
    }

    private static Scene render(Scene.Node root, Scene.Node active, Set<String> visited,
                                List<String> stack, List<String> out, String note) {
        Set<String> activeIds = active == null ? Set.of() : Set.of(active.id());
        Scene.Tree tree = new Scene.Tree(root, activeIds, visited, note, List.of("out: " + out));
        List<String> frames = callStack(stack);
        Scene.StackQueue framesScene = new Scene.StackQueue(frames, List.of(),
                frames.isEmpty() ? null : 0, null, "Стек вызовов (top сверху)", "", "");
        return new Scene.Composite(List.of(tree, framesScene), "");
    }

    @Override
    public String id() {
        return "tree-inorder";
    }

    @Override
    public String title() {
        return "In-order обход и стек вызовов";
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
        return "Рекурсия — это неявный стек. Видно, как кадры вызовов накапливаются при спуске влево "
                + "и снимаются после посещения узла; для BST in-order даёт отсортированный порядок.";
    }

    @Override
    public String inputHint() {
        return "BST в level-order — например: [4, 2, 6, 1, 3, 5, 7]";
    }

    @Override
    public String defaultInput() {
        return "[4, 2, 6, 1, 3, 5, 7]";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(n) время, O(h) память стека (h — высота дерева).";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        Scene.Node root = Trees.build(Trees.parseLevelOrder(input));
        if (root == null) {
            throw new VisualizerInputException("Дерево пусто — нужен хотя бы корень");
        }
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        List<String> out = new ArrayList<>();
        List<String> stack = new ArrayList<>();
        Set<String> visited = new LinkedHashSet<>();
        trace.line(1).var("out", "[]")
                .add(render(root, null, visited, stack, out, "старт: вызываем inorder(root)"),
                        "Инициализация", "Стек вызовов пуст, результат пуст. Начинаем с корня.");
        walk(root, 0, trace, out, stack, visited);
        trace.line(5).var("результат", out.toString()).call()
                .add(render(root, null, visited, stack, out, "обход завершён"),
                        "Ответ", "In-order порядок: " + out + ".");
        return trace.build();
    }

    private void walk(Scene.Node node, int depth, TraceBuilder<Scene> trace,
                      List<String> out, List<String> stack, Set<String> visited) {
        if (node == null) {
            return;
        }
        stack.add(frame(node));
        trace.line(1).var("узел", node.label())
                .call(callStack(stack))
                .add(render(node, node, visited, stack, out, "вход в inorder(" + node.label() + ")"),
                        "Вызов", "Кадр inorder(" + node.label() + ") добавлен в стек вызовов (глубина "
                                + stack.size() + ").");
        walk(node.left(), depth + 1, trace, out, stack, visited);
        visited.add(node.id());
        out.add(node.label());
        trace.line(3).var("узел", node.label()).counter("посещено", out.size())
                .call(callStack(stack))
                .add(render(node, node, visited, stack, out, "посещаем " + node.label()),
                        "Посещение узла",
                        "Левый ребёнок обработан → добавляем " + node.label() + " в результат: " + out + ".");
        walk(node.right(), depth + 1, trace, out, stack, visited);
        stack.remove(stack.size() - 1);
        trace.line(4).call(callStack(stack))
                .add(render(node, null, visited, stack, out, "выход из inorder(" + node.label() + ")"),
                        "Возврат", "Кадр inorder(" + node.label() + ") снят со стека.");
    }
}
