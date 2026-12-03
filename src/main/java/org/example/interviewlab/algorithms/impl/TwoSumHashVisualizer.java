package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Inputs;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;
import org.example.interviewlab.visualization.Scenes;

import java.util.*;

/**
 * Two Sum with a seen-map: every probe and every insertion is shown against the live map.
 */
public final class TwoSumHashVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            int[] twoSum(int[] nums, int target) {
                Map<Integer, Integer> seen = new HashMap<>();
                for (int i = 0; i < nums.length; i++) {
                    int need = target - nums[i];
                    if (seen.containsKey(need)) {
                        return new int[]{seen.get(need), i};
                    }
                    seen.put(nums[i], i);
                }
                return new int[]{};
            }""";

    private static Scene render(int[] nums, Map<Integer, Integer> seen, int i, int j, int found, String note) {
        Set<Integer> active = new LinkedHashSet<>();
        if (i >= 0) {
            active.add(i);
        }
        Set<Integer> secondary = new LinkedHashSet<>();
        if (j >= 0) {
            secondary.add(j);
        }
        List<Scene.Pointer> pointers = new ArrayList<>();
        if (i >= 0) {
            pointers.add(Scenes.ptr("i", i));
        }
        if (j >= 0) {
            pointers.add(Scenes.ptr("j", j, Scene.Style.SECONDARY));
        }
        List<Scene.Span> spans = new ArrayList<>();
        if (found >= 0 && j >= 0) {
            spans.add(Scenes.span(Math.min(i, j), Math.max(i, j), "ответ", Scene.Style.SUCCESS));
        }
        Scene.Array array = new Scene.Array(nums, null, pointers, active, secondary, Set.of(), spans, note);

        List<String> headers = List.of("ключ", "индекс");
        List<List<String>> rows = new ArrayList<>();
        seen.forEach((key, value) -> rows.add(List.of(String.valueOf(key), String.valueOf(value))));
        if (rows.isEmpty()) {
            rows.add(List.of("—", "—"));
        }
        Scene.Table table = Scenes.table(headers, rows, "seen-map: значение → индекс");
        return new Scene.Composite(List.of(array, table), "");
    }

    @Override
    public String id() {
        return "two-sum-hash";
    }

    @Override
    public String title() {
        return "Two Sum (seen-map)";
    }

    @Override
    public String category() {
        return "Arrays & Strings";
    }

    @Override
    public int level() {
        return 1;
    }

    @Override
    public String summary() {
        return "Один проход с хеш-таблицей: для каждого элемента проверяется комплемент target − x. "
                + "Видно, что вставка идёт после проверки — поэтому один индекс не используется дважды.";
    }

    @Override
    public String inputHint() {
        return "массив; target — например: [2, 7, 11, 15]; 9";
    }

    @Override
    public String defaultInput() {
        return "[2, 7, 11, 15]; 9";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(n) время (средний случай HashMap), O(n) память.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        String[] parts = Inputs.parts(input, 2);
        int[] nums = Inputs.ints(parts[0]);
        int target = Inputs.integer(parts[1]);
        if (nums.length < 2) {
            throw new VisualizerInputException("Нужен массив хотя бы из двух элементов");
        }

        TraceBuilder<Scene> trace = new TraceBuilder<>();
        Map<Integer, Integer> seen = new LinkedHashMap<>();
        trace.line(2).var("target", target).var("seen", "{}")
                .add(render(nums, seen, -1, -1, -1, "map пуст"),
                        "Инициализация", "Нужно найти два числа с суммой " + target + ".");

        for (int i = 0; i < nums.length; i++) {
            int need = target - nums[i];
            trace.line(4).var("i", i).var("x", nums[i]).var("need", need)
                    .counter("проверок", i + 1)
                    .add(render(nums, seen, i, -1, -1, "ищем need = " + need),
                            "Проверка комплемента",
                            "Для x = " + nums[i] + " не хватает " + need + ". Есть ли " + need
                                    + " среди уже просмотренных?");
            if (seen.containsKey(need)) {
                int j = seen.get(need);
                trace.line(6).var("результат", "[" + j + ", " + i + "]")
                        .add(render(nums, seen, i, j, i, "найдено: индексы " + j + " и " + i),
                                "Пара найдена",
                                need + " уже встречалось по индексу " + j + ". Возвращаем [" + j + ", " + i + "].");
                return trace.build();
            }
            seen.put(nums[i], i);
            trace.line(8).var("seen", seen.toString())
                    .add(render(nums, seen, i, -1, -1, "вставили " + nums[i] + " → " + i),
                            "Вставка в map",
                            "Пара не найдена — запоминаем " + nums[i] + " → " + i
                                    + ". Вставка именно после проверки исключает повторное использование индекса.");
        }

        trace.line(9).var("результат", "[]")
                .add(render(nums, seen, -1, -1, -1, "решения нет"),
                        "Решения нет", "Проход закончен, ни одна пара не дала сумму " + target + ".");
        return trace.build();
    }
}
