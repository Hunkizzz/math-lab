package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Inputs;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;

import java.util.*;

/**
 * Merge intervals with a Gantt-style timeline of the sorted input and the merged output.
 */
public final class MergeIntervalsVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            int[][] merge(int[][] intervals) {
                Arrays.sort(intervals, Comparator.comparingInt(a -> a[0]));
                List<int[]> merged = new ArrayList<>();
                for (int[] current : intervals) {
                    if (merged.isEmpty() || merged.get(merged.size() - 1)[1] < current[0]) {
                        merged.add(new int[]{current[0], current[1]});
                    } else {
                        int[] last = merged.get(merged.size() - 1);
                        last[1] = Math.max(last[1], current[1]);
                    }
                }
                return merged.toArray(new int[0][]);
            }""";

    private static String lastEnd(List<int[]> merged, int[] current) {
        return merged.size() <= 1 ? "—" : String.valueOf(merged.get(merged.size() - 2)[1]);
    }

    private static String mergedString(List<int[]> intervals) {
        StringBuilder builder = new StringBuilder();
        for (int[] interval : intervals) {
            builder.append('[').append(interval[0]).append(',').append(interval[1]).append(']');
        }
        return builder.toString();
    }

    private static Scene render(int[][] intervals, List<int[]> merged, Integer activeIndex, String note) {
        List<Scene.Bar> bars = new ArrayList<>();
        for (int i = 0; i < intervals.length; i++) {
            int[] interval = intervals[i];
            bars.add(new Scene.Bar("[" + interval[0] + "," + interval[1] + "]",
                    interval[0], interval[1], false));
        }
        long min = Long.MAX_VALUE;
        long max = Long.MIN_VALUE;
        for (int[] interval : intervals) {
            min = Math.min(min, interval[0]);
            max = Math.max(max, interval[1]);
        }
        Set<String> active = new LinkedHashSet<>();
        if (activeIndex != null && activeIndex < intervals.length) {
            active.add("[" + intervals[activeIndex][0] + "," + intervals[activeIndex][1] + "]");
        }
        Scene.Timeline timeline = new Scene.Timeline(bars, min, max, active, note);

        List<List<String>> rows = new ArrayList<>();
        for (int[] interval : merged) {
            rows.add(List.of(String.valueOf(interval[0]), String.valueOf(interval[1])));
        }
        if (rows.isEmpty()) {
            rows.add(List.of("—", "—"));
        }
        Scene.Table table = new Scene.Table(List.of("start", "end"), rows, Set.of(),
                "накопленный результат: " + mergedString(merged));
        return new Scene.Composite(List.of(timeline, table), "");
    }

    @Override
    public String id() {
        return "merge-intervals";
    }

    @Override
    public String title() {
        return "Merge Intervals";
    }

    @Override
    public String category() {
        return "Heap & Intervals";
    }

    @Override
    public int level() {
        return 2;
    }

    @Override
    public String summary() {
        return "Сортировка по началу превращает задачу в линейный проход: пока следующий интервал "
                + "пересекается с текущим, расширяем конец; иначе фиксируем результат.";
    }

    @Override
    public String inputHint() {
        return "список интервалов — например: [[1,3],[2,6],[8,10],[15,18]]";
    }

    @Override
    public String defaultInput() {
        return "[[1,3],[2,6],[8,10],[15,18]]";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(n log n) время (сортировка), O(n) память на результат.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        int[][] original = Inputs.intervals(input);
        int[][] sorted = Arrays.copyOf(original, original.length);
        Arrays.sort(sorted, Comparator.comparingInt(a -> a[0]));

        TraceBuilder<Scene> trace = new TraceBuilder<>();
        trace.line(1).var("интервалов", original.length)
                .add(render(original, List.of(), null, "исходный список"),
                        "Исходные данные",
                        "Интервалы могут пересекаться и идти в произвольном порядке. "
                                + "Сортируем по началу — это ключ к линейному проходу.");
        trace.line(2).var("sorted", Arrays.deepToString(sorted))
                .add(render(sorted, List.of(), null, "отсортировано по start"),
                        "Сортировка",
                        "После сортировки все пересечения идут подряд: " + Arrays.deepToString(sorted) + ".");

        List<int[]> merged = new ArrayList<>();
        for (int i = 0; i < sorted.length; i++) {
            int[] current = sorted[i];
            trace.line(4).var("current", Arrays.toString(current))
                    .add(render(sorted, List.of(), i, "обрабатываем " + Arrays.toString(current)),
                            "Текущий интервал",
                            "Берём [" + current[0] + ", " + current[1] + "].");
            if (merged.isEmpty() || merged.get(merged.size() - 1)[1] < current[0]) {
                merged.add(new int[]{current[0], current[1]});
                trace.line(6).var("merged", mergedString(merged))
                        .add(render(sorted, merged, i, "новый интервал"),
                                "Непересекающийся",
                                "Начало " + current[0] + " больше конца последнего " + lastEnd(merged, current)
                                        + " — добавляем как отдельный интервал.");
            } else {
                int[] last = merged.get(merged.size() - 1);
                int oldEnd = last[1];
                last[1] = Math.max(last[1], current[1]);
                trace.line(9).var("merged", mergedString(merged))
                        .add(render(sorted, merged, i, "расширяем до " + last[1]),
                                "Пересечение",
                                "Интервалы пересекаются (" + current[0] + " ≤ " + oldEnd
                                        + ") — расширяем конец до max(" + oldEnd + ", " + current[1]
                                        + ") = " + last[1] + ".");
            }
        }
        trace.line(12).var("результат", mergedString(merged))
                .add(render(merged.toArray(new int[0][]), merged, null, "ответ"),
                        "Ответ", "Объединённые интервалы: " + mergedString(merged) + ".");
        return trace.build();
    }
}
