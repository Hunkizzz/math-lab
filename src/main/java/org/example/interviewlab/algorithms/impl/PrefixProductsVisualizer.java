package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Inputs;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;
import org.example.interviewlab.visualization.Scenes;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Two passes: prefix products, then suffix products folded into the answer array.
 */
public final class PrefixProductsVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            int[] productExceptSelf(int[] nums) {
                int n = nums.length;
                int[] answer = new int[n];
                answer[0] = 1;
                for (int i = 1; i < n; i++) {
                    answer[i] = answer[i - 1] * nums[i - 1];
                }
                int suffix = 1;
                for (int i = n - 1; i >= 0; i--) {
                    answer[i] *= suffix;
                    suffix *= nums[i];
                }
                return answer;
            }""";

    private static Scene render(int[] nums, int[] answer, int i, String note) {
        Set<Integer> active = new LinkedHashSet<>();
        if (i >= 0) {
            active.add(i);
        }
        Scene.Array source = new Scene.Array(nums, null,
                i >= 0 ? List.of(Scenes.ptr("i", i)) : List.of(),
                active, Set.of(), Set.of(), List.of(), "вход");
        Scene.Array result = new Scene.Array(answer, null,
                i >= 0 ? List.of(Scenes.ptr("i", i)) : List.of(),
                active, Set.of(), Set.of(), List.of(), note);
        return new Scene.Composite(List.of(source, result), "");
    }

    @Override
    public String id() {
        return "prefix-products";
    }

    @Override
    public String title() {
        return "Product of Array Except Self";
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
        return "Два прохода без деления: слева накапливаются префиксные произведения, "
                + "справа — суффиксные. Массив ответа используется как хранилище, поэтому память O(1).";
    }

    @Override
    public String inputHint() {
        return "массив чисел — например: [1, 2, 3, 4]";
    }

    @Override
    public String defaultInput() {
        return "[1, 2, 3, 4]";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(n) время, O(1) дополнительной памяти (не считая результата).";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        int[] nums = Inputs.ints(input);
        if (nums.length < 2) {
            throw new VisualizerInputException("Нужно минимум два элемента");
        }
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        int n = nums.length;
        int[] answer = new int[n];
        answer[0] = 1;

        trace.line(3).var("answer[0]", 1)
                .add(render(nums, answer, 0, "answer[0] = 1: произведение пустого префикса"),
                        "Первый проход: префиксы",
                        "Начинаем с нейтрального элемента. answer[i] будет произведением всех элементов слева от i.");

        for (int i = 1; i < n; i++) {
            answer[i] = answer[i - 1] * nums[i - 1];
            trace.line(5).var("i", i)
                    .var("answer[i]", answer[i])
                    .add(render(nums, answer, i, "answer[" + i + "] = answer[" + (i - 1) + "] × nums[" + (i - 1) + "]"),
                            "Префиксное произведение",
                            "Слева от индекса " + i + " находятся nums[0.." + (i - 1) + "], их произведение "
                                    + answer[i] + ".");
        }

        int suffix = 1;
        trace.line(8).var("suffix", suffix)
                .add(render(nums, answer, -1, "суффикс справа пока пуст: suffix = 1"),
                        "Второй проход: суффиксы",
                        "Идём справа налево. suffix — произведение всех элементов строго справа от текущего.");
        for (int i = n - 1; i >= 0; i--) {
            answer[i] *= suffix;
            trace.line(10).var("i", i).var("suffix", suffix).var("answer[i]", answer[i])
                    .add(render(nums, answer, i, "answer[" + i + "] ×= suffix (=" + suffix + ")"),
                            "Домножение на суффикс",
                            "Итоговое значение для " + i + " — " + answer[i]
                                    + ": произведение слева × произведение справа.");
            suffix *= nums[i];
            trace.line(11).var("suffix", suffix)
                    .add(render(nums, answer, i, "suffix *= nums[" + i + "] → " + suffix),
                            "Обновление суффикса",
                            "Теперь suffix включает nums[" + i + "] и будет использован для индекса "
                                    + (i - 1) + ".");
        }
        trace.line(13).add(render(nums, answer, -1, "готовый массив"), "Ответ",
                "Каждый элемент содержит произведение всех остальных. Деление не использовалось.");
        return trace.build();
    }
}
