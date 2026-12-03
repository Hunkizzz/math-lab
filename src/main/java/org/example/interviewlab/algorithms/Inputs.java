package org.example.interviewlab.algorithms;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Lenient parsers for the free-text input box.
 *
 * <p>Learners type things like {@code [2, 4, 7]; 15} or {@code 2 4 7 | 15}. Accepting several
 * separators keeps experiments fast without introducing a full expression language.</p>
 */
public final class Inputs {

    private Inputs() {
    }

    public static String[] parts(String input, int expected) {
        String[] parts = input.split("[;|]");
        if (expected > 0 && parts.length < expected) {
            throw new AbstractVisualizer.VisualizerInputException(
                    "Ожидалось " + expected + " части ввода, разделённые ';'. Получено: " + input);
        }
        return Arrays.stream(parts).map(String::strip).toArray(String[]::new);
    }

    public static int integer(String text) {
        try {
            return Integer.parseInt(text.strip().replace("_", ""));
        } catch (NumberFormatException e) {
            throw new AbstractVisualizer.VisualizerInputException("Ожидалось целое число, получено: " + text);
        }
    }

    public static int[] ints(String text) {
        String cleaned = text.strip()
                .replaceAll("^\\[", "")
                .replaceAll("]$", "")
                .replace("(", "")
                .replace(")", "");
        if (cleaned.isBlank() || cleaned.equals("[]")) {
            return new int[0];
        }
        String[] tokens = cleaned.split("[,;\\s]+");
        List<Integer> values = new ArrayList<>(tokens.length);
        for (String token : tokens) {
            if (token.isBlank()) {
                continue;
            }
            values.add(integer(token));
        }
        int[] result = new int[values.size()];
        for (int i = 0; i < result.length; i++) {
            result[i] = values.get(i);
        }
        return result;
    }

    public static String word(String text) {
        String value = text.strip();
        if (value.length() >= 2 && (value.startsWith("\"") && value.endsWith("\"")
                || value.startsWith("'") && value.endsWith("'"))) {
            value = value.substring(1, value.length() - 1);
        }
        return value;
    }

    public static String[] words(String text) {
        String value = word(text);
        if (value.isBlank()) {
            return new String[0];
        }
        return value.split("[,\\s]+");
    }

    public static String[] lines(String text) {
        return Arrays.stream(text.split("[;\\n]")).map(String::strip).filter(s -> !s.isEmpty()).toArray(String[]::new);
    }

    public static int[][] grid(String text) {
        String[] rows = lines(text);
        int maxCols = 0;
        List<int[]> parsed = new ArrayList<>();
        for (String row : rows) {
            if (!row.matches("[0-9#.\\-,\\s]+")) {
                throw new AbstractVisualizer.VisualizerInputException("Сетка должна содержать цифры/точки: " + row);
            }
            String normalized = row.replace("[", "").replace("]", "").replace(" ", "");
            int[] cells = new int[normalized.length()];
            for (int i = 0; i < cells.length; i++) {
                char ch = normalized.charAt(i);
                cells[i] = ch == '1' || ch == '#' ? 1 : 0;
            }
            parsed.add(cells);
            maxCols = Math.max(maxCols, cells.length);
        }
        int[][] result = new int[parsed.size()][maxCols];
        for (int i = 0; i < parsed.size(); i++) {
            result[i] = parsed.get(i);
        }
        return result;
    }

    /**
     * Parses a matrix literal such as {@code [[1,2],[3,4]]}.
     */
    public static int[][] matrix(String text) {
        List<int[]> rows = new ArrayList<>();
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("\\[([^\\[\\]]*)]")
                .matcher(text);
        while (matcher.find()) {
            String inner = matcher.group(1).strip();
            if (inner.isEmpty()) {
                continue;
            }
            rows.add(ints(inner));
        }
        if (rows.isEmpty()) {
            throw new AbstractVisualizer.VisualizerInputException("Ожидалась матрица вида [[1,2],[3,4]]");
        }
        int width = rows.get(0).length;
        for (int[] row : rows) {
            if (row.length != width) {
                throw new AbstractVisualizer.VisualizerInputException(
                        "Все строки матрицы должны быть одинаковой длины");
            }
        }
        return rows.toArray(new int[0][]);
    }

    /**
     * Parses an interval list such as {@code [[1,3],[2,6],[8,10]]}.
     */
    public static int[][] intervals(String text) {
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("\\[\\s*(-?\\d+)\\s*,\\s*(-?\\d+)\\s*]")
                .matcher(text);
        List<int[]> intervals = new ArrayList<>();
        while (matcher.find()) {
            int start = integer(matcher.group(1));
            int end = integer(matcher.group(2));
            if (end < start) {
                throw new AbstractVisualizer.VisualizerInputException("Интервал с концом меньше начала: ["
                        + start + ", " + end + "]");
            }
            intervals.add(new int[]{start, end});
        }
        if (intervals.isEmpty()) {
            throw new AbstractVisualizer.VisualizerInputException(
                    "Ожидался список интервалов вида [[1,3],[2,6]]");
        }
        return intervals.toArray(new int[0][]);
    }

    /**
     * Parses an adjacency list such as {@code A:B,C; B:C; C:}.
     */
    public static List<String[]> adjacency(String text) {
        List<String[]> rows = new ArrayList<>();
        for (String part : lines(text)) {
            rows.add(part.split(":"));
        }
        return rows;
    }
}
