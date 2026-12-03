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
 * Subsets: the include/exclude decision tree, the current path and the partial result set.
 */
public final class SubsetsVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            void dfs(int index, int[] nums, List<Integer> path, List<List<Integer>> result) {
                if (index == nums.length) {
                    result.add(new ArrayList<>(path));
                    return;
                }
                path.add(nums[index]);
                dfs(index + 1, nums, path, result);
                path.remove(path.size() - 1);
                dfs(index + 1, nums, path, result);
            }""";

    private static List<String> reversed(List<String> frames) {
        List<String> copy = new ArrayList<>(frames);
        java.util.Collections.reverse(copy);
        return copy;
    }

    private static Scene render(int[] nums, int activeIndex, List<Integer> path,
                                List<List<Integer>> results, List<String> frames, String note) {
        Set<Integer> active = new LinkedHashSet<>();
        if (activeIndex >= 0 && activeIndex < nums.length) {
            active.add(activeIndex);
        }
        Set<Integer> secondary = new LinkedHashSet<>();
        if (activeIndex >= 0 && activeIndex < nums.length) {
            secondary.add(activeIndex);
        }
        List<Scene.Pointer> pointers = new ArrayList<>();
        if (activeIndex >= 0 && activeIndex < nums.length) {
            pointers.add(org.example.interviewlab.visualization.Scenes.ptr("index", activeIndex));
        }
        Set<Integer> chosen = new LinkedHashSet<>();
        for (int i = 0; i < path.size(); i++) {
            for (int j = 0; j < nums.length; j++) {
                if (nums[j] == path.get(i) && !chosen.contains(j)) {
                    chosen.add(j);
                    break;
                }
            }
        }
        Scene.Array array = new Scene.Array(nums, null, pointers, active, chosen, Set.of(),
                List.of(), note + " · path " + path);

        List<String> headers = List.of("подмножества");
        List<List<String>> rows = new ArrayList<>();
        for (List<Integer> result : results) {
            rows.add(List.of(result.toString()));
        }
        if (rows.isEmpty()) {
            rows.add(List.of("—"));
        }
        Scene.Table table = new Scene.Table(headers, rows, Set.of(), "накопленный результат");

        List<String> reversed = reversed(frames);
        Scene.StackQueue stack = new Scene.StackQueue(reversed, List.of(),
                reversed.isEmpty() ? null : 0, null, "Стек вызовов", "", "");
        return new Scene.Composite(List.of(array, stack, table), "");
    }

    @Override
    public String id() {
        return "subsets";
    }

    @Override
    public String title() {
        return "Backtracking: Subsets";
    }

    @Override
    public String category() {
        return "Backtracking";
    }

    @Override
    public int level() {
        return 2;
    }

    @Override
    public String summary() {
        return "Для каждого элемента две ветви: включить или нет. Стек вызовов и текущий путь "
                + "показывают, откуда берётся 2ⁿ подмножеств и как работает откат.";
    }

    @Override
    public String inputHint() {
        return "набор чисел — например: 1, 2, 3";
    }

    @Override
    public String defaultInput() {
        return "1, 2, 3";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(n · 2ⁿ) время на генерацию всех подмножеств, O(n) глубина рекурсии.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        int[] nums = Inputs.ints(input);
        if (nums.length == 0 || nums.length > 8) {
            throw new VisualizerInputException("Нужно от 1 до 8 элементов");
        }
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        List<List<Integer>> results = new ArrayList<>();
        List<Integer> path = new ArrayList<>();
        List<String> frames = new ArrayList<>();

        trace.line(1).var("nums", java.util.Arrays.toString(nums))
                .add(render(nums, -1, path, results, frames, "старт"),
                        "Инициализация",
                        "Генерируем все подмножества: на каждом шаге решаем судьбу одного элемента.");

        dfs(0, nums, path, results, frames, trace);
        trace.line(10).var("подмножеств", results.size())
                .add(render(nums, -1, path, results, frames, "готово"),
                        "Ответ", "Получено " + results.size() + " подмножеств: " + results + ".");
        return trace.build();
    }

    private void dfs(int index, int[] nums, List<Integer> path, List<List<Integer>> results,
                     List<String> frames, TraceBuilder<Scene> trace) {
        frames.add("dfs(" + index + ")");
        trace.line(1).var("index", index).var("path", path.toString())
                .call(reversed(frames))
                .add(render(nums, index - 1, path, results, frames, "вход в dfs(" + index + ")"),
                        "Вход в рекурсию",
                        "Решаем судьбу элемента nums[" + index + "]" + (index < nums.length ? " = " + nums[index] : "")
                                + ". Текущий путь: " + path + ".");
        if (index == nums.length) {
            results.add(new ArrayList<>(path));
            trace.line(3).var("добавлено", path.toString())
                    .call(reversed(frames))
                    .add(render(nums, -1, path, results, frames, "лист: " + path),
                            "Лист дерева",
                            "Все элементы рассмотрены — фиксируем подмножество " + path + ".");
        } else {
            path.add(nums[index]);
            trace.line(5).var("path", path.toString())
                    .call(reversed(frames))
                    .add(render(nums, index, path, results, frames, "включаем " + nums[index]),
                            "Ветвь «включить»",
                            "Добавили nums[" + index + "] = " + nums[index] + " в путь. "
                                    + "Рекурсивно решаем следующий элемент.");
            dfs(index + 1, nums, path, results, frames, trace);

            path.remove(path.size() - 1);
            trace.line(7).var("path", path.toString())
                    .call(reversed(frames))
                    .add(render(nums, index - 1, path, results, frames, "откат: убрали " + nums[index]),
                            "Откат",
                            "Убрали последний элемент из пути — это и есть backtracking. "
                                    + "Теперь исследуем ветвь «не включать».");
            dfs(index + 1, nums, path, results, frames, trace);
        }
        frames.remove(frames.size() - 1);
        trace.line(8).call(reversed(frames))
                .add(render(nums, index - 1, path, results, frames, "выход из dfs(" + index + ")"),
                        "Возврат", "Кадр dfs(" + index + ") снят со стека.");
    }
}
