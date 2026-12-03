package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Trees;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;

import java.util.*;

/**
 * Level-order traversal: the queue contents are the algorithm state.
 */
public final class TreeBfsVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            List<List<Integer>> levelOrder(TreeNode root) {
                List<List<Integer>> result = new ArrayList<>();
                if (root == null) return result;
                Deque<TreeNode> queue = new ArrayDeque<>();
                queue.add(root);
                while (!queue.isEmpty()) {
                    int levelSize = queue.size();
                    List<Integer> level = new ArrayList<>();
                    for (int i = 0; i < levelSize; i++) {
                        TreeNode node = queue.poll();
                        level.add(node.val);
                        if (node.left != null) queue.add(node.left);
                        if (node.right != null) queue.add(node.right);
                    }
                    result.add(level);
                }
                return result;
            }""";

    private static String labels(Deque<Scene.Node> queue) {
        List<String> labels = new ArrayList<>();
        queue.forEach(node -> labels.add(node.label()));
        return labels.toString();
    }

    private static Scene render(Scene.Node root, Scene.Node active, Set<String> visited,
                                Deque<Scene.Node> queue, List<String> order,
                                List<List<String>> levels, int level, String note) {
        Set<String> activeIds = active == null ? Set.of() : Set.of(active.id());
        List<String> annotations = new ArrayList<>();
        annotations.add("уровень: " + level + " · очередь: " + labels(queue));
        Scene.Tree tree = new Scene.Tree(root, activeIds, visited, note, annotations);

        List<String> queueLabels = new ArrayList<>();
        queue.forEach(node -> queueLabels.add(node.label()));
        Scene.StackQueue queueScene = new Scene.StackQueue(
                List.of(), queueLabels, null, queueLabels.isEmpty() ? null : 0,
                "", "Очередь (front слева)", "");

        List<List<String>> rows = new ArrayList<>();
        for (int i = 0; i < levels.size(); i++) {
            rows.add(List.of(String.valueOf(i), String.join(", ", levels.get(i))));
        }
        if (rows.isEmpty()) {
            rows.add(List.of("—", "—"));
        }
        Scene.Table table = new Scene.Table(List.of("уровень", "значения"), rows,
                Set.of(level), "собранные уровни");
        return new Scene.Composite(List.of(tree, queueScene, table), "");
    }

    @Override
    public String id() {
        return "tree-bfs";
    }

    @Override
    public String title() {
        return "BFS по дереву (level order)";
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
        return "Очередь обходит дерево по уровням. Видно, как levelSize фиксирует границу уровня "
                + "и почему без него уровни «сливаются».";
    }

    @Override
    public String inputHint() {
        return "дерево в level-order, null для отсутствующего ребёнка — например: [3, 9, 20, null, null, 15, 7]";
    }

    @Override
    public String defaultInput() {
        return "[3, 9, 20, null, null, 15, 7]";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(n) время, O(w) память, где w — максимальная ширина уровня.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        Scene.Node root = Trees.build(Trees.parseLevelOrder(input));
        if (root == null) {
            throw new VisualizerInputException("Дерево пусто — нужен хотя бы корень");
        }
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        Deque<Scene.Node> queue = new ArrayDeque<>();
        queue.add(root);
        Set<String> visited = new LinkedHashSet<>();
        List<String> order = new ArrayList<>();
        List<List<String>> levels = new ArrayList<>();
        List<String> currentLevel = new ArrayList<>();
        int level = 0;

        trace.line(4).var("queue", "[" + root.label() + "]")
                .add(render(root, null, visited, queue, order, levels, level, "старт"),
                        "Инициализация", "В очередь положен корень " + root.label() + ".");

        while (!queue.isEmpty()) {
            int levelSize = queue.size();
            currentLevel = new ArrayList<>();
            trace.line(6).var("levelSize", levelSize).var("уровень", level)
                    .add(render(root, null, visited, queue, order, levels, level,
                                    "фиксируем границу уровня: " + levelSize + " узлов"),
                            "Новый уровень",
                            "levelSize = queue.size() = " + levelSize + ". Столько узлов относится к текущему уровню; "
                                    + "дети, добавленные во время обхода, попадут в следующий.");
            for (int i = 0; i < levelSize; i++) {
                Scene.Node node = queue.poll();
                visited.add(node.id());
                order.add(node.label());
                currentLevel.add(node.label());
                trace.line(9).var("узел", node.label()).counter("посещено", order.size())
                        .add(render(root, node, visited, queue, order, levels, level,
                                        "извлекаем " + node.label()),
                                "Извлечение из очереди",
                                "Обрабатываем " + node.label() + " (уровень " + level + "). В очереди осталось "
                                        + queue.size() + ".");
                if (node.left() != null) {
                    queue.add(node.left());
                }
                if (node.right() != null) {
                    queue.add(node.right());
                }
                trace.line(12).var("queue", labels(queue))
                        .add(render(root, node, visited, queue, order, levels, level,
                                        "добавили детей"),
                                "Добавление детей",
                                "Дети " + node.label() + " добавлены в конец очереди: " + labels(queue) + ".");
            }
            levels.add(List.copyOf(currentLevel));
            level++;
            trace.line(16).add(render(root, null, visited, queue, order, levels, level - 1,
                            "уровень завершён: " + currentLevel),
                    "Уровень собран",
                    "Записали уровень [" + String.join(", ", currentLevel) + "]. Переходим к следующему.");
        }

        trace.line(18).var("результат", levels.toString())
                .add(render(root, null, visited, queue, order, levels, level - 1, "обход завершён"),
                        "Ответ",
                        "Level-order: " + order + ". Уровни: " + levels + ".");
        return trace.build();
    }
}
