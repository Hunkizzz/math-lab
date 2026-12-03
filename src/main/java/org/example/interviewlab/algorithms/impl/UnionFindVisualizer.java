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
 * Union-Find with path compression and union by size, showing the parent array.
 */
public final class UnionFindVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            int find(int[] parent, int x) {
                while (parent[x] != x) {
                    parent[x] = parent[parent[x]]; // path halving
                    x = parent[x];
                }
                return x;
            }
            
            boolean union(int[] parent, int[] size, int a, int b) {
                int rootA = find(parent, a);
                int rootB = find(parent, b);
                if (rootA == rootB) return false;
                if (size[rootA] < size[rootB]) { int t = rootA; rootA = rootB; rootB = t; }
                parent[rootB] = rootA;
                size[rootA] += size[rootB];
                return true;
            }""";

    /**
     * Iterative find with path halving; mutates parent like the shown code.
     */
    private static int find(int[] parent, int x) {
        while (parent[x] != x) {
            parent[x] = parent[parent[x]];
            x = parent[x];
        }
        return x;
    }

    private static Scene render(int[] parent, Set<Integer> roots, Set<Integer> active, int components,
                                String note) {
        Set<Integer> rootSet = new LinkedHashSet<>(roots);
        Set<Integer> activeSet = new LinkedHashSet<>(active);
        List<Scene.Pointer> pointers = new ArrayList<>();
        if (!roots.isEmpty()) {
            int first = roots.iterator().next();
            pointers.add(org.example.interviewlab.visualization.Scenes.ptr("root", first));
        }
        Scene.Array array = new Scene.Array(parent, null, pointers, activeSet, rootSet, Set.of(),
                List.of(), note + " · components = " + components);
        List<List<String>> rows = new ArrayList<>();
        for (int i = 0; i < parent.length; i++) {
            rows.add(List.of(String.valueOf(i), String.valueOf(parent[i])));
        }
        Scene.Table table = new Scene.Table(List.of("узел", "parent"), rows, activeSet,
                "фактические parent-ссылки");
        return new Scene.Composite(List.of(array, table), "");
    }

    @Override
    public String id() {
        return "union-find";
    }

    @Override
    public String title() {
        return "Union-Find: компоненты связности";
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
        return "parent[i] указывает на представителя компоненты. Сжатие путей и объединение по "
                + "размеру дают почти константную амортизированную стоимость операций.";
    }

    @Override
    public String inputHint() {
        return "n; рёбра u,v — например: 6; 0,1; 1,2; 3,4; 4,5";
    }

    @Override
    public String defaultInput() {
        return "6; 0,1; 1,2; 3,4; 4,5";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(α(n)) амортизированно на операцию (α — обратная функция Аккермана), O(n) памяти.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        String[] parts = Inputs.parts(input, 1);
        int n = Inputs.integer(parts[0]);
        if (n <= 0 || n > 16) {
            throw new VisualizerInputException("n должно быть от 1 до 16");
        }
        int[] parent = new int[n];
        int[] size = new int[n];
        for (int i = 0; i < n; i++) {
            parent[i] = i;
            size[i] = 1;
        }
        int components = n;

        TraceBuilder<Scene> trace = new TraceBuilder<>();
        trace.line(1).var("components", components)
                .add(render(parent, Set.of(), Set.of(), components, "каждый узел — своя компонента"),
                        "Инициализация",
                        "parent[i] = i: " + n + " отдельных компонент, слияний пока нет.");

        for (int i = 1; i < parts.length; i++) {
            int[] edge = Inputs.ints(parts[i]);
            if (edge.length != 2) {
                throw new VisualizerInputException("Ребро должно быть парой u,v: " + parts[i]);
            }
            int a = edge[0];
            int b = edge[1];
            if (a < 0 || a >= n || b < 0 || b >= n) {
                throw new VisualizerInputException("Вершина вне диапазона 0.." + (n - 1));
            }
            trace.line(2).var("ребро", "(" + a + ", " + b + ")")
                    .add(render(parent, Set.of(a, b), Set.of(), components, "ребро " + a + "—" + b),
                            "Новое ребро",
                            "Проверяем, лежат ли " + a + " и " + b + " уже в одной компоненте.");
            int rootA = find(parent, a);
            int rootB = find(parent, b);
            trace.line(3).var("root(" + a + ")", rootA).var("root(" + b + ")", rootB)
                    .add(render(parent, Set.of(rootA, rootB), Set.of(a, b), components,
                                    "корни: " + rootA + " и " + rootB),
                            "Поиск корней",
                            "find(" + a + ") = " + rootA + ", find(" + b + ") = " + rootB + ".");
            if (rootA == rootB) {
                trace.line(4).var("результат", "уже связаны")
                        .add(render(parent, Set.of(rootA), Set.of(a, b), components,
                                        "ребро внутри компоненты"),
                                "Цикл",
                                "Корни совпадают — " + a + " и " + b + " уже связаны. Добавление ребра "
                                        + "создало бы цикл; компоненты не меняются.");
                continue;
            }
            if (size[rootA] < size[rootB]) {
                int tmp = rootA;
                rootA = rootB;
                rootB = tmp;
            }
            parent[rootB] = rootA;
            size[rootA] += size[rootB];
            components--;
            trace.line(8).var("parent[" + rootB + "]", rootA).var("components", components)
                    .add(render(parent, Set.of(rootA), Set.of(rootB), components,
                                    "объединили: " + rootB + " → " + rootA),
                            "Union",
                            "Меньшее дерево (" + rootB + ") присоединено к большему (" + rootA
                                    + "). Компонент стало " + components + ".");
        }
        trace.line(10).var("components", components)
                .add(render(parent, Set.of(), Set.of(), components, "итог"),
                        "Ответ", "Количество компонент связности: " + components + ".");
        return trace.build();
    }
}
