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
 * Min-heap built by insertions, then drained by extract-min, showing sift-up and sift-down.
 */
public final class HeapVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            void push(int value) {
                heap.add(value);
                int i = heap.size() - 1;
                while (i > 0 && heap.get(i) < heap.get((i - 1) / 2)) {
                    swap(i, (i - 1) / 2);
                    i = (i - 1) / 2;
                }
            }
            
            int poll() {
                int top = heap.get(0);
                heap.set(0, heap.remove(heap.size() - 1));
                siftDown(0);
                return top;
            }""";

    private static void swap(List<Integer> heap, int a, int b) {
        int tmp = heap.get(a);
        heap.set(a, heap.get(b));
        heap.set(b, tmp);
    }

    private static Scene render(List<Integer> heap, Set<Integer> active, String note) {
        int[] values = new int[heap.size()];
        for (int i = 0; i < values.length; i++) {
            values[i] = heap.get(i);
        }
        Set<Integer> activeCopy = new LinkedHashSet<>(active);
        return new Scene.Heap(values, activeCopy, note + " · размер " + values.length);
    }

    @Override
    public String id() {
        return "heap-priority-queue";
    }

    @Override
    public String title() {
        return "PriorityQueue: sift-up и sift-down";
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
        return "Бинарная куча в массиве: родитель i — это (i−1)/2. Вставка поднимает элемент вверх, "
                + "извлечение минимума опускает последний элемент вниз.";
    }

    @Override
    public String inputHint() {
        return "значения для вставки — например: 5, 3, 8, 1, 9, 2";
    }

    @Override
    public String defaultInput() {
        return "5, 3, 8, 1, 9, 2";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "push/poll — O(log n), peek — O(1), построение из n элементов — O(n).";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        int[] values = Inputs.ints(input);
        if (values.length == 0) {
            throw new VisualizerInputException("Нужен хотя бы один элемент");
        }
        if (values.length > 14) {
            throw new VisualizerInputException("Для визуализации используйте не более 14 элементов");
        }
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        List<Integer> heap = new ArrayList<>();
        trace.line(1).add(render(heap, Set.of(), "пустая куча"), "Инициализация",
                "Min-heap пуст. Свойство: значение родителя ≤ значений детей.");

        for (int value : values) {
            heap.add(value);
            int index = heap.size() - 1;
            trace.line(2).var("вставили", value).var("индекс", index)
                    .var("родитель", index == 0 ? "—" : heap.get((index - 1) / 2))
                    .add(render(heap, Set.of(index), "вставка " + value + " в конец массива"),
                            "Вставка",
                            "Новый элемент добавлен в конец — это сохраняет свойство полного дерева, "
                                    + "но может нарушить порядок. Поднимаем его вверх.");
            while (index > 0 && heap.get(index) < heap.get((index - 1) / 2)) {
                int parent = (index - 1) / 2;
                trace.line(4).var("i", index).var("parent", parent)
                        .add(render(heap, Set.of(index, parent),
                                        heap.get(index) + " < " + heap.get(parent) + " → swap"),
                                "Sift-up",
                                "Ребёнок " + heap.get(index) + " меньше родителя " + heap.get(parent)
                                        + " — меняем их местами.");
                swap(heap, index, parent);
                index = parent;
            }
            trace.line(7).add(render(heap, Set.of(index), "куча снова валидна"),
                    "Свойство восстановлено",
                    "Элемент " + value + " занял позицию " + index + ". Все родители не больше детей.");
        }

        List<Integer> drained = new ArrayList<>();
        while (!heap.isEmpty()) {
            int top = heap.get(0);
            drained.add(top);
            if (heap.size() == 1) {
                heap.remove(0);
                trace.line(12).var("извлекли", top).var("отсортировано", drained.toString())
                        .add(render(heap, Set.of(), "извлечён последний элемент"),
                                "Extract-min", "Куча опустела. Извлечённый порядок: " + drained + ".");
                break;
            }
            int last = heap.remove(heap.size() - 1);
            heap.set(0, last);
            trace.line(11).var("извлекли", top).var("в корне", last)
                    .add(render(heap, Set.of(0), "корень заменён на " + last),
                            "Extract-min",
                            "Минимум " + top + " извлечён. Последний элемент " + last
                                    + " поставлен в корень — теперь нужно опустить его вниз.");
            siftDown(heap, trace);
        }
        trace.line(13).var("порядок извлечения", drained.toString())
                .add(render(heap, Set.of(), "куча пуста"),
                        "Ответ", "Порядок извлечения из min-heap: " + drained + ".");
        return trace.build();
    }

    private void siftDown(List<Integer> heap, TraceBuilder<Scene> trace) {
        int index = 0;
        while (true) {
            int left = 2 * index + 1;
            int right = 2 * index + 2;
            if (left >= heap.size()) {
                break;
            }
            int smallest = left;
            if (right < heap.size() && heap.get(right) < heap.get(left)) {
                smallest = right;
            }
            if (heap.get(index) <= heap.get(smallest)) {
                break;
            }
            trace.line(15).var("i", index).var("ребёнок", smallest)
                    .add(render(heap, Set.of(index, smallest),
                                    heap.get(index) + " > " + heap.get(smallest) + " → swap"),
                            "Sift-down",
                            "Узел " + heap.get(index) + " больше меньшего ребёнка " + heap.get(smallest)
                                    + " — меняем их местами.");
            swap(heap, index, smallest);
            index = smallest;
        }
        trace.line(17).add(render(heap, Set.of(index), "свойство кучи восстановлено"),
                "Корень на месте", "Элемент " + heap.get(index) + " опустился на позицию " + index + ".");
    }

}
