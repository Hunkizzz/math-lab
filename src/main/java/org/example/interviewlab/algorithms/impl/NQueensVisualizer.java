package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Inputs;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * N-Queens backtracking with a live board.
 */
public final class NQueensVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            int totalNQueens(int n) {
                return place(0, n, new int[n], new boolean[n], new boolean[2 * n], new boolean[2 * n]);
            }
            
            int place(int row, int n, int[] queens, boolean[] col,
                       boolean[] diag1, boolean[] diag2) {
                if (row == n) return 1;
                int total = 0;
                for (int c = 0; c < n; c++) {
                    if (col[c] || diag1[row - c + n] || diag2[row + c]) continue;
                    col[c] = diag1[row - c + n] = diag2[row + c] = true;
                    queens[row] = c;
                    total += place(row + 1, n, queens, col, diag1, diag2);
                    col[c] = diag1[row - c + n] = diag2[row + c] = false;
                }
                return total;
            }""";

    private static Scene render(int[][] board, int row, int col, int solutions, String note) {
        Set<Scene.Cell> active = new LinkedHashSet<>();
        if (row >= 0 && col >= 0) {
            active.add(new Scene.Cell(row, col));
        }
        return new Scene.Composite(List.of(
                new Scene.Matrix(board, active, Set.of(), null, null, java.util.Map.of(), note),
                new Scene.Text("найдено решений: " + solutions, "")), "");
    }

    @Override
    public String id() {
        return "n-queens";
    }

    @Override
    public String title() {
        return "N-Queens: backtracking";
    }

    @Override
    public String category() {
        return "Backtracking";
    }

    @Override
    public int level() {
        return 3;
    }

    @Override
    public String summary() {
        return "Ставим ферзя по одному в строку и проверяем столбцы и две диагонали. "
                + "Тупиковая ветвь откатывается — на доске видно каждое размещение и снятие ферзя.";
    }

    @Override
    public String inputHint() {
        return "n (4..6 для трассировки) — например: 4";
    }

    @Override
    public String defaultInput() {
        return "4";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "Экспоненциальное дерево поиска; для n=8 около 15 тысяч узлов. O(n) памяти.";
    }

    @Override
    public String caveat() {
        return "Для визуализации n ограничено 6: полный trace n=8 содержит тысячи шагов и не читается. "
                + "Алгоритм и счётчик решений — реальные.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        int n = Inputs.integer(input);
        if (n < 1 || n > 6) {
            throw new VisualizerInputException("n должно быть в диапазоне 1..6 для визуализации");
        }
        int[][] board = new int[n][n];
        boolean[] col = new boolean[n];
        boolean[] diag1 = new boolean[2 * n];
        boolean[] diag2 = new boolean[2 * n];
        int[] queens = new int[n];
        boolean[] colState = new boolean[n];
        boolean[] diag1State = new boolean[2 * n];
        boolean[] diag2State = new boolean[2 * n];
        int[] solutions = {0};
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        trace.line(1).var("n", n)
                .add(render(board, -1, -1, 0, "пустая доска"), "Инициализация",
                        "Размещаем " + n + " ферзей так, чтобы они не били друг друга.");
        place(0, n, board, col, diag1, diag2, solutions, trace);
        trace.line(11).var("решений", solutions[0])
                .add(render(board, -1, -1, solutions[0], "поиск завершён"),
                        "Ответ", "Число расстановок для n=" + n + ": " + solutions[0] + ".");
        return trace.build();
    }

    private void place(int row, int n, int[][] board, boolean[] col, boolean[] diag1, boolean[] diag2,
                       int[] solutions, TraceBuilder<Scene> trace) {
        if (row == n) {
            solutions[0]++;
            trace.line(7).var("решений", solutions[0])
                    .add(render(board, -1, -1, solutions[0], "найдено решение #" + solutions[0]),
                            "Решение", "Все " + n + " ферзей расставлены корректно.");
            return;
        }
        for (int c = 0; c < n; c++) {
            int d1 = row - c + n;
            int d2 = row + c;
            if (col[c] || diag1[d1] || diag2[d2]) {
                trace.line(10).var("row", row).var("col", c).var("причина",
                                col[c] ? "столбец" : diag1[d1] ? "диагональ ↘" : "диагональ ↙")
                        .add(render(board, row, c, solutions[0], "(" + row + "," + c + ") под боем"),
                                "Клетка под боем", "Ферзя сюда ставить нельзя.");
                continue;
            }
            board[row][c] = 1;
            col[c] = diag1[d1] = diag2[d2] = true;
            trace.line(11).vars(java.util.Map.of("row", row, "col", c))
                    .add(render(board, row, c, solutions[0], "ставим ферзя в (" + row + "," + c + ")"),
                            "Размещение",
                            "Ферзь поставлен; помечаем столбец и диагонали.");
            place(row + 1, n, board, col, diag1, diag2, solutions, trace);
            board[row][c] = 0;
            col[c] = diag1[d1] = diag2[d2] = false;
            trace.line(13).vars(java.util.Map.of("row", row, "col", c))
                    .add(render(board, row, c, solutions[0], "откат: убираем (" + row + "," + c + ")"),
                            "Откат",
                            "Ветвь не дала решения (или исследована) — снимаем ферзя и пробуем следующий столбец.");
        }
    }
}
