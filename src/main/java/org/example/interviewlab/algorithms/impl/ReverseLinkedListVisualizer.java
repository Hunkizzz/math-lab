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
 * Iterative linked-list reversal.
 *
 * <p>The node array is drawn in its original order and a separate table shows the real
 * {@code next} pointers, so the arrows never lie about the list structure.</p>
 */
public final class ReverseLinkedListVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            ListNode reverseList(ListNode head) {
                ListNode prev = null;
                ListNode curr = head;
                while (curr != null) {
                    ListNode next = curr.next;
                    curr.next = prev;
                    prev = curr;
                    curr = next;
                }
                return prev;
            }""";

    private static java.util.Map<String, Object> vars(int prev, int curr, int next) {
        java.util.Map<String, Object> map = new java.util.LinkedHashMap<>();
        map.put("prev", prev == -1 ? "null" : prev);
        map.put("curr", curr == -1 ? "null" : curr);
        map.put("next", next == -1 ? "null" : next);
        return map;
    }

    private static Scene render(int[] values, int[] next, int prev, int curr, int nxt, String note) {
        Set<Integer> active = new LinkedHashSet<>();
        if (curr >= 0) {
            active.add(curr);
        }
        Set<Integer> secondary = new LinkedHashSet<>();
        if (prev >= 0) {
            secondary.add(prev);
        }
        List<Scene.Pointer> pointers = new ArrayList<>();
        if (curr >= 0) {
            pointers.add(Scenes.ptr("curr", curr));
        }
        if (prev >= 0) {
            pointers.add(Scenes.ptr("prev", prev, Scene.Style.SECONDARY));
        }
        if (nxt >= 0) {
            pointers.add(Scenes.ptr("next", nxt, Scene.Style.MUTED));
        }
        Scene.Array array = new Scene.Array(values, null, pointers, active, secondary, Set.of(), List.of(), note);

        List<String> headers = List.of("узел", "значение", "next");
        List<List<String>> rows = new ArrayList<>();
        for (int i = 0; i < values.length; i++) {
            String nextText = next[i] == -1 ? "null" : String.valueOf(next[i]);
            rows.add(List.of(String.valueOf(i), String.valueOf(values[i]), nextText));
        }
        Scene.Table table = new Scene.Table(headers, rows, Set.of(Math.max(0, curr)),
                "фактические next-ссылки (null = конец списка)");
        return new Scene.Composite(List.of(array, table), "");
    }

    @Override
    public String id() {
        return "reverse-linked-list";
    }

    @Override
    public String title() {
        return "Reverse Linked List";
    }

    @Override
    public String category() {
        return "Linked Lists";
    }

    @Override
    public int level() {
        return 1;
    }

    @Override
    public String summary() {
        return "Три указателя prev/curr/next и перестановка ссылок на каждом шаге. "
                + "Таблица next[] показывает фактические ссылки, а не исходный порядок.";
    }

    @Override
    public String inputHint() {
        return "значения узлов — например: [1, 2, 3, 4, 5]";
    }

    @Override
    public String defaultInput() {
        return "[1, 2, 3, 4, 5]";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(n) время, O(1) дополнительной памяти.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        int[] values = Inputs.ints(input);
        if (values.length == 0) {
            throw new VisualizerInputException("Нужен хотя бы один узел");
        }
        int n = values.length;
        int[] next = new int[n];
        for (int i = 0; i < n; i++) {
            next[i] = i + 1 < n ? i + 1 : -1;
        }

        TraceBuilder<Scene> trace = new TraceBuilder<>();
        int prev = -1;
        int curr = 0;

        trace.line(1).vars(vars(prev, curr, -1)).call("reverseList(head=" + values[0] + ")")
                .add(render(values, next, prev, curr, -1, "старт"),
                        "Инициализация",
                        "prev = null, curr = head. Пока curr не null, будем переворачивать ссылку.");

        int steps = 0;
        while (curr != -1) {
            int nxt = next[curr];
            trace.line(4).vars(vars(prev, curr, nxt)).counter("итераций", ++steps)
                    .call("reverseList", "while curr=" + values[curr])
                    .add(render(values, next, prev, curr, nxt, "запоминаем next"),
                            "Шаг 1: сохранить next",
                            "next = curr.next = " + (nxt == -1 ? "null" : String.valueOf(values[nxt]))
                                    + ". Без этого мы потеряем остаток списка после перезаписи ссылки.");
            next[curr] = prev;
            trace.line(5).vars(vars(prev, curr, nxt))
                    .add(render(values, next, prev, curr, nxt, "curr.next = prev"),
                            "Шаг 2: развернуть ссылку",
                            "curr.next теперь указывает на " + (prev == -1 ? "null" : String.valueOf(values[prev]))
                                    + ". Список разбит на перевёрнутую часть и остаток.");
            prev = curr;
            curr = nxt;
            trace.line(7).vars(vars(prev, curr, -1))
                    .add(render(values, next, prev, curr, -1, "сдвиг указателей"),
                            "Шаг 3: сдвинуть prev и curr",
                            "prev = " + values[prev] + ", curr = "
                                    + (curr == -1 ? "null → конец" : String.valueOf(values[curr]))
                                    + ". Перевёрнутая часть выросла на один узел.");
        }
        trace.line(9).vars(vars(prev, curr, -1))
                .add(render(values, next, prev, -1, -1, "новая голова: " + values[prev]),
                        "Ответ",
                        "curr стал null, prev — новый head. Список развёрнут за один проход.");
        return trace.build();
    }
}
