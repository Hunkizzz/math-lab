package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Inputs;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;
import org.example.interviewlab.visualization.Scenes;

import java.util.*;

/**
 * Valid parentheses: the stack contents after every character are the visualisation.
 */
public final class ValidParenthesesVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            boolean isValid(String s) {
                Deque<Character> stack = new ArrayDeque<>();
                for (char c : s.toCharArray()) {
                    if (c == '(' || c == '[' || c == '{') {
                        stack.push(c);
                    } else {
                        if (stack.isEmpty()) return false;
                        char open = stack.pop();
                        if (!matches(open, c)) return false;
                    }
                }
                return stack.isEmpty();
            }""";

    private static boolean matches(char open, char close) {
        return open == '(' && close == ')' || open == '[' && close == ']' || open == '{' && close == '}';
    }

    private static String stackString(Deque<Character> stack) {
        List<String> parts = new ArrayList<>();
        for (char c : stack) {
            parts.add(String.valueOf(c));
        }
        return parts.toString();
    }

    private static Scene render(String s, int index, Deque<Character> stack, String note) {
        Set<Integer> active = new LinkedHashSet<>();
        if (index >= 0 && index < s.length()) {
            active.add(index);
        }
        List<Scene.Pointer> pointers = new ArrayList<>();
        if (index >= 0 && index < s.length()) {
            pointers.add(Scenes.ptr("i", index));
        }
        Scene.Array chars = Scenes.chars(s, note, pointers, active, Set.of(), Set.of(), List.of());

        List<String> stackTopFirst = new ArrayList<>();
        for (char c : stack) {
            stackTopFirst.add(String.valueOf(c));
        }
        Scene.StackQueue stackScene = new Scene.StackQueue(
                stackTopFirst,
                List.of(),
                stack.isEmpty() ? null : 0,
                null,
                "Стек (вершина сверху)",
                "",
                stack.isEmpty() ? "стек пуст" : "вершина: " + stack.peek());
        return new Scene.Composite(List.of(chars, stackScene), "");
    }

    @Override
    public String id() {
        return "valid-parentheses";
    }

    @Override
    public String title() {
        return "Valid Parentheses";
    }

    @Override
    public String category() {
        return "Stack & Queue";
    }

    @Override
    public int level() {
        return 1;
    }

    @Override
    public String summary() {
        return "Стек хранит открывающие скобки; закрывающая обязана совпасть с вершиной. "
                + "Видно, как преждевременная закрывающая или непустой стек в конце дают false.";
    }

    @Override
    public String inputHint() {
        return "строка из скобок ()[]{} — например: {[()]}";
    }

    @Override
    public String defaultInput() {
        return "{[()]}";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(n) время, O(n) память в худшем случае.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        String s = Inputs.word(input);
        if (s.isEmpty()) {
            throw new VisualizerInputException("Нужна непустая строка из скобок");
        }
        for (char c : s.toCharArray()) {
            if ("()[]{}".indexOf(c) < 0) {
                throw new VisualizerInputException("Допустимы только символы ()[]{} — найдено '" + c + "'");
            }
        }

        TraceBuilder<Scene> trace = new TraceBuilder<>();
        Deque<Character> stack = new ArrayDeque<>();
        trace.line(1).var("stack", "[]")
                .add(render(s, 0, stack, "старт"),
                        "Инициализация",
                        "Стек пуст. Открывающие скобки будем класть в стек, закрывающие — сверять с вершиной.");

        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            boolean open = "([{".indexOf(c) >= 0;
            trace.line(3).var("i", i).var("символ", c).var("stack", stackString(stack))
                    .counter("символов", i + 1)
                    .add(render(s, i, stack, "читаем '" + c + "'"),
                            "Чтение символа",
                            "Символ '" + c + "' " + (open ? "открывающий" : "закрывающий") + ".");
            if (open) {
                stack.push(c);
                trace.line(4).var("stack", stackString(stack))
                        .add(render(s, i, stack, "push '" + c + "'"),
                                "Push в стек",
                                "Открывающая скобка '" + c + "' ждёт свою пару. Верхушка стека: " + stack.peek() + ".");
            } else {
                if (stack.isEmpty()) {
                    trace.line(6).var("результат", false)
                            .add(render(s, i, stack, "стек пуст"),
                                    "Ошибка: лишняя закрывающая",
                                    "Пришла '" + c + "', но стек пуст — значит, этой скобке нечего закрывать.");
                    return trace.build();
                }
                char top = stack.peek();
                if (!matches(top, c)) {
                    trace.line(8).var("вершина", top).var("результат", false)
                            .add(render(s, i, stack, "несовпадение: " + top + " vs " + c),
                                    "Ошибка: несовпадение",
                                    "Вершина стека '" + top + "', а пришла '" + c + "'. Пары не совпадают.");
                    return trace.build();
                }
                stack.pop();
                trace.line(8).var("stack", stackString(stack))
                        .add(render(s, i, stack, "pop '" + top + "' ↔ '" + c + "'"),
                                "Совпадение, pop",
                                "'" + c + "' закрывает '" + top + "'. Снимаем вершину со стека.");
            }
        }
        boolean valid = stack.isEmpty();
        trace.line(12).var("результат", valid)
                .add(render(s, s.length() - 1, stack, valid ? "стек пуст" : "остались открытые скобки"),
                        "Проверка конца",
                        valid ? "Стек пуст — все скобки закрыты корректно."
                                : "Остались незакрытые скобки: " + stackString(stack) + ".");
        return trace.build();
    }
}
