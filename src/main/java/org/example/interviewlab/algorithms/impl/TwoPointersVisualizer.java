package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Inputs;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;
import org.example.interviewlab.visualization.Scenes;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Two converging pointers on a sorted array, with the discarded part greyed out.
 */
public final class TwoPointersVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            boolean hasPairWithSum(int[] a, int target) {
                int left = 0, right = a.length - 1;
                while (left < right) {
                    int sum = a[left] + a[right];
                    if (sum == target) return true;
                    if (sum < target) left++;
                    else right--;
                }
                return false;
            }""";

    private static java.util.Map<String, Object> vars(int left, int right, Object sum) {
        java.util.Map<String, Object> map = new java.util.LinkedHashMap<>();
        map.put("left", left);
        map.put("right", right);
        map.put("sum", sum);
        return map;
    }

    private static Scene render(int[] a, int left, int right, int found, String note) {
        Set<Integer> active = new LinkedHashSet<>();
        active.add(left);
        active.add(right);
        Set<Integer> secondary = new LinkedHashSet<>();
        if (found >= 0) {
            secondary.add(left);
            secondary.add(right);
        }
        Set<Integer> muted = new LinkedHashSet<>();
        for (int i = 0; i < a.length; i++) {
            if (i < left || i > right) {
                muted.add(i);
            }
        }
        List<Scene.Pointer> pointers = new ArrayList<>();
        pointers.add(Scenes.ptr("left", left));
        pointers.add(Scenes.ptr("right", right, Scene.Style.SECONDARY));
        List<Scene.Span> spans = new ArrayList<>();
        if (left <= right) {
            spans.add(Scenes.span(left, right, "пространство поиска", Scene.Style.ACTIVE));
        }
        return new Scene.Array(a, null, pointers, active, secondary, muted, spans, note);
    }

    @Override
    public String id() {
        return "two-pointers";
    }

    @Override
    public String title() {
        return "Two Pointers: пара с заданной суммой";
    }

    @Override
    public String category() {
        return "Arrays & Strings";
    }

    @Override
    public int level() {
        return 2;
    }

    @Override
    public String summary() {
        return "Сходящиеся указатели на отсортированном массиве. Каждое сравнение отбрасывает "
                + "целую строку или столбец пар — поэтому O(n) вместо O(n²).";
    }

    @Override
    public String inputHint() {
        return "отсортированный массив; target — например: [1, 3, 4, 6, 8]; 10";
    }

    @Override
    public String defaultInput() {
        return "[1, 3, 4, 6, 8]; 10";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(n) время, O(1) память. Требует отсортированного массива.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        String[] parts = Inputs.parts(input, 2);
        int[] a = Inputs.ints(parts[0]);
        int target = Inputs.integer(parts[1]);
        if (a.length < 2) {
            throw new VisualizerInputException("Нужно минимум два элемента");
        }
        for (int i = 1; i < a.length; i++) {
            if (a[i - 1] > a[i]) {
                throw new VisualizerInputException("Массив должен быть отсортирован: нарушение на "
                        + (i - 1) + " и " + i);
            }
        }

        TraceBuilder<Scene> trace = new TraceBuilder<>();
        int left = 0;
        int right = a.length - 1;
        trace.line(1).vars(vars(left, right, "—"))
                .add(render(a, left, right, -1, "старт"),
                        "Инициализация",
                        "left = 0, right = " + right + ". Ищем сумму " + target + ".");
        while (left < right) {
            int sum = a[left] + a[right];
            trace.line(3).vars(vars(left, right, sum))
                    .counter("сравнений", left + (a.length - 1 - right) + 1)
                    .add(render(a, left, right, -1, a[left] + " + " + a[right] + " = " + sum),
                            "Сумма пары",
                            "a[" + left + "] + a[" + right + "] = " + a[left] + " + " + a[right] + " = " + sum + ".");
            if (sum == target) {
                trace.line(4).var("результат", "true")
                        .add(render(a, left, right, left, "найдена пара"),
                                "Пара найдена",
                                "Сумма равна " + target + ". Возвращаем true.");
                return trace.build();
            }
            if (sum < target) {
                trace.line(5).var("решение", "left++")
                        .add(render(a, left, right, -1, "сумма меньше target"),
                                "Сдвиг left",
                                sum + " < " + target + ": для текущего left любое right' ≤ right даст сумму ещё меньше. "
                                        + "Двигаем left вправо.");
                left++;
            } else {
                trace.line(6).var("решение", "right--")
                        .add(render(a, left, right, -1, "сумма больше target"),
                                "Сдвиг right",
                                sum + " > " + target + ": для текущего right любой left' ≥ left даст сумму ещё больше. "
                                        + "Двигаем right влево.");
                right--;
            }
        }
        trace.line(8).var("результат", "false")
                .add(render(a, left, right, -1, "указатели встретились"),
                        "Пары нет", "left и right встретились, подходящая пара не найдена.");
        return trace.build();
    }
}
