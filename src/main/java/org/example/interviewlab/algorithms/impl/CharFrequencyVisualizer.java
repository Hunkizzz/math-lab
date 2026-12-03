package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Inputs;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;

import java.util.*;

/**
 * Frequency map for word-composition tasks: can the first word be assembled from the second?
 * With equal lengths the same trace also verifies an anagram.
 */
public final class CharFrequencyVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            boolean canConstruct(String word, String letters) {
                int[] count = new int[26];
                for (char c : letters.toCharArray()) count[c - 'a']++;
                for (char c : word.toCharArray()) {
                    if (--count[c - 'a'] < 0) return false;
                }
                return true;
            }""";

    private static Scene render(Map<Character, Integer> counts, Character active,
                                String letters, String word, String note) {
        List<String> headers = List.of("буква", "остаток", "в наборе", "в слове");
        List<List<String>> rows = new ArrayList<>();
        List<Character> keys = new ArrayList<>(counts.keySet());
        for (char c : word.toCharArray()) {
            if (!keys.contains(c)) {
                keys.add(c);
            }
        }
        keys.sort(Character::compare);
        int activeRow = -1;
        for (int i = 0; i < keys.size(); i++) {
            char c = keys.get(i);
            if (active != null && active == c) {
                activeRow = i;
            }
            rows.add(List.of(String.valueOf(c), String.valueOf(counts.getOrDefault(c, 0)),
                    String.valueOf(count(letters, c)), String.valueOf(count(word, c))));
        }
        Set<Integer> highlighted = new LinkedHashSet<>();
        if (activeRow >= 0) {
            highlighted.add(activeRow);
        }
        Scene.Table table = new Scene.Table(headers, rows, highlighted, "частоты символов");
        return new Scene.Composite(List.of(table,
                new Scene.Text(note + " · word=\"" + word + "\" letters=\"" + letters + "\"", "")), "");
    }

    private static int count(String text, char c) {
        int total = 0;
        for (char current : text.toCharArray()) {
            if (current == c) {
                total++;
            }
        }
        return total;
    }

    @Override
    public String id() {
        return "char-frequency";
    }

    @Override
    public String title() {
        return "Char Frequency: anagram / construct word";
    }

    @Override
    public String category() {
        return "Strings & Words";
    }

    @Override
    public int level() {
        return 1;
    }

    @Override
    public String summary() {
        return "Считаем частоты букв набора и вычитаем их по мере сборки слова. "
                + "Если счётчик уходит в минус — слово собрать нельзя; при равной длине это же и проверка анаграммы.";
    }

    @Override
    public String inputHint() {
        return "слово; набор букв — например: listen; silent (анаграмма), или cat; tace (сборка)";
    }

    @Override
    public String defaultInput() {
        return "listen; silent";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(n + m) время, O(k) память, где k — размер алфавита.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        String[] parts = Inputs.parts(input, 2);
        String word = Inputs.word(parts[0]).toLowerCase();
        String letters = Inputs.word(parts[1]).toLowerCase();
        if (word.isEmpty() || letters.isEmpty()) {
            throw new VisualizerInputException("Обе строки должны быть непустыми");
        }
        Map<Character, Integer> counts = new TreeMap<>();
        for (char c : letters.toCharArray()) {
            counts.merge(c, 1, Integer::sum);
        }
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        trace.line(2).var("word", word).var("letters", letters)
                .add(render(counts, null, letters, word, "частоты набора букв"),
                        "Частоты",
                        "Строим карту частот для \"" + letters + "\". Каждую букву можно использовать "
                                + "столько раз, сколько она встречается.");
        for (int i = 0; i < word.length(); i++) {
            char c = word.charAt(i);
            int available = counts.getOrDefault(c, 0);
            trace.line(4).var("буква", c).var("осталось", available)
                    .add(render(counts, c, letters, word, "берём '" + c + "', доступно " + available),
                            "Сборка слова",
                            "Для символа '" + c + "' проверяем остаток в наборе: " + available + ".");
            if (available <= 0) {
                trace.line(5).var("результат", false)
                        .add(render(counts, c, letters, word, "не хватает '" + c + "'"),
                                "Недостаточно букв",
                                "Нужен ещё один символ '" + c + "', но в наборе он закончился — "
                                        + "слово собрать нельзя.");
                return trace.build();
            }
            counts.put(c, available - 1);
            trace.line(4).vars(Map.of("буква", c, "осталось", available - 1))
                    .add(render(counts, c, letters, word, "'" + c + "' израсходована"),
                            "Вычитание",
                            "Использовали '" + c + "', осталось " + (available - 1) + ".");
        }
        boolean anagram = word.length() == letters.length();
        trace.line(7).var("результат", true).var("анаграмма", anagram)
                .add(render(counts, null, letters, word,
                                anagram ? "все буквы израсходованы — анаграмма" : "слово собрано"),
                        "Ответ",
                        anagram ? "Длины равны и все частоты израсходованы → это анаграмма."
                                : "Слово можно собрать из набора букв.");
        return trace.build();
    }
}
