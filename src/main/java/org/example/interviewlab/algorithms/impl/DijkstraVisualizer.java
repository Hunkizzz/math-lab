package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Inputs;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;

import java.util.*;

/**
 * Dijkstra with a priority queue, showing tentative distances and relaxations.
 */
public final class DijkstraVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            int[] dijkstra(int n, int[][] edges, int source) {
                List<int[]>[] adj = new List[n];
                for (int i = 0; i < n; i++) adj[i] = new ArrayList<>();
                for (int[] e : edges) adj[e[0]].add(new int[]{e[1], e[2]});
                int[] dist = new int[n];
                Arrays.fill(dist, INF);
                dist[source] = 0;
                PriorityQueue<int[]> pq = new PriorityQueue<>(Comparator.comparingInt(a -> a[0]));
                pq.add(new int[]{0, source});
                while (!pq.isEmpty()) {
                    int[] top = pq.poll();
                    int d = top[0], u = top[1];
                    if (d > dist[u]) continue;
                    for (int[] edge : adj[u]) {
                        int v = edge[0], w = edge[1];
                        if (dist[u] + w < dist[v]) {
                            dist[v] = dist[u] + w;
                            pq.add(new int[]{dist[v], v});
                        }
                    }
                }
                return dist;
            }""";

    private static final int INF = Integer.MAX_VALUE / 2;

    private static String distString(int[] dist) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < dist.length; i++) {
            if (i > 0) {
                builder.append(", ");
            }
            builder.append(dist[i] == INF ? "∞" : dist[i]);
        }
        return builder.toString();
    }

    private static Scene render(int n, List<List<int[]>> adjacency, int[] dist, boolean[] done,
                                List<Integer> activeNodes, String note) {
        List<Scene.Vertex> vertices = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            double angle = 2 * Math.PI * i / n - Math.PI / 2;
            vertices.add(new Scene.Vertex(String.valueOf(i), String.valueOf(i),
                    0.5 + 0.36 * Math.cos(angle), 0.5 + 0.36 * Math.sin(angle),
                    dist[i] == INF ? "∞" : String.valueOf(dist[i])));
        }
        List<Scene.Edge> edges = new ArrayList<>();
        for (int from = 0; from < n; from++) {
            for (int[] edge : adjacency.get(from)) {
                edges.add(new Scene.Edge(String.valueOf(from), String.valueOf(edge[0]),
                        String.valueOf(edge[1]), true, activeNodes.contains(from)));
            }
        }
        Set<String> active = new LinkedHashSet<>();
        for (int node : activeNodes) {
            active.add(String.valueOf(node));
        }
        Set<String> visited = new LinkedHashSet<>();
        for (int i = 0; i < n; i++) {
            if (done[i]) {
                visited.add(String.valueOf(i));
            }
        }
        Scene.Graph graph = new Scene.Graph(vertices, edges, active, visited, note);
        List<List<String>> rows = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            rows.add(List.of(String.valueOf(i), dist[i] == INF ? "∞" : String.valueOf(dist[i]),
                    done[i] ? "да" : "нет"));
        }
        Scene.Table table = new Scene.Table(List.of("вершина", "dist", "final"), rows,
                activeNodes.stream().map(node -> node).collect(java.util.stream.Collectors.toSet()),
                "tentative-расстояния");
        return new Scene.Composite(List.of(graph, table), "");
    }

    @Override
    public String id() {
        return "dijkstra";
    }

    @Override
    public String title() {
        return "Dijkstra: кратчайшие пути";
    }

    @Override
    public String category() {
        return "Graphs";
    }

    @Override
    public int level() {
        return 3;
    }

    @Override
    public String summary() {
        return "Жадный выбор ближайшей необработанной вершины и релаксация её рёбер. "
                + "Видно, как обновляются tentative-расстояния и почему отрицательные веса ломают алгоритм.";
    }

    @Override
    public String inputHint() {
        return "n; source; рёбра u,v,w — например: 5; 0; 0,1,4; 0,2,1; 2,1,2; 1,3,1; 3,4,3";
    }

    @Override
    public String defaultInput() {
        return "5; 0; 0,1,4; 0,2,1; 2,1,2; 1,3,1; 3,4,3";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O((V + E) log V) с бинарной кучей; не работает с отрицательными весами.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        String[] parts = Inputs.parts(input, 2);
        int n = Inputs.integer(parts[0]);
        int source = Inputs.integer(parts[1]);
        if (n <= 0 || n > 10) {
            throw new VisualizerInputException("n должно быть от 1 до 10");
        }
        if (source < 0 || source >= n) {
            throw new VisualizerInputException("source вне диапазона 0.." + (n - 1));
        }
        List<List<int[]>> adjacency = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            adjacency.add(new ArrayList<>());
        }
        for (int i = 2; i < parts.length; i++) {
            int[] edge = Inputs.ints(parts[i]);
            if (edge.length != 3) {
                throw new VisualizerInputException("Ребро должно быть u,v,w: " + parts[i]);
            }
            if (edge[2] < 0) {
                throw new VisualizerInputException("Dijkstra не поддерживает отрицательные веса");
            }
            adjacency.get(edge[0]).add(new int[]{edge[1], edge[2]});
        }

        int[] dist = new int[n];
        java.util.Arrays.fill(dist, INF);
        dist[source] = 0;
        boolean[] done = new boolean[n];
        PriorityQueue<int[]> queue = new PriorityQueue<>(Comparator.comparingInt(a -> a[0]));
        queue.add(new int[]{0, source});

        TraceBuilder<Scene> trace = new TraceBuilder<>();
        trace.line(3).var("source", source).var("dist", distString(dist))
                .add(render(n, adjacency, dist, done, List.of(), "старт из " + source),
                        "Инициализация",
                        "Расстояние до источника 0, до остальных — бесконечность.");

        while (!queue.isEmpty()) {
            int[] top = queue.poll();
            int distance = top[0];
            int node = top[1];
            if (distance > dist[node]) {
                trace.line(10).var("устарело", "(" + node + ", " + distance + ")")
                        .add(render(n, adjacency, dist, done, List.of(), "пропускаем устаревшую запись"),
                                "Устаревшая запись",
                                "В очереди лежит устаревшее расстояние " + distance + " до " + node
                                        + ", актуальное — " + dist[node] + ". Пропускаем.");
                continue;
            }
            if (done[node]) {
                continue;
            }
            done[node] = true;
            trace.line(9).var("вершина", node).var("dist", dist[node])
                    .add(render(n, adjacency, dist, done, List.of(), "фиксируем " + node),
                            "Извлечение минимума",
                            "Ближайшая необработанная вершина — " + node + " с расстоянием "
                                    + dist[node] + ". Её расстояние окончательное.");
            for (int[] edge : adjacency.get(node)) {
                int next = edge[0];
                int weight = edge[1];
                int candidate = dist[node] + weight;
                trace.line(13).var("ребро", node + " → " + next + " (" + weight + ")")
                        .var("кандидат", candidate).var("dist[next]", dist[next])
                        .add(render(n, adjacency, dist, done, List.of(node, next),
                                        "релаксация " + node + " → " + next),
                                "Релаксация",
                                "Через " + node + " до " + next + " можно добраться за " + candidate
                                        + "; текущее расстояние " + (dist[next] == INF ? "∞" : dist[next]) + ".");
                if (candidate < dist[next]) {
                    dist[next] = candidate;
                    queue.add(new int[]{candidate, next});
                    trace.line(15).var("dist", distString(dist)).var("в очередь", next)
                            .add(render(n, adjacency, dist, done, List.of(next),
                                            "dist[" + next + "] = " + candidate),
                                    "Обновление",
                                    "Расстояние до " + next + " улучшено до " + candidate
                                            + " — вершина добавлена в очередь.");
                }
            }
        }
        trace.line(22).var("dist", distString(dist))
                .add(render(n, adjacency, dist, done, List.of(), "готово"),
                        "Ответ", "Кратчайшие расстояния от " + source + ": " + distString(dist) + ".");
        return trace.build();
    }
}
