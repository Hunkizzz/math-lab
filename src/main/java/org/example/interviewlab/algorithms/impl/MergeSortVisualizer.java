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
 * Merge sort with the real recursion stack and the active merge window.
 */
public final class MergeSortVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            void sort(int[] a, int lo, int hi) {
                if (lo >= hi) return;
                int mid = (lo + hi) / 2;
                sort(a, lo, mid);
                sort(a, mid + 1, hi);
                merge(a, lo, mid, hi);
            }
            
            void merge(int[] a, int lo, int mid, int hi) {
                int[] tmp = new int[hi - lo + 1];
                int i = lo, j = mid + 1, k = 0;
                while (i <= mid && j <= hi) {
                    tmp[k++] = a[i] <= a[j] ? a[i++] : a[j++];
                }
                while (i <= mid) tmp[k++] = a[i++];
                while (j <= hi) tmp[k++] = a[j++];
                System.arraycopy(tmp, 0, a, lo, tmp.length);
            }""";

    private static List<String> reversed(List<String> frames) {
        List<String> copy = new ArrayList<>(frames);
        java.util.Collections.reverse(copy);
        return copy;
    }

    private static Scene render(int[] a, int lo, int hi, Set<Integer> active, Set<Integer> secondary,
                                List<String> frames, String note) {
        double[] values = new double[a.length];
        String[] labels = new String[a.length];
        for (int i = 0; i < a.length; i++) {
            values[i] = a[i];
            labels[i] = String.valueOf(i);
        }
        return new Scene.Bars(values, labels, new LinkedHashSet<>(active), new LinkedHashSet<>(secondary),
                note, "диапазон " + (lo < 0 ? "—" : lo + ".." + hi) + " · " + note);
    }

    @Override
    public String id() {
        return "merge-sort";
    }

    @Override
    public String title() {
        return "Merge Sort";
    }

    @Override
    public String category() {
        return "Sorting";
    }

    @Override
    public int level() {
        return 2;
    }

    @Override
    public String summary() {
        return "Разделяй и властвуй: массив делится пополам, половины сортируются рекурсивно и "
                + "сливаются. Видно, как сравнение выбирает меньший элемент и как растёт отсортированный диапазон.";
    }

    @Override
    public String inputHint() {
        return "массив чисел — например: 38, 27, 43, 3, 9, 82, 10";
    }

    @Override
    public String defaultInput() {
        return "38, 27, 43, 3, 9, 82, 10";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(n log n) время во всех случаях, O(n) дополнительной памяти, стабильная сортировка.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        int[] values = Inputs.ints(input);
        if (values.length < 2 || values.length > 16) {
            throw new VisualizerInputException("Нужно от 2 до 16 элементов");
        }
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        List<String> frames = new ArrayList<>();
        trace.line(1).var("n", values.length)
                .add(render(values, -1, -1, Set.of(), Set.of(), frames, "исходный массив"),
                        "Инициализация", "Сортируем массив слиянием: " + java.util.Arrays.toString(values) + ".");
        sort(values, 0, values.length - 1, trace, frames);
        trace.line(6).var("результат", java.util.Arrays.toString(values))
                .add(render(values, -1, -1, Set.of(), Set.of(), frames, "отсортировано"),
                        "Ответ", "Результат: " + java.util.Arrays.toString(values) + ".");
        return trace.build();
    }

    private void sort(int[] a, int lo, int hi, TraceBuilder<Scene> trace, List<String> frames) {
        if (lo >= hi) {
            trace.line(2).var("диапазон", lo + ".." + hi)
                    .call(reversed(frames))
                    .add(render(a, lo, hi, Set.of(), Set.of(), frames, "база: один элемент"),
                            "База", "Диапазон [" + lo + ".." + hi + "] уже отсортирован.");
            return;
        }
        frames.add("sort(" + lo + "," + hi + ")");
        int mid = (lo + hi) / 2;
        trace.line(4).var("lo", lo).var("hi", hi).var("mid", mid)
                .call(reversed(frames))
                .add(render(a, lo, hi, Set.of(), Set.of(), frames, "делим [" + lo + ".." + hi + "]"),
                        "Разделение",
                        "Делим диапазон на [" + lo + ".." + mid + "] и [" + (mid + 1) + ".." + hi + "].");
        sort(a, lo, mid, trace, frames);
        sort(a, mid + 1, hi, trace, frames);
        merge(a, lo, mid, hi, trace, frames);
        frames.remove(frames.size() - 1);
        trace.line(7).call(reversed(frames))
                .add(render(a, lo, hi, Set.of(), Set.of(), frames, "диапазон отсортирован"),
                        "Возврат", "Диапазон [" + lo + ".." + hi + "] отсортирован и возвращён вызывающему.");
    }

    private void merge(int[] a, int lo, int mid, int hi, TraceBuilder<Scene> trace, List<String> frames) {
        int[] tmp = new int[hi - lo + 1];
        int i = lo;
        int j = mid + 1;
        int k = 0;
        trace.line(11).var("i", i).var("j", j)
                .call(reversed(frames))
                .add(render(a, lo, hi, Set.of(lo, j), Set.of(i, j), frames,
                                "слияние [" + lo + ".." + mid + "] и [" + (mid + 1) + ".." + hi + "]"),
                        "Слияние",
                        "Сравниваем элементы двух отсортированных половин и складываем в буфер.");
        while (i <= mid && j <= hi) {
            boolean takeLeft = a[i] <= a[j];
            trace.line(14).var("a[i]", a[i]).var("a[j]", a[j])
                    .call(reversed(frames))
                    .add(render(a, lo, hi, Set.of(i, j), Set.of(i, j), frames,
                                    "берём " + (takeLeft ? a[i] : a[j])),
                            "Сравнение",
                            a[i] + " " + (takeLeft ? "≤" : ">") + " " + a[j] + " → берём "
                                    + (takeLeft ? "левый " + a[i] : "правый " + a[j]) + ".");
            if (takeLeft) {
                tmp[k++] = a[i++];
            } else {
                tmp[k++] = a[j++];
            }
        }
        while (i <= mid) {
            tmp[k++] = a[i++];
        }
        while (j <= hi) {
            tmp[k++] = a[j++];
        }
        System.arraycopy(tmp, 0, a, lo, tmp.length);
        trace.line(19).var("диапазон", lo + ".." + hi)
                .call(reversed(frames))
                .add(render(a, lo, hi, Set.of(), Set.of(), frames,
                                "скопировано обратно: " + java.util.Arrays.toString(tmp)),
                        "Запись результата",
                        "Отсортированный диапазон [" + lo + ".." + hi + "] записан в исходный массив.");
    }
}
