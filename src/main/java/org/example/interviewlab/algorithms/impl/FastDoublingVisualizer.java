package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Inputs;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;

import java.util.ArrayList;
import java.util.List;

/**
 * Fibonacci via fast doubling, processing the bits of n from the most significant one.
 */
public final class FastDoublingVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            long fib(int n) {
                long a = 0, b = 1;          // F(0), F(1)
                for (int bit = 31 - Integer.numberOfLeadingZeros(n); bit >= 0; bit--) {
                    long c = a * (2 * b - a);   // F(2k)
                    long d = a * a + b * b;     // F(2k + 1)
                    if (((n >> bit) & 1) == 0) {
                        a = c; b = d;
                    } else {
                        a = d; b = c + d;
                    }
                }
                return a;
            }""";

    private static Scene table(List<String[]> rows, String note) {
        List<List<String>> data = new ArrayList<>();
        for (String[] row : rows) {
            data.add(List.of(row));
        }
        return new Scene.Composite(List.of(
                new Scene.Table(List.of("bit", "b", "a", "b", "F(k)"), data, java.util.Set.of(), note),
                new Scene.Text("Инвариант: a = F(k), b = F(k+1) для префикса битов n", "")), "");
    }

    @Override
    public String id() {
        return "fast-doubling";
    }

    @Override
    public String title() {
        return "Fibonacci: Fast Doubling";
    }

    @Override
    public String category() {
        return "Mathematics";
    }

    @Override
    public int level() {
        return 3;
    }

    @Override
    public String summary() {
        return "Идём по битам n от старшего: из пары (F(k), F(k+1)) получаем F(2k) и F(2k+1) "
                + "за O(1). Итого O(log n) вместо O(n).";
    }

    @Override
    public String inputHint() {
        return "n (0..90) — например: 10";
    }

    @Override
    public String defaultInput() {
        return "10";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(log n) умножений, O(1) памяти.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        int n = Inputs.integer(input);
        if (n < 0 || n > 90) {
            throw new VisualizerInputException("n должно быть в диапазоне 0..90 (long)");
        }
        long a = 0;
        long b = 1;
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"старт", "0", "0", "1", "—"});
        trace.line(2).var("n", n).var("F(0)", a).var("F(1)", b)
                .add(table(rows, "старт: (F(0), F(1))"),
                        "Инициализация", "Пара (a, b) = (F(0), F(1)) = (0, 1).");
        if (n == 0) {
            trace.line(14).var("результат", a)
                    .add(table(rows, "F(0) = 0"), "Ответ", "F(0) = 0.");
            return trace.build();
        }
        int highest = 31 - Integer.numberOfLeadingZeros(n);
        for (int bit = highest; bit >= 0; bit--) {
            long c = a * (2 * b - a);
            long d = a * a + b * b;
            boolean one = ((n >> bit) & 1) == 1;
            trace.line(4).var("bit", (n >> bit) & 1).var("k", "?")
                    .var("F(2k)", c).var("F(2k+1)", d)
                    .add(table(rows, "бит " + ((n >> bit) & 1) + ": F(2k)=" + c + ", F(2k+1)=" + d),
                            "Удвоение",
                            "Из пары (" + a + ", " + b + ") получаем (" + c + ", " + d + ").");
            if (!one) {
                a = c;
                b = d;
            } else {
                a = d;
                b = c + d;
            }
            rows.add(new String[]{String.valueOf(bit), String.valueOf((n >> bit) & 1),
                    String.valueOf(a), String.valueOf(b), String.valueOf(a)});
            trace.line(7).var("a", a).var("b", b)
                    .add(table(rows, "после бита " + bit + ": F(k)=" + a + ", F(k+1)=" + b),
                            "Переход",
                            one ? "Бит 1: (a, b) = (F(2k+1), F(2k)+F(2k+1))."
                                    : "Бит 0: (a, b) = (F(2k), F(2k+1)).");
        }
        trace.line(14).var("результат", a)
                .add(table(rows, "F(" + n + ") = " + a),
                        "Ответ", "F(" + n + ") = " + a + ".");
        return trace.build();
    }
}
