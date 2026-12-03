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
 * KMP: prefix function construction and the actual search with fallback.
 */
public final class KmpVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            int strStr(String text, String pattern) {
                if (pattern.isEmpty()) return 0;
                int[] pi = new int[pattern.length()];
                for (int i = 1, j = 0; i < pattern.length(); i++) {
                    while (j > 0 && pattern.charAt(i) != pattern.charAt(j)) j = pi[j - 1];
                    if (pattern.charAt(i) == pattern.charAt(j)) j++;
                    pi[i] = j;
                }
                for (int i = 0, j = 0; i < text.length(); i++) {
                    while (j > 0 && text.charAt(i) != pattern.charAt(j)) j = pi[j - 1];
                    if (text.charAt(i) == pattern.charAt(j)) j++;
                    if (j == pattern.length()) return i - j + 1;
                }
                return -1;
            }""";

    private static Scene render(String text, String pattern, int[] pi, int textPos, int patternPos,
                                int matched, String note) {
        List<Scene.Pointer> textPointers = new ArrayList<>();
        if (textPos >= 0) {
            textPointers.add(Scenes.ptr("i", textPos));
        }
        Set<Integer> textActive = new LinkedHashSet<>();
        if (textPos >= 0) {
            textActive.add(textPos);
        }
        Scene.Array textArray = Scenes.chars(text, "текст", textPointers, textActive, Set.of(), Set.of(),
                List.of());
        List<Scene.Pointer> patternPointers = new ArrayList<>();
        if (patternPos >= 0) {
            patternPointers.add(Scenes.ptr("i", patternPos));
        }
        Set<Integer> patternActive = new LinkedHashSet<>();
        if (patternPos >= 0) {
            patternActive.add(patternPos);
        }
        Scene.Array patternArray = Scenes.chars(pattern, "шаблон", patternPointers, patternActive,
                Set.of(), Set.of(), List.of());
        List<List<String>> rows = new ArrayList<>();
        for (int i = 0; i < pi.length; i++) {
            rows.add(List.of(String.valueOf(i), String.valueOf(pattern.charAt(i)), String.valueOf(pi[i])));
        }
        Scene.Table piTable = new Scene.Table(List.of("i", "char", "pi"), rows,
                Set.of(), "префикс-функция");
        return new Scene.Composite(List.of(textArray, patternArray, piTable), note
                + (matched > 0 ? " · совпало " + matched : ""));
    }

    @Override
    public String id() {
        return "kmp";
    }

    @Override
    public String title() {
        return "KMP: поиск подстроки";
    }

    @Override
    public String category() {
        return "Strings & Words";
    }

    @Override
    public int level() {
        return 3;
    }

    @Override
    public String summary() {
        return "Префикс-функция говорит, насколько можно сдвинуть шаблон без потери совпадения. "
                + "Указатель текста не откатывается назад — поэтому O(n+m).";
    }

    @Override
    public String inputHint() {
        return "текст; шаблон — например: abxabcabcaby; abcaby";
    }

    @Override
    public String defaultInput() {
        return "abxabcabcaby; abcaby";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(n + m) время, O(m) память на префикс-функцию.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        String[] parts = Inputs.parts(input, 2);
        String text = Inputs.word(parts[0]);
        String pattern = Inputs.word(parts[1]);
        if (pattern.isEmpty()) {
            throw new VisualizerInputException("Шаблон не должен быть пустым");
        }
        if (text.length() > 40 || pattern.length() > 20) {
            throw new VisualizerInputException("Для визуализации: текст ≤ 40, шаблон ≤ 20 символов");
        }
        int[] pi = new int[pattern.length()];
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        trace.line(2).var("text", text).var("pattern", pattern)
                .add(render(text, pattern, pi, -1, -1, -1, "старт"),
                        "Инициализация",
                        "Сначала строим префикс-функцию шаблона: pi[i] — длина наибольшего собственного "
                                + "префикса, равного суффиксу pattern[0..i].");
        for (int i = 1, j = 0; i < pattern.length(); i++) {
            while (j > 0 && pattern.charAt(i) != pattern.charAt(j)) {
                trace.line(5).var("i", i).var("j", j).var("откат", pi[j - 1])
                        .add(render(text, pattern, pi, -1, i, j,
                                        "несовпадение: j = pi[" + (j - 1) + "] = " + pi[j - 1]),
                                "Откат j",
                                "pattern[" + i + "] != pattern[" + j + "] — откатываем j к pi[j−1] = "
                                        + pi[j - 1] + ".");
                j = pi[j - 1];
            }
            if (pattern.charAt(i) == pattern.charAt(j)) {
                j++;
            }
            pi[i] = j;
            trace.line(8).var("pi[" + i + "]", j)
                    .add(render(text, pattern, pi, -1, i, j,
                                    "pi[" + i + "] = " + j),
                            "Префикс-функция",
                            "Для позиции " + i + " длина префикса-суффикса = " + j + ".");
        }
        trace.add(render(text, pattern, pi, -1, -1, -1, "префикс-функция построена"),
                "Готово к поиску",
                "pi = " + java.util.Arrays.toString(pi) + ". Теперь идём по тексту без откатов.");
        for (int i = 0, j = 0; i < text.length(); i++) {
            while (j > 0 && text.charAt(i) != pattern.charAt(j)) {
                trace.line(12).var("i", i).var("j", j)
                        .add(render(text, pattern, pi, i, -1, j,
                                        "несовпадение в тексте: откат j"),
                                "Откат в тексте",
                                "text[" + i + "] != pattern[" + j + "] — используем pi, чтобы не "
                                        + "начинать поиск заново.");
                j = pi[j - 1];
            }
            if (text.charAt(i) == pattern.charAt(j)) {
                j++;
            }
            trace.line(14).var("i", i).var("совпало", j)
                    .add(render(text, pattern, pi, i, -1, j,
                                    "совпало " + j + " из " + pattern.length()),
                            "Сравнение",
                            "Совпало символов: " + j + ".");
            if (j == pattern.length()) {
                int at = i - j + 1;
                trace.line(15).var("найдено", at)
                        .add(render(text, pattern, pi, at, -1, j, "найдено на позиции " + at),
                                "Найдено", "Шаблон найден с индекса " + at + ".");
                return trace.build();
            }
        }
        trace.line(17).var("результат", -1)
                .add(render(text, pattern, pi, -1, -1, -1, "не найдено"),
                        "Не найдено", "Шаблон отсутствует в тексте.");
        return trace.build();
    }
}
