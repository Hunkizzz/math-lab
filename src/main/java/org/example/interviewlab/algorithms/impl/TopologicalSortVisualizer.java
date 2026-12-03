package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Inputs;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;

import java.util.*;

/**
 * Kahn's topological sort: indegrees, the ready queue and the resulting order.
 */
public final class TopologicalSortVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            int[] topoSort(int n, int[][] edges) {
                List<List<Integer>> adj = new ArrayList<>();
                int[] indegree = new int[n];
                for (int[] edge : edges) {
                    adj.get(edge[0]).add(edge[1]);
                    indegree[edge[1]]++;
                }
                Deque<Integer> queue = new ArrayDeque<>();
                for (int i = 0; i < n; i++) {
                    if (indegree[i] == 0) queue.add(i);
                }
                int[] order = new int[n];
                int index = 0;
                while (!queue.isEmpty()) {
                    int node = queue.poll();
                    order[index++] = node;
                    for (int next : adj.get(node)) {
                        if (--indegree[next] == 0) queue.add(next);
                    }
                }
                return index == n ? order : new int[0];
            }""";

    private static Map<String, Object> indegreeVars(int[] indegree) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("indegree", java.util.Arrays.toString(indegree));
        return map;
    }

    private static Scene render(int n, List<List<Integer>> adjacency, int[] indegree,
                                List<Integer> queue, List<Integer> order, String note) {
        List<Scene.Vertex> vertices = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            double angle = 2 * Math.PI * i / n - Math.PI / 2;
            vertices.add(new Scene.Vertex(String.valueOf(i), String.valueOf(i),
                    0.5 + 0.36 * Math.cos(angle), 0.5 + 0.36 * Math.sin(angle),
                    "in=" + indegree[i]));
        }
        List<Scene.Edge> edges = new ArrayList<>();
        for (int from = 0; from < n; from++) {
            for (int to : adjacency.get(from)) {
                edges.add(new Scene.Edge(String.valueOf(from), String.valueOf(to), "", true,
                        order.contains(from)));
            }
        }
        Set<String> active = new LinkedHashSet<>();
        for (int node : queue) {
            active.add(String.valueOf(node));
        }
        Set<String> visited = new LinkedHashSet<>();
        for (int node : order) {
            visited.add(String.valueOf(node));
        }
        Scene.Graph graph = new Scene.Graph(vertices, edges, active, visited, note);

        List<List<String>> degrees = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            degrees.add(List.of(String.valueOf(i), String.valueOf(indegree[i])));
        }
        Scene.Table indegreeTable = new Scene.Table(List.of("вершина", "indegree"), degrees,
                Set.of(), "входящие степени");
        List<String> queueLabels = queue.stream().map(String::valueOf).toList();
        Scene.StackQueue queueScene = new Scene.StackQueue(List.of(), queueLabels, null,
                queueLabels.isEmpty() ? null : 0, "", "Очередь готовых", "");
        List<List<String>> orderRows = new ArrayList<>();
        for (int i = 0; i < order.size(); i++) {
            orderRows.add(List.of(String.valueOf(i), String.valueOf(order.get(i))));
        }
        Scene.Table orderTable = new Scene.Table(List.of("шаг", "вершина"), orderRows, Set.of(),
                "порядок выполнения");
        return new Scene.Composite(List.of(graph, indegreeTable, queueScene, orderTable), "");
    }

    @Override
    public String id() {
        return "topological-sort";
    }

    @Override
    public String title() {
        return "Topological Sort (Kahn)";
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
        return "Топологический порядок через входящие степени: вершины без зависимостей готовы к "
                + "выполнению, после обработки их рёбра уменьшают indegree соседей.";
    }

    @Override
    public String inputHint() {
        return "n; рёбра u→v — например: 6; 5,2; 5,0; 4,0; 4,1; 2,3; 3,1";
    }

    @Override
    public String defaultInput() {
        return "6; 5,2; 5,0; 4,0; 4,1; 2,3; 3,1";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(V + E) время, O(V + E) память.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        String[] parts = Inputs.parts(input, 1);
        int n = Inputs.integer(parts[0]);
        if (n <= 0 || n > 12) {
            throw new VisualizerInputException("n должно быть от 1 до 12");
        }
        List<int[]> edges = new ArrayList<>();
        for (int i = 1; i < parts.length; i++) {
            int[] pair = Inputs.ints(parts[i]);
            if (pair.length != 2) {
                throw new VisualizerInputException("Ребро должно быть парой u,v: " + parts[i]);
            }
            if (pair[0] < 0 || pair[0] >= n || pair[1] < 0 || pair[1] >= n) {
                throw new VisualizerInputException("Вершина вне диапазона 0.." + (n - 1));
            }
            edges.add(pair);
        }

        List<List<Integer>> adjacency = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            adjacency.add(new ArrayList<>());
        }
        int[] indegree = new int[n];
        for (int[] edge : edges) {
            adjacency.get(edge[0]).add(edge[1]);
            indegree[edge[1]]++;
        }

        TraceBuilder<Scene> trace = new TraceBuilder<>();
        trace.line(4).vars(indegreeVars(indegree))
                .add(render(n, adjacency, indegree, List.of(), List.of(), "граф зависимостей"),
                        "Построение графа",
                        "Рёбра направлены от зависимости к зависимому. indegree — сколько "
                                + "предшественников ещё не выполнено.");

        Deque<Integer> queue = new ArrayDeque<>();
        for (int i = 0; i < n; i++) {
            if (indegree[i] == 0) {
                queue.add(i);
            }
        }
        List<Integer> order = new ArrayList<>();
        trace.line(8).var("ready", queue.toString())
                .add(render(n, adjacency, indegree, List.copyOf(queue), List.copyOf(order),
                                "готовы вершины без зависимостей"),
                        "Готовые вершины",
                        "Indegree 0 — можно выполнять: " + queue + ".");

        while (!queue.isEmpty()) {
            int node = queue.poll();
            order.add(node);
            trace.line(11).var("взяли", node).var("order", order.toString())
                    .add(render(n, adjacency, indegree, List.copyOf(queue), List.copyOf(order),
                                    "обрабатываем " + node),
                            "Обработка вершины",
                            "Берём " + node + " из очереди и добавляем в порядок: " + order + ".");
            for (int next : adjacency.get(node)) {
                indegree[next]--;
                trace.line(13).var("next", next).var("indegree[next]", indegree[next])
                        .add(render(n, adjacency, indegree, List.copyOf(queue), List.copyOf(order),
                                        node + " → " + next + ", indegree " + indegree[next]),
                                "Уменьшение indegree",
                                "Зависимость " + node + " выполнена — у " + next + " осталось "
                                        + indegree[next] + " предшественник(ов).");
                if (indegree[next] == 0) {
                    queue.add(next);
                    trace.line(13).var("ready", queue.toString())
                            .add(render(n, adjacency, indegree, List.copyOf(queue), List.copyOf(order),
                                            next + " стала готова"),
                                    "Вершина готова",
                                    "Indegree " + next + " стал 0 — добавляем в очередь: " + queue + ".");
                }
            }
        }

        if (order.size() < n) {
            List<Integer> remaining = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                if (!order.contains(i)) {
                    remaining.add(i);
                }
            }
            trace.line(16).var("осталось", remaining.toString())
                    .add(render(n, adjacency, indegree, List.of(), order, "обнаружен цикл"),
                            "Цикл",
                            "Обработано " + order.size() + " из " + n + " вершин. Оставшиеся " + remaining
                                    + " образуют цикл — топологический порядок невозможен.");
        } else {
            trace.line(16).var("порядок", order.toString())
                    .add(render(n, adjacency, indegree, List.of(), order, "готово"),
                            "Ответ", "Топологический порядок: " + order + ".");
        }
        return trace.build();
    }
}
