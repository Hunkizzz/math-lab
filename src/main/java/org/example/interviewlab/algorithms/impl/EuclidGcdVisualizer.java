package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Inputs;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;

import java.util.ArrayList;
import java.util.List;

/**
 * Euclid's algorithm: every division with quotient and remainder is a step.
 */
public final class EuclidGcdVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            long gcd(int a, int b) {
                while (b != 0) {
                    int r = a % b;
                    a = b;
                    b = r;
                }
                return a;
            }""";

    private static Scene table(List<String[]> rows, String note) {
        List<List<String>> data = new ArrayList<>();
        for (String[] row : rows) {
            data.add(List.of(row));
        }
        return new Scene.Composite(List.of(
                new Scene.Table(List.of("шаг", "a", "b", "a/b", "a mod b"), data,
                        java.util.Set.of(), note),
                new Scene.Text("Инвариант: gcd(a, b) = gcd(b, a mod b)", "")), "");
    }

    @Override
    public String id() {
        return "euclid-gcd";
    }

    @Override
    public String title() {
        return "Euclid: НОД";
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
        return "НОД не меняется при замене (a, b) на (b, a mod b). Каждая строка таблицы — один шаг "
                + "деления с остатком, последний ненулевой остаток и есть НОД.";
    }

    @Override
    public String inputHint() {
        return "два целых числа — например: 48, 18";
    }

    @Override
    public String defaultInput() {
        return "48, 18";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(log min(a, b)) делений; на практике число шагов ограничено числами Фибоначчи.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        int[] values = Inputs.ints(input);
        if (values.length != 2) {
            throw new VisualizerInputException("Нужны два числа: a, b");
        }
        int a = Math.abs(values[0]);
        int b = Math.abs(values[1]);
        if (a == 0 && b == 0) {
            throw new VisualizerInputException("gcd(0, 0) не определён");
        }
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"—", String.valueOf(a), String.valueOf(b), "—", "—"});
        trace.line(1).var("a", a).var("b", b)
                .add(table(rows, "старт"),
                        "Инициализация", "Ищем НОД(" + a + ", " + b + ").");
        int step = 1;
        while (b != 0) {
            int q = a / b;
            int r = a % b;
            rows.add(new String[]{String.valueOf(step), String.valueOf(a), String.valueOf(b),
                    String.valueOf(q), String.valueOf(r)});
            trace.line(3).var("a", a).var("b", b).var("q", q).var("r", r)
                    .counter("делений", step)
                    .add(table(rows, "a = " + a + ", b = " + b + ", остаток " + r),
                            "Деление с остатком",
                            a + " = " + q + "·" + b + " + " + r
                                    + ". Заменяем пару на (" + b + ", " + r + ").");
            a = b;
            b = r;
            step++;
        }
        rows.add(new String[]{"—", String.valueOf(a), "0", "—", "—"});
        trace.line(4).var("gcd", a)
                .add(table(rows, "НОД = " + a),
                        "Ответ",
                        "Последний ненулевой остаток — " + a + ". Это наибольший общий делитель, "
                                + "потому что множество общих делителей пары не меняется на каждом шаге.");
        return trace.build();
    }
}
