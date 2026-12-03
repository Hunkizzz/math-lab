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
 * Kadane's algorithm with the current and the best subarray visible at every step.
 */
public final class KadaneVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            int maxSubArray(int[] nums) {
                int current = nums[0];
                int best = nums[0];
                int start = 0, bestStart = 0, bestEnd = 0;
                for (int i = 1; i < nums.length; i++) {
                    if (current + nums[i] < nums[i]) {
                        current = nums[i];
                        start = i;
                    } else {
                        current += nums[i];
                    }
                    if (current > best) {
                        best = current;
                        bestStart = start;
                        bestEnd = i;
                    }
                }
                return best;
            }""";

    private static java.util.Map<String, Object> vars(int current, int best, int start, int end) {
        java.util.Map<String, Object> map = new java.util.LinkedHashMap<>();
        map.put("current", current);
        map.put("best", best);
        map.put("currentStart", start);
        map.put("currentEnd", end);
        return map;
    }

    private static Scene render(int[] nums, int i, int start, int end, int bestStart, int bestEnd, String note) {
        Set<Integer> active = new LinkedHashSet<>();
        if (i >= 0) {
            active.add(i);
        }
        List<Scene.Pointer> pointers = new ArrayList<>();
        if (i >= 0) {
            pointers.add(Scenes.ptr("i", i));
        }
        List<Scene.Span> spans = new ArrayList<>();
        if (bestStart <= bestEnd) {
            spans.add(Scenes.span(bestStart, bestEnd, "best", Scene.Style.SUCCESS));
        }
        if (start <= end) {
            spans.add(Scenes.span(start, end, "current", Scene.Style.ACTIVE));
        }
        return new Scene.Array(nums, null, pointers, active, Set.of(), Set.of(), spans, note);
    }

    @Override
    public String id() {
        return "kadane";
    }

    @Override
    public String title() {
        return "Maximum Subarray (Kadane)";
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
        return "DP-состояние — лучшая сумма подмассива, заканчивающегося в i. "
                + "Если предыдущая сумма ухудшает результат, подмассив начинается заново.";
    }

    @Override
    public String inputHint() {
        return "массив целых чисел — например: [-2, 1, -3, 4, -1, 2, 1, -5, 4]";
    }

    @Override
    public String defaultInput() {
        return "[-2, 1, -3, 4, -1, 2, 1, -5, 4]";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(n) время, O(1) память.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        int[] nums = Inputs.ints(input);
        if (nums.length == 0) {
            throw new VisualizerInputException("Нужен непустой массив");
        }
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        int current = nums[0];
        int best = nums[0];
        int start = 0;
        int bestStart = 0;
        int bestEnd = 0;

        trace.line(1).vars(vars(current, best, 0, 0))
                .add(render(nums, 0, start, 0, bestStart, bestEnd, "старт"),
                        "Инициализация",
                        "Подмассив из одного элемента: current = best = " + nums[0] + ".");

        for (int i = 1; i < nums.length; i++) {
            boolean restart = current + nums[i] < nums[i];
            trace.line(3).var("i", i).var("nums[i]", nums[i])
                    .var("продолжить", current + nums[i])
                    .var("начать заново", nums[i])
                    .add(render(nums, i, start, i, bestStart, bestEnd,
                                    restart ? "выгоднее начать заново" : "выгоднее продолжить"),
                            "Выбор состояния",
                            "Продолжение даёт " + (current + nums[i]) + ", новый старт даёт " + nums[i]
                                    + " → выбираем " + (restart ? "новый подмассив" : "продолжение") + ".");
            if (restart) {
                current = nums[i];
                start = i;
            } else {
                current += nums[i];
            }
            trace.line(6).vars(vars(current, best, start, i))
                    .add(render(nums, i, start, i, bestStart, bestEnd, "current = " + current),
                            "Состояние DP",
                            "Лучшая сумма, заканчивающаяся в " + i + ", равна " + current + ".");
            if (current > best) {
                best = current;
                bestStart = start;
                bestEnd = i;
                trace.line(9).vars(vars(current, best, bestStart, bestEnd))
                        .add(render(nums, i, start, bestStart, bestStart, bestEnd,
                                        "новый лучший подмассив"),
                                "Обновление ответа",
                                "Подмассив [" + bestStart + ".." + bestEnd + "] даёт " + best
                                        + " — это новый максимум.");
            }
        }
        trace.line(12).var("best", best)
                .add(render(nums, -1, bestStart, bestEnd, bestStart, bestEnd, "ответ " + best),
                        "Ответ",
                        "Максимальная сумма подмассива [" + bestStart + ".." + bestEnd + "] = " + best + ".");
        return trace.build();
    }
}
