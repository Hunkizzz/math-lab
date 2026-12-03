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
 * Fenwick tree (BIT): build by point updates, then a prefix-sum query walking i -= i & -i.
 */
public final class FenwickVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            void add(int[] bit, int index, int delta) {
                for (int i = index + 1; i < bit.length; i += i & -i) bit[i] += delta;
            }
            
            int prefixSum(int[] bit, int index) {
                int sum = 0;
                for (int i = index + 1; i > 0; i -= i & -i) sum += bit[i];
                return sum;
            }""";

    private static Scene render(int[] values, int[] bit, Set<Integer> active, String note) {
        Set<Integer> activeCopy = new LinkedHashSet<>(active);
        Scene.Array tree = new Scene.Array(bit, null, List.of(), activeCopy, Set.of(), Set.of(),
                List.of(), "BIT (1-based)");
        Scene.Array source = new Scene.Array(values, null, List.of(), Set.of(), Set.of(), Set.of(),
                List.of(), "исходный массив");
        List<List<String>> rows = new ArrayList<>();
        for (int i = 1; i < bit.length; i++) {
            rows.add(List.of(String.valueOf(i), String.valueOf(bit[i])));
        }
        Scene.Table table = new Scene.Table(List.of("i", "bit[i]"), rows, Set.of(), note);
        return new Scene.Composite(List.of(source, tree, table), "");
    }

    @Override
    public String id() {
        return "fenwick";
    }

    @Override
    public String title() {
        return "Fenwick Tree (BIT)";
    }

    @Override
    public String category() {
        return "Advanced Structures";
    }

    @Override
    public int level() {
        return 3;
    }

    @Override
    public String summary() {
        return "Дерево Фенвика хранит частичные суммы: обновление и префиксный запрос идут по индексам "
                + "i += i & -i и i -= i & -i, то есть за O(log n).";
    }

    @Override
    public String inputHint() {
        return "значения; индекс для префиксной суммы — например: 1,2,3,4,5; 3";
    }

    @Override
    public String defaultInput() {
        return "1,2,3,4,5; 3";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(log n) на update и prefix sum, O(n) памяти.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        String[] parts = Inputs.parts(input, 2);
        int[] values = Inputs.ints(parts[0]);
        int index = Inputs.integer(parts[1]);
        if (values.length == 0) {
            throw new VisualizerInputException("Нужен непустой массив");
        }
        if (index < 0 || index >= values.length) {
            throw new VisualizerInputException("Индекс должен быть в диапазоне 0.." + (values.length - 1));
        }
        int n = values.length;
        int[] bit = new int[n + 1];
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        trace.line(1).var("n", n)
                .add(render(values, bit, Set.of(), "старт: BIT заполнен нулями"),
                        "Инициализация",
                        "Дерево 1-based: bit[i] отвечает за диапазон длины i & -i.");
        for (int idx = 0; idx < n; idx++) {
            int delta = values[idx];
            Set<Integer> path = new LinkedHashSet<>();
            for (int i = idx + 1; i <= n; i += i & -i) {
                bit[i] += delta;
                path.add(i);
            }
            trace.line(3).var("добавляем", delta).var("из", idx)
                    .add(render(values, bit, path, "add(" + idx + ", " + delta + ")"),
                            "Обновление",
                            "Значение " + delta + " добавлено в bit[" + path + "].");
        }
        trace.add(render(values, bit, Set.of(), "построение завершено"),
                "Дерево построено", "BIT = " + java.util.Arrays.toString(bit) + ".");
        int sum = 0;
        Set<Integer> visited = new LinkedHashSet<>();
        for (int i = index + 1; i > 0; i -= i & -i) {
            sum += bit[i];
            visited.add(i);
            trace.line(7).var("i", i).var("bit[i]", bit[i]).var("sum", sum)
                    .add(render(values, bit, visited, "sum += bit[" + i + "] = " + sum),
                            "Префиксный запрос",
                            "Прибавляем bit[" + i + "] = " + bit[i] + ", переходим к i − (i & −i).");
        }
        trace.line(8).var("результат", sum)
                .add(render(values, bit, visited, "prefix(" + index + ") = " + sum),
                        "Ответ", "Сумма значений на [0.." + index + "] = " + sum + ".");
        return trace.build();
    }
}
