package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Inputs;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;

import java.util.*;

/**
 * Word Ladder: BFS over the implicit graph where two words are adjacent if they differ in one
 * letter. Wildcard patterns make neighbour lookup O(L) instead of O(dictionary).
 */
public final class WordLadderVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            int ladderLength(String begin, String end, List<String> words) {
                Set<String> dict = new HashSet<>(words);
                if (!dict.contains(end)) return 0;
                Map<String, List<String>> patterns = new HashMap<>();
                dict.add(begin);
                for (String word : dict) {
                    for (int i = 0; i < word.length(); i++) {
                        String key = word.substring(0, i) + '*' + word.substring(i + 1);
                        patterns.computeIfAbsent(key, k -> new ArrayList<>()).add(word);
                    }
                }
                Deque<String> queue = new ArrayDeque<>();
                Set<String> visited = new HashSet<>();
                queue.add(begin);
                visited.add(begin);
                int steps = 1;
                while (!queue.isEmpty()) {
                    int size = queue.size();
                    for (int i = 0; i < size; i++) {
                        String word = queue.poll();
                        if (word.equals(end)) return steps;
                        for (int j = 0; j < word.length(); j++) {
                            String key = word.substring(0, j) + '*' + word.substring(j + 1);
                            for (String next : patterns.getOrDefault(key, List.of())) {
                                if (visited.add(next)) queue.add(next);
                            }
                        }
                    }
                    steps++;
                }
                return 0;
            }""";

    private static String wildcard(String word, int index) {
        return word.substring(0, index) + '*' + word.substring(index + 1);
    }

    private static List<String> reconstruct(Map<String, String> parent, String end) {
        List<String> path = new ArrayList<>();
        String current = end;
        while (current != null) {
            path.add(0, current);
            current = parent.get(current);
        }
        return path;
    }

    private static Scene render(String begin, String end, List<String> queue, List<String> explored,
                                List<String> added, int level, List<String> path, String note) {
        Scene.Table frontier = new Scene.Table(List.of("уровень", "в очереди"),
                List.of(List.of(String.valueOf(level), queue.isEmpty() ? "—" : String.join(", ", queue))),
                Set.of(), note);
        List<List<String>> exploredRows = new ArrayList<>();
        for (String word : explored) {
            exploredRows.add(List.of(word));
        }
        if (exploredRows.isEmpty()) {
            exploredRows.add(List.of("—"));
        }
        Scene.Table visitedTable = new Scene.Table(List.of("посещено"), exploredRows, Set.of(),
                "порядок извлечения");
        List<List<String>> pathRows = new ArrayList<>();
        for (int i = 0; i < path.size(); i++) {
            pathRows.add(List.of(String.valueOf(i + 1), path.get(i)));
        }
        if (pathRows.isEmpty()) {
            pathRows.add(List.of("—", "путь ещё не найден"));
        }
        Scene.Table pathTable = new Scene.Table(List.of("шаг", "слово"), pathRows, Set.of(),
                "begin=" + begin + " → end=" + end);
        List<Scene> parts = new ArrayList<>(List.of(frontier, visitedTable, pathTable));
        if (!added.isEmpty()) {
            List<List<String>> addedRows = new ArrayList<>();
            for (String word : added) {
                addedRows.add(List.of(word));
            }
            parts.add(new Scene.Table(List.of("новые соседи"), addedRows, Set.of(), ""));
        }
        return new Scene.Composite(parts, "");
    }

    @Override
    public String id() {
        return "word-ladder";
    }

    @Override
    public String title() {
        return "Word Ladder";
    }

    @Override
    public String category() {
        return "Graphs";
    }

    @Override
    public int level() {
        return 3;
    }

    @Override
    public String summary() {
        return "BFS по неявному графу слов: соседи находятся через wildcard-шаблоны (h*t → hot, hit). "
                + "Первый найденный путь — кратчайшая цепочка замен.";
    }

    @Override
    public String inputHint() {
        return "begin; end; слова через запятую — например: hit; cog; hot,dot,dog,lot,log,cog";
    }

    @Override
    public String defaultInput() {
        return "hit; cog; hot,dot,dog,lot,log,cog";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(N·L²) на построение шаблонов и BFS, где N — число слов, L — длина слова.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        String[] parts = Inputs.parts(input, 3);
        String begin = Inputs.word(parts[0]).toLowerCase();
        String end = Inputs.word(parts[1]).toLowerCase();
        List<String> words = new ArrayList<>();
        for (String word : Inputs.words(parts[2])) {
            words.add(word.toLowerCase());
        }
        if (begin.length() != end.length()) {
            throw new VisualizerInputException("begin и end должны быть одинаковой длины");
        }
        for (String word : words) {
            if (word.length() != begin.length()) {
                throw new VisualizerInputException("Все слова должны быть длины " + begin.length()
                        + ": " + word);
            }
        }
        Set<String> dictionary = new LinkedHashSet<>(words);
        if (!dictionary.contains(end)) {
            throw new VisualizerInputException("Слова end нет в словаре — цепочки не существует");
        }
        dictionary.add(begin);
        Map<String, List<String>> patterns = new HashMap<>();
        for (String word : dictionary) {
            for (int i = 0; i < word.length(); i++) {
                String key = wildcard(word, i);
                patterns.computeIfAbsent(key, k -> new ArrayList<>()).add(word);
            }
        }

        TraceBuilder<Scene> trace = new TraceBuilder<>();
        trace.line(2).var("begin", begin).var("end", end).var("слов", dictionary.size())
                .add(render(begin, end, List.of(), List.of(begin), List.of(), 1, List.of(),
                                "старт: очередь = [" + begin + "]"),
                        "Инициализация",
                        "Строим wildcard-индекс: для каждого слова все варианты с одной '*'. "
                                + "Например, hit → *it, h*t, hi*.");
        Deque<String> queue = new ArrayDeque<>();
        Set<String> visited = new HashSet<>();
        Map<String, String> parent = new HashMap<>();
        queue.add(begin);
        visited.add(begin);
        int level = 1;
        List<String> explored = new ArrayList<>();
        while (!queue.isEmpty()) {
            int size = queue.size();
            trace.line(8).var("уровень", level).var("в очереди", size)
                    .add(render(begin, end, new ArrayList<>(queue), explored, List.of(), level, List.of(),
                                    "уровень " + level + ": " + size + " слов"),
                            "Уровень BFS",
                            "Обрабатываем ровно " + size + " слов текущего уровня; их соседи попадут на "
                                    + "следующий. Это гарантирует кратчайший путь.");
            for (int i = 0; i < size; i++) {
                String word = queue.poll();
                trace.line(11).var("слово", word).var("уровень", level)
                        .add(render(begin, end, new ArrayList<>(queue), explored, List.of(), level,
                                        List.of(word), "извлекаем " + word),
                                "Извлечение",
                                "Берём \"" + word + "\". Если это end — путь найден.");
                if (word.equals(end)) {
                    List<String> path = reconstruct(parent, end);
                    trace.line(12).var("результат", level).var("путь", String.join(" → ", path))
                            .add(render(begin, end, new ArrayList<>(queue), explored, List.of(), level, path,
                                            "найдено: " + String.join(" → ", path)),
                                    "Кратчайший путь",
                                    "Длина цепочки: " + level + ". Путь: " + String.join(" → ", path) + ".");
                    return trace.build();
                }
                List<String> neighbours = new ArrayList<>();
                for (int j = 0; j < word.length(); j++) {
                    String key = wildcard(word, j);
                    for (String next : patterns.getOrDefault(key, List.of())) {
                        if (!next.equals(word) && visited.add(next)) {
                            queue.add(next);
                            parent.put(next, word);
                            neighbours.add(next);
                        }
                    }
                }
                explored.add(word);
                trace.line(19).var("слово", word).var("новые", neighbours.toString())
                        .var("посещено", visited.size())
                        .add(render(begin, end, new ArrayList<>(queue), explored, neighbours, level,
                                        List.of(word), neighbours.isEmpty()
                                                ? "новых соседей нет" : "добавили " + neighbours),
                                "Поиск соседей",
                                neighbours.isEmpty()
                                        ? "Все соседи уже посещены или их нет."
                                        : "Через шаблоны нашли " + neighbours + " и добавили в очередь.");
            }
            level++;
        }
        trace.line(23).var("результат", 0)
                .add(render(begin, end, List.of(), explored, List.of(), level, List.of(),
                                "очередь пуста — пути нет"),
                        "Пути нет", "Словарь исчерпан: от \"" + begin + "\" до \"" + end
                                + "\" добраться нельзя. Возвращаем 0.");
        return trace.build();
    }
}
