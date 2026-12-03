package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Inputs;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;

import java.util.ArrayList;
import java.util.List;

/**
 * Prime factorization by trial division up to the square root of the remainder.
 */
public final class FactorizationVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            int[] factorize(int n) {
                List<Integer> factors = new ArrayList<>();
                for (int p = 2; (long) p * p <= n; p += (p == 2 ? 1 : 2)) {
                    while (n % p == 0) {
                        factors.add(p);
                        n /= p;
                    }
                }
                if (n > 1) factors.add(n);
                return factors.stream().mapToInt(Integer::intValue).toArray();
            }""";

    private static Scene render(List<Integer> factors, int remaining, String note) {
        List<List<String>> rows = new ArrayList<>();
        for (int factor : factors) {
            rows.add(List.of(String.valueOf(factor)));
        }
        if (rows.isEmpty()) {
            rows.add(List.of("—"));
        }
        Scene.Table table = new Scene.Table(List.of("множитель"), rows, java.util.Set.of(), note);
        Scene.Table state = new Scene.Table(List.of("остаток"), List.of(List.of(String.valueOf(remaining))),
                java.util.Set.of(), "");
        return new Scene.Composite(List.of(table, state), "");
    }

    @Override
    public String id() {
        return "factorization";
    }

    @Override
    public String title() {
        return "Prime Factorization";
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
        return "Делим на 2, затем на нечётные числа до корня из остатка. Если после цикла остаток > 1, "
                + "он сам является простым множителем.";
    }

    @Override
    public String inputHint() {
        return "целое число (2..100000) — например: 360";
    }

    @Override
    public String defaultInput() {
        return "360";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(√n) в худшем случае (n простое), O(log n) множителей.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        int n = Inputs.integer(input);
        if (n < 2 || n > 100_000) {
            throw new VisualizerInputException("n должно быть в диапазоне 2..100000");
        }
        int remaining = n;
        List<Integer> factors = new ArrayList<>();
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        trace.line(2).var("n", n)
                .add(render(factors, remaining, "старт"),
                        "Инициализация", "Раскладываем " + n + " на простые множители.");
        for (int p = 2; (long) p * p <= remaining; p += (p == 2 ? 1 : 2)) {
            while (remaining % p == 0) {
                factors.add(p);
                remaining /= p;
                trace.line(5).var("делитель", p).var("остаток", remaining)
                        .counter("множителей", factors.size())
                        .add(render(factors, remaining, "делим на " + p),
                                "Найден множитель",
                                "Остаток делится на " + p + " нацело: добавляем множитель, остаток = "
                                        + remaining + ".");
            }
            if ((long) p * p > remaining) {
                break;
            }
        }
        if (remaining > 1) {
            factors.add(remaining);
            trace.line(8).var("остаток", remaining)
                    .add(render(factors, 1, "последний множитель " + remaining),
                            "Последний множитель",
                            "Остаток " + remaining + " больше 1 и не делится на меньшие простые — "
                                    + "он сам простой.");
            remaining = 1;
        }
        trace.line(10).var("множители", factors.toString())
                .add(render(factors, 1, "готово"),
                        "Ответ", n + " = " + factors.stream().map(String::valueOf)
                                .reduce((a, b) -> a + " × " + b).orElse("1") + ".");
        return trace.build();
    }
}
