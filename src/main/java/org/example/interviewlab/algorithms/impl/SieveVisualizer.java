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
 * Sieve of Eratosthenes: strike out multiples for every prime up to sqrt(n).
 */
public final class SieveVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            int countPrimes(int n) {
                boolean[] composite = new boolean[n];
                int count = 0;
                for (int p = 2; p < n; p++) {
                    if (!composite[p]) {
                        count++;
                        for (long m = (long) p * p; m < n; m += p) composite[(int) m] = true;
                    }
                }
                return count;
            }""";

    private static Scene render(int[] values, Set<Integer> active, Set<Integer> muted, String note) {
        Set<Integer> activeCopy = new LinkedHashSet<>(active);
        Set<Integer> mutedCopy = new LinkedHashSet<>(muted);
        int primes = 0;
        for (int i = 2; i < values.length; i++) {
            if (!mutedCopy.contains(i)) {
                primes++;
            }
        }
        Scene.Array array = new Scene.Array(values, null, List.of(), activeCopy, Set.of(), mutedCopy,
                List.of(), note);
        return new Scene.Composite(List.of(array,
                new Scene.Text("простых найдено: " + primes, "")), "");
    }

    @Override
    public String id() {
        return "sieve";
    }

    @Override
    public String title() {
        return "Sieve of Eratosthenes";
    }

    @Override
    public String category() {
        return "Mathematics";
    }

    @Override
    public int level() {
        return 2;
    }

    @Override
    public String summary() {
        return "Для каждого простого p вычёркиваются числа p², p²+p, ... Меньшие кратные уже вычеркнуты "
                + "меньшими простыми, поэтому старт с p² — ключевая оптимизация.";
    }

    @Override
    public String inputHint() {
        return "верхняя граница n (2..120) — например: 30";
    }

    @Override
    public String defaultInput() {
        return "30";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(n log log n) время, O(n) память.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        int n = Inputs.integer(input);
        if (n < 2 || n > 120) {
            throw new VisualizerInputException("n должно быть в диапазоне 2..120");
        }
        boolean[] composite = new boolean[n];
        int[] values = new int[n];
        for (int i = 0; i < n; i++) {
            values[i] = i;
        }
        Set<Integer> muted = new LinkedHashSet<>();
        List<Integer> primes = new ArrayList<>();
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        trace.line(2).var("n", n)
                .add(render(values, Set.of(), muted, "старт: все числа считаются простыми"),
                        "Инициализация",
                        "Массив composite[0.." + (n - 1) + "]. 0 и 1 не являются простыми — "
                                + "обработаем их отдельно.");
        muted.add(0);
        muted.add(1);
        for (int p = 2; p < n; p++) {
            if (composite[p]) {
                continue;
            }
            primes.add(p);
            trace.line(5).var("p", p).var("простых", primes.size())
                    .add(render(values, Set.of(p), muted, "p = " + p + " — простое"),
                            "Новое простое",
                            p + " не вычеркнуто, значит простое. Вычёркиваем его кратные, начиная с "
                                    + (p * p) + ".");
            List<Integer> struck = new ArrayList<>();
            for (long m = (long) p * p; m < n; m += p) {
                composite[(int) m] = true;
                muted.add((int) m);
                struck.add((int) m);
            }
            trace.line(7).var("вычеркнуто", struck.toString())
                    .add(render(values, Set.of(p), muted,
                                    struck.isEmpty() ? "кратных в диапазоне нет" : "вычеркнуты " + struck),
                            "Вычёркивание",
                            struck.isEmpty() ? "p² ≥ n — вычёркивать нечего."
                                    : "Кратные " + p + " начиная с " + (p * p) + ": " + struck + ".");
        }
        List<Integer> remaining = new ArrayList<>();
        for (int i = 2; i < n; i++) {
            if (!composite[i]) {
                remaining.add(i);
            }
        }
        trace.line(10).var("простые", remaining.toString()).var("количество", remaining.size())
                .add(render(values, new LinkedHashSet<>(remaining), muted, "простые числа до " + n),
                        "Ответ", "Простые числа < " + n + ": " + remaining + " (всего " + remaining.size() + ").");
        return trace.build();
    }
}
