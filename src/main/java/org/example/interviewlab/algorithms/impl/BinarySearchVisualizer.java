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
 * Classic binary search with left/right/mid pointers and the discarded range greyed out.
 */
public final class BinarySearchVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            int binarySearch(int[] a, int target) {
                int left = 0, right = a.length - 1;
                while (left <= right) {
                    int mid = left + (right - left) / 2;
                    if (a[mid] == target) return mid;
                    if (a[mid] < target) left = mid + 1;
                    else right = mid - 1;
                }
                return -1;
            }""";

    private static java.util.Map<String, Object> vars(int left, int right, int mid, String answer) {
        java.util.Map<String, Object> map = new java.util.LinkedHashMap<>();
        map.put("left", left);
        map.put("right", right);
        map.put("mid", mid < 0 ? "—" : mid);
        map.put("ответ", answer);
        return map;
    }

    private static int count(int left, int right) {
        return Math.max(0, right - left + 1);
    }

    private static Scene state(int[] a, int left, int right, int mid, int found) {
        Set<Integer> active = new LinkedHashSet<>();
        if (mid >= 0) {
            active.add(mid);
        }
        Set<Integer> secondary = new LinkedHashSet<>();
        if (found >= 0) {
            secondary.add(found);
        }
        Set<Integer> muted = new LinkedHashSet<>();
        for (int i = 0; i < a.length; i++) {
            if (i < left || i > right) {
                muted.add(i);
            }
        }
        List<Scene.Pointer> pointers = new ArrayList<>();
        if (left >= 0 && left < a.length) {
            pointers.add(Scenes.ptr("left", left));
        }
        if (right >= 0 && right < a.length) {
            pointers.add(Scenes.ptr("right", right));
        }
        if (mid >= 0) {
            pointers.add(Scenes.ptr("mid", mid, Scene.Style.SECONDARY));
        }
        List<Scene.Span> spans = new ArrayList<>();
        if (left <= right) {
            spans.add(Scenes.span(Math.max(0, left), Math.min(a.length - 1, right), "активное окно", Scene.Style.ACTIVE));
        }
        String caption = "target = " + (found >= 0 ? "найден" : "ищется")
                + "; серые ячейки уже исключены из поиска";
        return new Scene.Array(a, null, pointers, active, secondary, muted, spans,
                left <= right ? caption : "Окно пусто");
    }

    @Override
    public String id() {
        return "binary-search";
    }

    @Override
    public String title() {
        return "Binary Search";
    }

    @Override
    public String category() {
        return "Binary Search";
    }

    @Override
    public int level() {
        return 1;
    }

    @Override
    public String summary() {
        return "Каждый шаг отбрасывает половину отсортированного массива. Смотрите, как границы "
                + "left/right сжимаются вокруг ответа, а mid пересчитывается от середины активного окна.";
    }

    @Override
    public String inputHint() {
        return "отсортированный массив; искомое значение — например: [2, 4, 7, 10, 15, 19, 24]; 15";
    }

    @Override
    public String defaultInput() {
        return "[2, 4, 7, 10, 15, 19, 24]; 15";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(log n) по времени, O(1) по памяти. Требует отсортированного массива.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        String[] parts = Inputs.parts(input, 2);
        int[] a = Inputs.ints(parts[0]);
        int target = Inputs.integer(parts[1]);
        if (a.length == 0) {
            throw new VisualizerInputException("Нужен непустой массив");
        }
        for (int i = 1; i < a.length; i++) {
            if (a[i - 1] > a[i]) {
                throw new VisualizerInputException("Binary search требует отсортированный массив: "
                        + "нарушен порядок на индексах " + (i - 1) + " и " + i);
            }
        }

        TraceBuilder<Scene> trace = new TraceBuilder<>();
        int left = 0;
        int right = a.length - 1;
        int comparisons = 0;

        trace.line(1)
                .vars(vars(left, right, -1, "—"))
                .add(state(a, left, right, -1, -1),
                        "Инициализация",
                        "Активное окно — весь массив: left = 0, right = " + right + ".")
                .line(3);

        while (left <= right) {
            int mid = left + (right - left) / 2;
            comparisons++;
            int value = a[mid];
            trace.line(3)
                    .vars(vars(left, right, mid, "—"))
                    .counter("сравнений", comparisons)
                    .add(state(a, left, right, mid, -1),
                            "Середина окна",
                            "mid = left + (right − left) / 2 = " + mid + ", a[mid] = " + value + ".");

            if (value == target) {
                trace.line(4)
                        .var("результат", "индекс " + mid)
                        .add(state(a, left, right, mid, mid),
                                "Найдено",
                                "a[" + mid + "] = " + value + " совпало с target = " + target
                                        + ". Дальше искать не нужно — возвращаем " + mid + ".");
                return trace.build();
            }
            if (value < target) {
                trace.line(5)
                        .var("решение", "идём вправо")
                        .add(state(a, left, right, mid, -1),
                                "Сравнение",
                                value + " < " + target + ": ответ правее mid. Отбрасываем mid и всё слева.");
                left = mid + 1;
                trace.vars(vars(left, right, -1, "—"))
                        .add(state(a, left, right, -1, -1),
                                "Сдвиг left",
                                "left = mid + 1 = " + left + ". В окне осталось " + count(left, right) + " элемент(ов).");
            } else {
                trace.line(6)
                        .var("решение", "идём влево")
                        .add(state(a, left, right, mid, -1),
                                "Сравнение",
                                value + " > " + target + ": ответ левее mid. Отбрасываем mid и всё справа.");
                right = mid - 1;
                trace.vars(vars(left, right, -1, "—"))
                        .add(state(a, left, right, -1, -1),
                                "Сдвиг right",
                                "right = mid − 1 = " + right + ". В окне осталось " + count(left, right) + " элемент(ов).");
            }
        }

        trace.line(8)
                .var("результат", "-1")
                .add(state(a, left, right, -1, -1),
                        "Не найдено",
                        "left = " + left + " стало больше right = " + right + ". Элемента " + target
                                + " в массиве нет — возвращаем −1.");
        return trace.build();
    }
}
