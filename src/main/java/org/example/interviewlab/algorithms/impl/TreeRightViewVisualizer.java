package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Trees;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;

import java.util.*;

/**
 * Right side view: last node of every BFS level.
 */
public final class TreeRightViewVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            int[] rightSideView(TreeNode root) {
                List<Integer> result = new ArrayList<>();
                if (root == null) return new int[0];
                Deque<TreeNode> queue = new ArrayDeque<>();
                queue.add(root);
                while (!queue.isEmpty()) {
                    int size = queue.size();
                    for (int i = 0; i < size; i++) {
                        TreeNode node = queue.poll();
                        if (i == size - 1) result.add(node.val);
                        if (node.left != null) queue.add(node.left);
                        if (node.right != null) queue.add(node.right);
                    }
                }
                return result.stream().mapToInt(Integer::intValue).toArray();
            }""";

    private static Scene render(Scene.Node root, Scene.Node active, Set<String> visited,
                                Deque<Scene.Node> queue, List<List<String>> levels,
                                List<Integer> right, String note) {
        Set<String> activeIds = active == null ? Set.of() : Set.of(active.id());
        List<String> annotations = new ArrayList<>();
        annotations.add("очередь: " + queue.stream().map(Scene.Node::label).toList());
        annotations.add("right: " + right);
        Scene.Tree tree = new Scene.Tree(root, activeIds, visited, note, annotations);
        List<List<String>> rows = new ArrayList<>();
        for (int i = 0; i < levels.size(); i++) {
            rows.add(List.of(String.valueOf(i), String.join(", ", levels.get(i))));
        }
        if (rows.isEmpty()) {
            rows.add(List.of("—", "—"));
        }
        Scene.Table table = new Scene.Table(List.of("уровень", "узлы"), rows, Set.of(),
                "уровни");
        return new Scene.Composite(List.of(tree, table), "");
    }

    @Override
    public String id() {
        return "tree-right-view";
    }

    @Override
    public String title() {
        return "Binary Tree Right Side View";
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
        return "BFS по уровням: правый вид — это последний узел каждого уровня. "
                + "Размер уровня фиксируется до обработки, поэтому дети не смешиваются с текущим уровнем.";
    }

    @Override
    public String inputHint() {
        return "дерево в level-order — например: [1,2,3,null,5,null,4]";
    }

    @Override
    public String defaultInput() {
        return "[1,2,3,null,5,null,4]";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(n) время, O(w) память очереди (w — ширина уровня).";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        Scene.Node root = Trees.build(Trees.parseLevelOrder(input));
        if (root == null) {
            throw new VisualizerInputException("Дерево пусто");
        }
        Deque<Scene.Node> queue = new ArrayDeque<>();
        queue.add(root);
        List<List<String>> levels = new ArrayList<>();
        List<Integer> right = new ArrayList<>();
        Set<String> visited = new LinkedHashSet<>();
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        trace.line(3).var("queue", "[" + root.label() + "]")
                .add(render(root, null, visited, queue, levels, right, "старт"),
                        "Инициализация", "В очередь помещён корень " + root.label() + ".");
        while (!queue.isEmpty()) {
            int size = queue.size();
            List<String> level = new ArrayList<>();
            trace.line(7).var("levelSize", size)
                    .add(render(root, null, visited, queue, levels, right,
                                    "уровень: " + size + " узлов"),
                            "Новый уровень",
                            "Обрабатываем ровно " + size + " узлов; последний даст правый вид.");
            Scene.Node last = null;
            for (int i = 0; i < size; i++) {
                Scene.Node node = queue.poll();
                level.add(node.label());
                visited.add(node.id());
                boolean isLast = i == size - 1;
                trace.line(10).var("узел", node.label()).var("последний", isLast)
                        .add(render(root, node, visited, queue, levels, right,
                                        isLast ? "последний на уровне — в ответ"
                                                : "не последний — пропускаем"),
                                isLast ? "Правый узел" : "Промежуточный узел",
                                isLast ? "Это последний узел уровня → добавляем " + node.label()
                                        + " в правый вид." : "Не последний на уровне.");
                if (isLast) {
                    last = node;
                    right.add(Integer.parseInt(node.label()));
                }
                if (node.left() != null) {
                    queue.add(node.left());
                }
                if (node.right() != null) {
                    queue.add(node.right());
                }
            }
            levels.add(level);
            trace.line(13).var("уровень", level.toString()).var("right", right.toString())
                    .add(render(root, last, visited, queue, levels, right,
                                    "уровень " + level + " → " + (last == null ? "—" : last.label())),
                            "Уровень собран",
                            "Уровень " + levels.size() + ": " + level + ". Правый вид: " + right + ".");
        }
        trace.line(17).var("результат", right.toString())
                .add(render(root, null, visited, queue, levels, right, "готово"),
                        "Ответ", "Right side view: " + right + ".");
        return trace.build();
    }
}
