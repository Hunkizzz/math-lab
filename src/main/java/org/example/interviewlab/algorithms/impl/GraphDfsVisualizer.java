package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Inputs;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;

import java.util.*;

/**
 * Recursive DFS over a small graph, with the call stack and visit order shown.
 */
public final class GraphDfsVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            void dfs(String node, Map<String, List<String>> adj, Set<String> visited, List<String> order) {
                if (!visited.add(node)) return;
                order.add(node);
                for (String neighbour : adj.getOrDefault(node, List.of())) {
                    dfs(neighbour, adj, visited, order);
                }
            }""";

    private static List<String> callStack(List<String> stack) {
        List<String> frames = new ArrayList<>(stack);
        java.util.Collections.reverse(frames);
        return frames;
    }

    private static Map<String, double[]> circleLayout(List<String> vertices) {
        Map<String, double[]> positions = new LinkedHashMap<>();
        int n = Math.max(1, vertices.size());
        for (int i = 0; i < n; i++) {
            double angle = 2 * Math.PI * i / n - Math.PI / 2;
            positions.put(vertices.get(i), new double[]{0.5 + 0.36 * Math.cos(angle), 0.5 + 0.36 * Math.sin(angle)});
        }
        return positions;
    }

    private static Scene render(Map<String, List<String>> adjacency, Map<String, double[]> positions,
                                String active, Set<String> visited, List<String> stack,
                                List<String> order, String note) {
        List<Scene.Vertex> vertices = new ArrayList<>();
        for (Map.Entry<String, double[]> entry : positions.entrySet()) {
            vertices.add(new Scene.Vertex(entry.getKey(), entry.getKey(),
                    entry.getValue()[0], entry.getValue()[1], ""));
        }
        List<Scene.Edge> edges = new ArrayList<>();
        for (Map.Entry<String, List<String>> entry : adjacency.entrySet()) {
            for (String target : entry.getValue()) {
                edges.add(new Scene.Edge(entry.getKey(), target, "", true,
                        active != null && active.equals(entry.getKey())));
            }
        }
        Scene.Graph graph = new Scene.Graph(vertices, edges,
                active == null ? Set.of() : Set.of(active), visited, note);
        List<String> frames = callStack(stack);
        Scene.StackQueue framesScene = new Scene.StackQueue(frames, List.of(),
                frames.isEmpty() ? null : 0, null, "Стек вызовов", "", "");
        Scene.Table table = new Scene.Table(List.of("порядок"), order.stream().map(List::of).toList(),
                Set.of(), "посещённые вершины");
        return new Scene.Composite(List.of(graph, framesScene, table), "");
    }

    @Override
    public String id() {
        return "graph-dfs";
    }

    @Override
    public String title() {
        return "DFS по графу";
    }

    @Override
    public String category() {
        return "Graphs";
    }

    @Override
    public int level() {
        return 2;
    }

    @Override
    public String summary() {
        return "Глубина вместо ширины: рекурсивный DFS с отметкой посещённых вершин. "
                + "Стек вызовов показывает, как алгоритм «проваливается» по одному пути и откатывается.";
    }

    @Override
    public String inputHint() {
        return "список смежности — например: A: B, C; B: D; C: D; D: E; E:";
    }

    @Override
    public String defaultInput() {
        return "A: B, C; B: D; C: D; D: E; E:";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(V + E) время, O(V) память на visited и стек.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        Map<String, List<String>> adjacency = new LinkedHashMap<>();
        for (String[] row : Inputs.adjacency(input)) {
            if (row.length == 0 || row[0].isBlank()) {
                continue;
            }
            String from = row[0].strip();
            List<String> targets = new ArrayList<>();
            if (row.length > 1) {
                for (String token : row[1].split("[,\\s]+")) {
                    if (!token.isBlank()) {
                        targets.add(token.strip());
                    }
                }
            }
            adjacency.put(from, targets);
        }
        if (adjacency.isEmpty()) {
            throw new VisualizerInputException("Нужен хотя бы один узел: A: B, C");
        }

        List<String> vertices = new ArrayList<>(adjacency.keySet());
        for (List<String> targets : adjacency.values()) {
            for (String target : targets) {
                if (!vertices.contains(target)) {
                    vertices.add(target);
                }
            }
        }
        Map<String, double[]> positions = circleLayout(vertices);

        TraceBuilder<Scene> trace = new TraceBuilder<>();
        Set<String> visited = new LinkedHashSet<>();
        List<String> order = new ArrayList<>();
        List<String> stack = new ArrayList<>();
        String start = vertices.get(0);

        trace.line(1).var("старт", start).var("visited", "{}")
                .add(render(adjacency, positions, null, visited, stack, order, "старт из " + start),
                        "Инициализация",
                        "Граф из " + vertices.size() + " вершин. Запускаем DFS из " + start + ".");

        dfs(start, adjacency, positions, trace, visited, order, stack);
        trace.line(5).var("порядок", order.toString())
                .add(render(adjacency, positions, null, visited, stack, order, "обход завершён"),
                        "Ответ", "Порядок обхода DFS: " + order + ".");
        return trace.build();
    }

    private void dfs(String node, Map<String, List<String>> adjacency, Map<String, double[]> positions,
                     TraceBuilder<Scene> trace, Set<String> visited, List<String> order, List<String> stack) {
        if (!visited.add(node)) {
            trace.line(2).var("вершина", node).var("visited", visited.toString())
                    .call(callStack(stack))
                    .add(render(adjacency, positions, node, visited, stack, order,
                                    node + " уже посещена — возврат"),
                            "Пропуск",
                            "Вершина " + node + " уже в visited, повторно не обходим (защита от циклов).");
            return;
        }
        stack.add("dfs(" + node + ")");
        order.add(node);
        trace.line(3).var("вершина", node).counter("посещено", order.size())
                .call(callStack(stack))
                .add(render(adjacency, positions, node, visited, stack, order, "посещаем " + node),
                        "Посещение",
                        "Отмечаем " + node + " посещённой и добавляем в порядок. Стек вызовов: " + stack.size() + ".");
        for (String neighbour : adjacency.getOrDefault(node, List.of())) {
            trace.line(4).var("откуда", node).var("куда", neighbour)
                    .call(callStack(stack))
                    .add(render(adjacency, positions, node, visited, stack, order,
                                    "ребро " + node + " → " + neighbour),
                            "Обход соседа",
                            "Из " + node + " идём в " + neighbour
                                    + (visited.contains(neighbour) ? " (уже посещена — будет возврат)." : "."));
            dfs(neighbour, adjacency, positions, trace, visited, order, stack);
        }
        stack.remove(stack.size() - 1);
        trace.line(6).call(callStack(stack))
                .add(render(adjacency, positions, node, visited, stack, order, "возврат из " + node),
                        "Возврат", "Кадр dfs(" + node + ") снят, управление возвращается вызывающему.");
    }
}
