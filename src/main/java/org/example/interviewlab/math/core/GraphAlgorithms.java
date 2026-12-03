package org.example.interviewlab.math.core;

import java.util.*;

/**
 * Graph algorithms over an adjacency matrix; weights must be non-negative for Dijkstra.
 */
public final class GraphAlgorithms {

    private GraphAlgorithms() {
    }

    public static List<Integer> bfs(double[][] adjacency, int start) {
        validate(adjacency, start);
        boolean[] visited = new boolean[adjacency.length];
        List<Integer> order = new ArrayList<>();
        Deque<Integer> queue = new ArrayDeque<>();
        visited[start] = true;
        queue.add(start);
        while (!queue.isEmpty()) {
            int vertex = queue.poll();
            order.add(vertex);
            for (int next = 0; next < adjacency.length; next++) {
                if (adjacency[vertex][next] > 0 && !visited[next]) {
                    visited[next] = true;
                    queue.add(next);
                }
            }
        }
        return order;
    }

    public static List<Integer> dfs(double[][] adjacency, int start) {
        validate(adjacency, start);
        boolean[] visited = new boolean[adjacency.length];
        List<Integer> order = new ArrayList<>();
        dfs(adjacency, start, visited, order);
        return order;
    }

    private static void dfs(double[][] adjacency, int vertex, boolean[] visited, List<Integer> order) {
        visited[vertex] = true;
        order.add(vertex);
        for (int next = 0; next < adjacency.length; next++) {
            if (adjacency[vertex][next] > 0 && !visited[next]) {
                dfs(adjacency, next, visited, order);
            }
        }
    }

    public static List<List<Integer>> components(double[][] adjacency) {
        int n = adjacency.length;
        boolean[] visited = new boolean[n];
        List<List<Integer>> result = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            if (!visited[i]) {
                List<Integer> component = new ArrayList<>();
                Deque<Integer> stack = new ArrayDeque<>();
                stack.push(i);
                while (!stack.isEmpty()) {
                    int vertex = stack.pop();
                    if (visited[vertex]) {
                        continue;
                    }
                    visited[vertex] = true;
                    component.add(vertex);
                    for (int next = n - 1; next >= 0; next--) {
                        if (adjacency[vertex][next] > 0 && !visited[next]) {
                            stack.push(next);
                        }
                    }
                }
                Collections.sort(component);
                result.add(component);
            }
        }
        return result;
    }

    public static DijkstraResult dijkstra(double[][] adjacency, int start) {
        validate(adjacency, start);
        int n = adjacency.length;
        double[] distance = new double[n];
        int[] previous = new int[n];
        boolean[] visited = new boolean[n];
        Arrays.fill(distance, Double.POSITIVE_INFINITY);
        Arrays.fill(previous, -1);
        distance[start] = 0;
        for (int iteration = 0; iteration < n; iteration++) {
            int vertex = -1;
            for (int i = 0; i < n; i++) {
                if (!visited[i] && (vertex == -1 || distance[i] < distance[vertex])) {
                    vertex = i;
                }
            }
            if (vertex == -1 || Double.isInfinite(distance[vertex])) {
                break;
            }
            visited[vertex] = true;
            for (int next = 0; next < n; next++) {
                double weight = adjacency[vertex][next];
                if (weight <= 0) {
                    continue;
                }
                double candidate = distance[vertex] + weight;
                if (candidate < distance[next] - 1e-12) {
                    distance[next] = candidate;
                    previous[next] = vertex;
                }
            }
        }
        return new DijkstraResult(distance, previous, start);
    }

    private static void validate(double[][] adjacency, int start) {
        if (adjacency == null || adjacency.length == 0) {
            throw new IllegalArgumentException("Пустой граф");
        }
        if (start < 0 || start >= adjacency.length) {
            throw new IllegalArgumentException("Неверная стартовая вершина");
        }
        for (double[] row : adjacency) {
            if (row.length != adjacency.length) {
                throw new IllegalArgumentException("Матрица смежности должна быть квадратной");
            }
            for (double weight : row) {
                if (weight < 0) {
                    throw new IllegalArgumentException("Для Дейкстры веса должны быть неотрицательны");
                }
            }
        }
    }

    /**
     * Kruskal's minimum spanning forest using union–find.
     */
    public static MstResult kruskal(double[][] adjacency) {
        validateGraph(adjacency);
        int n = adjacency.length;
        List<Edge> edges = new ArrayList<>();
        for (int r = 0; r < n; r++) {
            for (int c = r + 1; c < n; c++) {
                if (adjacency[r][c] > 0) {
                    edges.add(new Edge(r, c, adjacency[r][c]));
                }
            }
        }
        edges.sort(java.util.Comparator.comparingDouble(Edge::weight));
        int[] parent = new int[n];
        for (int i = 0; i < n; i++) {
            parent[i] = i;
        }
        List<Edge> chosen = new ArrayList<>();
        double total = 0;
        for (Edge edge : edges) {
            int a = find(parent, edge.from());
            int b = find(parent, edge.to());
            if (a != b) {
                parent[a] = b;
                chosen.add(edge);
                total += edge.weight();
                if (chosen.size() == n - 1) {
                    break;
                }
            }
        }
        return new MstResult(chosen, total, chosen.size() == n - 1);
    }

    /**
     * Prim's minimum spanning tree from a start vertex.
     */
    public static MstResult prim(double[][] adjacency, int start) {
        validate(adjacency, start);
        int n = adjacency.length;
        boolean[] used = new boolean[n];
        double[] best = new double[n];
        int[] parent = new int[n];
        Arrays.fill(best, Double.POSITIVE_INFINITY);
        Arrays.fill(parent, -1);
        best[start] = 0;
        List<Edge> edges = new ArrayList<>();
        double total = 0;
        for (int step = 0; step < n; step++) {
            int vertex = -1;
            for (int i = 0; i < n; i++) {
                if (!used[i] && (vertex == -1 || best[i] < best[vertex])) {
                    vertex = i;
                }
            }
            if (vertex == -1 || Double.isInfinite(best[vertex])) {
                break;
            }
            used[vertex] = true;
            if (parent[vertex] >= 0) {
                edges.add(new Edge(parent[vertex], vertex, adjacency[parent[vertex]][vertex]));
                total += adjacency[parent[vertex]][vertex];
            }
            for (int next = 0; next < n; next++) {
                double weight = adjacency[vertex][next];
                if (weight > 0 && !used[next] && weight < best[next]) {
                    best[next] = weight;
                    parent[next] = vertex;
                }
            }
        }
        boolean connected = true;
        for (boolean value : used) {
            connected &= value;
        }
        return new MstResult(edges, total, connected);
    }

    private static int find(int[] parent, int value) {
        int root = value;
        while (parent[root] != root) {
            root = parent[root];
        }
        while (parent[value] != value) {
            int next = parent[value];
            parent[value] = root;
            value = next;
        }
        return root;
    }

    /**
     * BFS two-colouring; returns the colour classes or an empty list for a non-bipartite graph.
     */
    public static List<List<Integer>> bipartition(double[][] adjacency) {
        validateGraph(adjacency);
        int n = adjacency.length;
        int[] colour = new int[n];
        Arrays.fill(colour, -1);
        List<List<Integer>> parts = List.of(new ArrayList<>(), new ArrayList<>());
        for (int start = 0; start < n; start++) {
            if (colour[start] != -1) {
                continue;
            }
            colour[start] = 0;
            Deque<Integer> queue = new ArrayDeque<>();
            queue.add(start);
            while (!queue.isEmpty()) {
                int vertex = queue.poll();
                parts.get(colour[vertex]).add(vertex);
                for (int next = 0; next < n; next++) {
                    if (adjacency[vertex][next] <= 0) {
                        continue;
                    }
                    if (colour[next] == -1) {
                        colour[next] = 1 - colour[vertex];
                        queue.add(next);
                    } else if (colour[next] == colour[vertex]) {
                        return List.of();
                    }
                }
            }
        }
        return parts;
    }

    public static EulerResult eulerian(double[][] adjacency) {
        validateGraph(adjacency);
        int n = adjacency.length;
        int odd = 0;
        for (int r = 0; r < n; r++) {
            int degree = 0;
            for (int c = 0; c < n; c++) {
                if (adjacency[r][c] > 0) {
                    degree++;
                }
            }
            if (degree % 2 != 0) {
                odd++;
            }
        }
        boolean connected = connectedIgnoringIsolated(adjacency);
        boolean circuit = connected && odd == 0;
        boolean path = connected && (odd == 0 || odd == 2);
        String note = !connected
                ? "Граф с рёбрами несвязен"
                : circuit ? "Все степени чётны: эйлеров цикл существует"
                : path ? "Ровно две нечётные степени: эйлеров путь существует"
                : "Нечётных степеней " + odd + ": эйлерова пути нет";
        return new EulerResult(path, circuit, odd, note);
    }

    private static boolean connectedIgnoringIsolated(double[][] adjacency) {
        int n = adjacency.length;
        int start = -1;
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                if (adjacency[i][j] > 0) {
                    start = i;
                    break;
                }
            }
            if (start >= 0) {
                break;
            }
        }
        if (start < 0) {
            return true;
        }
        boolean[] visited = new boolean[n];
        Deque<Integer> queue = new ArrayDeque<>();
        visited[start] = true;
        queue.add(start);
        while (!queue.isEmpty()) {
            int vertex = queue.poll();
            for (int next = 0; next < n; next++) {
                if (adjacency[vertex][next] > 0 && !visited[next]) {
                    visited[next] = true;
                    queue.add(next);
                }
            }
        }
        for (int i = 0; i < n; i++) {
            if (!visited[i] && degree(adjacency, i) > 0) {
                return false;
            }
        }
        return true;
    }

    private static int degree(double[][] adjacency, int vertex) {
        int degree = 0;
        for (int i = 0; i < adjacency.length; i++) {
            if (adjacency[vertex][i] > 0) {
                degree++;
            }
        }
        return degree;
    }

    /**
     * Maximum cardinality matching in a bipartite graph via Kuhn augmenting paths.
     */
    public static MatchingResult maximumMatching(double[][] adjacency) {
        List<List<Integer>> parts = bipartition(adjacency);
        if (parts.isEmpty()) {
            throw new IllegalArgumentException("Граф не двудольный: паросочетание Куна неприменимо");
        }
        List<Integer> left = parts.get(0);
        List<Integer> right = parts.get(1);
        int[] matchRight = new int[adjacency.length];
        Arrays.fill(matchRight, -1);
        int size = 0;
        for (int vertex : left) {
            boolean[] visited = new boolean[adjacency.length];
            if (tryKuhn(vertex, adjacency, visited, matchRight, right)) {
                size++;
            }
        }
        List<int[]> pairs = new ArrayList<>();
        for (int r : right) {
            if (matchRight[r] >= 0) {
                pairs.add(new int[]{matchRight[r], r});
            }
        }
        return new MatchingResult(pairs, size);
    }

    private static boolean tryKuhn(int vertex, double[][] adjacency, boolean[] visited,
                                   int[] matchRight, List<Integer> right) {
        for (int next : right) {
            if (adjacency[vertex][next] <= 0 || visited[next]) {
                continue;
            }
            visited[next] = true;
            if (matchRight[next] < 0
                    || tryKuhn(matchRight[next], adjacency, visited, matchRight, right)) {
                matchRight[next] = vertex;
                return true;
            }
        }
        return false;
    }

    private static void validateGraph(double[][] adjacency) {
        if (adjacency == null || adjacency.length == 0) {
            throw new IllegalArgumentException("Пустой граф");
        }
        for (double[] row : adjacency) {
            if (row.length != adjacency.length) {
                throw new IllegalArgumentException("Матрица смежности должна быть квадратной");
            }
        }
    }

    public record DijkstraResult(double[] distance, int[] previous, int start) {
        public List<Integer> pathTo(int target) {
            List<Integer> path = new ArrayList<>();
            if (target < 0 || target >= distance.length) {
                return path;
            }
            int current = target;
            while (current != -1) {
                path.add(0, current);
                current = previous[current];
            }
            return path.get(0) == start ? path : List.of();
        }
    }

    public record Edge(int from, int to, double weight) {
    }

    public record MstResult(List<Edge> edges, double totalWeight, boolean connected) {
    }

    public record EulerResult(boolean hasPath, boolean hasCircuit, int oddVertices, String note) {
    }

    public record MatchingResult(List<int[]> pairs, int size) {
    }
}
