package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Inputs;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;

import java.util.ArrayList;
import java.util.List;

/**
 * Extended Euclid: coefficients x, y with a·x + b·y = gcd.
 */
public final class ExtendedEuclidVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            int[] extendedGcd(int a, int b) {
                int oldR = a, r = b;
                int oldX = 1, x = 0;
                int oldY = 0, y = 1;
                while (r != 0) {
                    int q = oldR / r;
                    int tr = oldR - q * r; oldR = r; r = tr;
                    int tx = oldX - q * x; oldX = x; x = tx;
                    int ty = oldY - q * y; oldY = y; y = ty;
                }
                return new int[]{oldR, oldX, oldY};
            }""";

    private static String[] row(String step, int oldR, int r, int oldX, int x, int oldY, int y) {
        return new String[]{step, String.valueOf(oldR), String.valueOf(r),
                String.valueOf(oldX), String.valueOf(x), String.valueOf(oldY), String.valueOf(y)};
    }

    private static Scene table(List<String[]> rows, String note) {
        List<List<String>> data = new ArrayList<>();
        for (String[] row : rows) {
            data.add(List.of(row));
        }
        return new Scene.Composite(List.of(
                new Scene.Table(List.of("шаг", "oldR", "r", "oldX", "x", "oldY", "y"), data,
                        java.util.Set.of(), note),
                new Scene.Text("Инвариант: oldR = a·oldX + b·oldY, r = a·x + b·y", "")), "");
    }

    @Override
    public String id() {
        return "extended-euclid";
    }

    @Override
    public String title() {
        return "Extended Euclid: Безу";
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
        return "Параллельно с остатками обновляются коэффициенты x и y, чтобы в конце получить "
                + "a·x + b·y = gcd(a, b). Это основа модульных обратных элементов.";
    }

    @Override
    public String inputHint() {
        return "два целых числа — например: 240, 46";
    }

    @Override
    public String defaultInput() {
        return "240, 46";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(log min(a, b)) итераций, O(1) памяти.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        int[] values = Inputs.ints(input);
        if (values.length != 2) {
            throw new VisualizerInputException("Нужны два числа: a, b");
        }
        int a = values[0];
        int b = values[1];
        if (a == 0 && b == 0) {
            throw new VisualizerInputException("Коэффициенты Безу для (0, 0) не определены");
        }
        int oldR = a;
        int r = b;
        int oldX = 1;
        int x = 0;
        int oldY = 0;
        int y = 1;
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        List<String[]> rows = new ArrayList<>();
        rows.add(row("—", oldR, r, oldX, x, oldY, y));
        trace.line(2).var("a", a).var("b", b)
                .add(table(rows, "начальные коэффициенты: 1,0 и 0,1"),
                        "Инициализация",
                        "oldR=a, r=b; oldX=1, x=0; oldY=0, y=1. Инвариант: oldR = a·oldX + b·oldY.");
        int step = 1;
        while (r != 0) {
            int q = oldR / r;
            int tr = oldR - q * r;
            int tx = oldX - q * x;
            int ty = oldY - q * y;
            rows.add(row(String.valueOf(step), oldR, r, oldX, x, oldY, y));
            trace.line(5).var("q", q).var("новый остаток", tr)
                    .counter("итераций", step)
                    .add(table(rows, "q = " + q + ", r = " + tr),
                            "Итерация",
                            "q = " + q + ". Новые коэффициенты: x = " + tx + ", y = " + ty + ".");
            oldR = r;
            r = tr;
            oldX = x;
            x = tx;
            oldY = y;
            y = ty;
            step++;
        }
        rows.add(row("итог", oldR, r, oldX, x, oldY, y));
        trace.line(12).var("gcd", oldR).var("x", oldX).var("y", oldY)
                .add(table(rows, oldR + " = " + a + "·(" + oldX + ") + " + b + "·(" + oldY + ")"),
                        "Ответ",
                        "gcd = " + oldR + ", x = " + oldX + ", y = " + oldY + ". Проверка: "
                                + a + "·" + oldX + " + " + b + "·" + oldY + " = "
                                + (a * oldX + b * oldY) + ".");
        return trace.build();
    }
}
