package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Inputs;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;

import java.util.*;

/**
 * Monotonic stack: daily temperatures with the stack of unresolved days.
 */
public final class MonotonicStackVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            int[] dailyTemperatures(int[] temps) {
                int[] answer = new int[temps.length];
                Deque<Integer> stack = new ArrayDeque<>();
                for (int i = 0; i < temps.length; i++) {
                    while (!stack.isEmpty() && temps[stack.peek()] < temps[i]) {
                        int day = stack.pop();
                        answer[day] = i - day;
                    }
                    stack.push(i);
                }
                return answer;
            }""";

    private static Scene render(int[] temps, int[] answer, int active, Deque<Integer> stack,
                                Set<Integer> justResolved, String note) {
        Set<Integer> activeSet = new LinkedHashSet<>();
        if (active >= 0) {
            activeSet.add(active);
        }
        Set<Integer> secondary = new LinkedHashSet<>(stack);
        secondary.addAll(justResolved);

        List<Scene.Pointer> pointers = new ArrayList<>();
        if (active >= 0) {
            pointers.add(org.example.interviewlab.visualization.Scenes.ptr("i", active));
        }
        Scene.Array array = new Scene.Array(temps, null, pointers, activeSet, secondary, Set.of(),
                List.of(), note);

        List<String> stackTopFirst = new ArrayList<>();
        for (int index : stack) {
            stackTopFirst.add(index + " (" + temps[index] + ")");
        }
        Scene.StackQueue stackScene = new Scene.StackQueue(stackTopFirst, List.of(),
                stackTopFirst.isEmpty() ? null : 0, null,
                "Стек дней (top сверху)", "", "");

        List<List<String>> rows = new ArrayList<>();
        for (int i = 0; i < answer.length; i++) {
            rows.add(List.of(String.valueOf(i), String.valueOf(temps[i]), String.valueOf(answer[i])));
        }
        Scene.Table table = new Scene.Table(List.of("день", "temp", "ждём"), rows,
                active >= 0 ? Set.of(active) : Set.of(), "ответы");
        return new Scene.Composite(List.of(array, stackScene, table), "");
    }

    @Override
    public String id() {
        return "monotonic-stack";
    }

    @Override
    public String title() {
        return "Monotonic Stack: Daily Temperatures";
    }

    @Override
    public String category() {
        return "Stack & Queue";
    }

    @Override
    public int level() {
        return 2;
    }

    @Override
    public String summary() {
        return "Стек хранит дни, для которых ещё не найдено тёплое будущее. Как только приходит "
                + "температура выше, все меньшие дни выталкиваются и получают ответ.";
    }

    @Override
    public String inputHint() {
        return "температуры — например: 73, 74, 75, 71, 69, 72, 76, 73";
    }

    @Override
    public String defaultInput() {
        return "73, 74, 75, 71, 69, 72, 76, 73";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(n) время (каждый индекс входит и выходит из стека один раз), O(n) память.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        int[] temps = Inputs.ints(input);
        if (temps.length == 0) {
            throw new VisualizerInputException("Нужен непустой массив температур");
        }
        int[] answer = new int[temps.length];
        Deque<Integer> stack = new ArrayDeque<>();
        TraceBuilder<Scene> trace = new TraceBuilder<>();

        trace.line(2).var("stack", "[]")
                .add(render(temps, answer, -1, stack, Set.of(), "старт"),
                        "Инициализация",
                        "Стек пуст, ответы нулевые. Идём по дням слева направо.");

        for (int i = 0; i < temps.length; i++) {
            trace.line(4).var("i", i).var("temp", temps[i])
                    .add(render(temps, answer, i, stack, Set.of(), "день " + i + ": " + temps[i]),
                            "Новый день",
                            "Температура " + temps[i] + ". Проверяем, для кого она является «тёплым будущим».");
            List<Integer> popped = new ArrayList<>();
            while (!stack.isEmpty() && temps[stack.peek()] < temps[i]) {
                int day = stack.pop();
                answer[day] = i - day;
                popped.add(day);
                trace.line(6).var("день", day).var("ждёт", i - day + " дн.")
                        .var("stack", stack.toString())
                        .add(render(temps, answer, i, stack, Set.of(day), "pop " + day + " → ответ " + answer[day]),
                                "Выталкивание",
                                "День " + day + " (" + temps[day] + ") наконец дождался " + temps[i]
                                        + " через " + answer[day] + " дн.");
            }
            stack.push(i);
            trace.line(9).var("stack", stack.toString())
                    .add(render(temps, answer, i, stack, Set.copyOf(new LinkedHashSet<>(popped)),
                                    "push " + i),
                            "Push в стек",
                            "День " + i + " помещён в стек: для него тёплого дня пока нет. "
                                    + "Стек хранит индексы в порядке убывания температур.");
        }
        trace.line(11).var("ответ", java.util.Arrays.toString(answer))
                .add(render(temps, answer, -1, stack, Set.of(), "готово"),
                        "Ответ", "Дни ожидания: " + java.util.Arrays.toString(answer) + ".");
        return trace.build();
    }
}
