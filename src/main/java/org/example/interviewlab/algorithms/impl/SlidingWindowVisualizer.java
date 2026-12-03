package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Inputs;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;
import org.example.interviewlab.visualization.Scenes;

import java.util.*;

/**
 * Variable-size sliding window over a string, with the last-index map driving left jumps.
 */
public final class SlidingWindowVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            int lengthOfLongestSubstring(String s) {
                Map<Character, Integer> last = new HashMap<>();
                int left = 0, best = 0;
                for (int right = 0; right < s.length(); right++) {
                    char c = s.charAt(right);
                    if (last.containsKey(c) && last.get(c) >= left) {
                        left = last.get(c) + 1;
                    }
                    last.put(c, right);
                    best = Math.max(best, right - left + 1);
                }
                return best;
            }""";

    private static java.util.Map<String, Object> vars(int left, int right, int best, String last) {
        java.util.Map<String, Object> map = new java.util.LinkedHashMap<>();
        map.put("left", left);
        if (right >= 0) {
            map.put("right", right);
        }
        map.put("best", best);
        map.put("lastIndex", last);
        return map;
    }

    private static Scene render(String s, int[] codes, int left, int right, int repeated,
                                int best, int bestStart, String note) {
        Set<Integer> active = new LinkedHashSet<>();
        Set<Integer> secondary = new LinkedHashSet<>();
        Set<Integer> muted = new LinkedHashSet<>();
        if (right >= 0) {
            active.add(right);
        }
        if (repeated >= 0) {
            secondary.add(repeated);
        }
        for (int i = 0; i < codes.length; i++) {
            if (right >= 0 && (i < left || i > right)) {
                muted.add(i);
            }
        }
        List<Scene.Pointer> pointers = new ArrayList<>();
        if (right >= 0) {
            pointers.add(Scenes.ptr("left", left));
            pointers.add(Scenes.ptr("right", right, Scene.Style.SECONDARY));
        }
        List<Scene.Span> spans = new ArrayList<>();
        if (right >= left) {
            spans.add(Scenes.span(left, right, "окно", Scene.Style.ACTIVE));
        }
        Scene.Array array = Scenes.chars(s, note, pointers, active, secondary, muted, spans);
        Scene.Array bestArray = new Scene.Array(
                best > 0 ? java.util.Arrays.copyOfRange(codes, bestStart, bestStart + best) : new int[0],
                best > 0 ? bestText(s, bestStart, best) : new String[0],
                List.of(), Set.of(), Set.of(), Set.of(), List.of(),
                "лучшая найденная подстрока: " + (best > 0 ? s.substring(bestStart, bestStart + best) : "—"));
        return new Scene.Composite(List.of(array, bestArray), "");
    }

    private static String[] bestText(String s, int start, int length) {
        String[] result = new String[length];
        for (int i = 0; i < length; i++) {
            result[i] = s.substring(start + i, start + i + 1);
        }
        return result;
    }

    @Override
    public String id() {
        return "sliding-window";
    }

    @Override
    public String title() {
        return "Sliding Window: подстрока без повторов";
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
        return "Окно [left, right] всегда содержит уникальные символы. При повторе left прыгает "
                + "за предыдущее вхождение — это и есть O(n) вместо перебора всех подстрок.";
    }

    @Override
    public String inputHint() {
        return "строка — например: abcabcbb";
    }

    @Override
    public String defaultInput() {
        return "abcabcbb";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(n) время, O(k) память, где k — размер алфавита.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        String s = Inputs.word(input);
        if (s.isEmpty()) {
            throw new VisualizerInputException("Нужна непустая строка");
        }
        if (s.length() > 40) {
            throw new VisualizerInputException("Для визуализации используйте строку не длиннее 40 символов");
        }
        int[] codes = new int[s.length()];
        for (int i = 0; i < s.length(); i++) {
            codes[i] = s.charAt(i);
        }

        TraceBuilder<Scene> trace = new TraceBuilder<>();
        Map<Character, Integer> last = new HashMap<>();
        int left = 0;
        int best = 0;
        int bestStart = 0;

        trace.line(2).vars(vars(left, -1, best, "{}"))
                .add(render(s, codes, left, -1, -1, best, bestStart, "старт"),
                        "Инициализация",
                        "Окно пусто: left = 0. lastIndex хранит последнюю позицию каждого символа.");

        for (int right = 0; right < s.length(); right++) {
            char c = s.charAt(right);
            trace.line(4).vars(vars(left, right, best, last.toString()))
                    .var("символ", c)
                    .add(render(s, codes, left, right, -1, best, bestStart,
                                    "читаем '" + c + "'"),
                            "Расширение окна",
                            "right = " + right + ", символ '" + c + "'. Проверяем, был ли он уже в окне.");
            Integer previous = last.get(c);
            if (previous != null && previous >= left) {
                int newLeft = previous + 1;
                trace.line(6).var("previous", previous).var("left", newLeft)
                        .add(render(s, codes, left, right, previous, best, bestStart,
                                        "повтор на позиции " + previous),
                                "Сжатие окна",
                                "'" + c + "' уже был на позиции " + previous + " внутри окна. "
                                        + "Сдвигаем left на " + newLeft + ", чтобы исключить повтор.");
                left = newLeft;
            }
            last.put(c, right);
            int length = right - left + 1;
            if (length > best) {
                best = length;
                bestStart = left;
            }
            trace.line(9).vars(vars(left, right, best, last.toString()))
                    .var("длина окна", length)
                    .add(render(s, codes, left, right, -1, best, bestStart,
                                    "окно длины " + length + ", лучшая длина " + best),
                            "Состояние окна",
                            "Текущее окно [" + left + ".." + right + "] = \"" + s.substring(left, right + 1)
                                    + "\" длины " + length + ". Лучший результат: " + best + ".");
        }
        trace.line(11).var("результат", best)
                .add(render(s, codes, bestStart, s.length() - 1, -1, best, bestStart,
                                "лучшая подстрока \"" + s.substring(bestStart, bestStart + best) + "\""),
                        "Ответ",
                        "Максимальная длина подстроки без повторов — " + best + ".");
        return trace.build();
    }
}
