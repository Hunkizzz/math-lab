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
 * Set Matrix Zeroes: first collect rows/cols, then zero them (no marker corruption).
 */
public final class MatrixZeroesVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            int[][] setZeroes(int[][] m) {
                int rows = m.length, cols = m[0].length;
                boolean[] zeroRow = new boolean[rows];
                boolean[] zeroCol = new boolean[cols];
                for (int i = 0; i < rows; i++)
                    for (int j = 0; j < cols; j++)
                        if (m[i][j] == 0) { zeroRow[i] = true; zeroCol[j] = true; }
                for (int i = 0; i < rows; i++)
                    for (int j = 0; j < cols; j++)
                        if (zeroRow[i] || zeroCol[j]) m[i][j] = 0;
                return m;
            }""";

    private static List<Integer> rowsOf(boolean[] flags) {
        return indices(flags);
    }

    private static List<Integer> colsOf(boolean[] flags) {
        return indices(flags);
    }

    private static List<Integer> indices(boolean[] flags) {
        java.util.List<Integer> result = new java.util.ArrayList<>();
        for (int i = 0; i < flags.length; i++) {
            if (flags[i]) {
                result.add(i);
            }
        }
        return result;
    }

    private static Scene render(int[][] matrix, Set<Scene.Cell> active, Set<Scene.Cell> secondary,
                                List<Integer> zeroRows, List<Integer> zeroCols, String note) {
        Set<Scene.Cell> highlighted = new LinkedHashSet<>(secondary);
        for (int row : zeroRows) {
            for (int col = 0; col < matrix[0].length; col++) {
                highlighted.add(new Scene.Cell(row, col));
            }
        }
        for (int col : zeroCols) {
            for (int row = 0; row < matrix.length; row++) {
                highlighted.add(new Scene.Cell(row, col));
            }
        }
        return new Scene.Matrix(matrix, active, highlighted, null, null, java.util.Map.of(), note);
    }

    @Override
    public String id() {
        return "matrix-zeroes";
    }

    @Override
    public String title() {
        return "Set Matrix Zeroes";
    }

    @Override
    public String category() {
        return "Matrices";
    }

    @Override
    public int level() {
        return 2;
    }

    @Override
    public String summary() {
        return "Сначала фиксируем строки и столбцы с нулями, затем обнуляем их. "
                + "Порядок важен: если обнулять сразу, можно создать новые ложные нули.";
    }

    @Override
    public String inputHint() {
        return "матрица — например: [[1,1,1],[1,0,1],[1,1,1]]";
    }

    @Override
    public String defaultInput() {
        return "[[1,1,1],[1,0,1],[1,1,1]]";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(m·n) время, O(m+n) память на маркеры (есть in-place вариант O(1)).";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        int[][] matrix = Inputs.matrix(input);
        int rows = matrix.length;
        int cols = matrix[0].length;
        boolean[] zeroRow = new boolean[rows];
        boolean[] zeroCol = new boolean[cols];
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        trace.line(3).var("размер", rows + "×" + cols)
                .add(render(matrix, Set.of(), Set.of(), List.of(), List.of(), "старт"),
                        "Инициализация", "Ищем нули и запоминаем их строки и столбцы.");
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                if (matrix[i][j] == 0) {
                    zeroRow[i] = true;
                    zeroCol[j] = true;
                    Set<Scene.Cell> active = Set.of(new Scene.Cell(i, j));
                    trace.line(5).var("ноль", "(" + i + ", " + j + ")")
                            .var("zeroRow", java.util.Arrays.toString(zeroRow))
                            .var("zeroCol", java.util.Arrays.toString(zeroCol))
                            .add(render(matrix, active, Set.of(), rowsOf(zeroRow), colsOf(zeroCol),
                                            "найден ноль в (" + i + ", " + j + ")"),
                                    "Найден ноль",
                                    "Помечаем строку " + i + " и столбец " + j + " — их обнулим позже.");
                }
            }
        }
        trace.add(render(matrix, Set.of(), Set.of(), rowsOf(zeroRow), colsOf(zeroCol),
                        "маркеры собраны"), "Маркеры собраны",
                "Теперь можно обнулять: новые нули не повлияют на список, потому что он уже зафиксирован.");
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                if (zeroRow[i] || zeroCol[j]) {
                    matrix[i][j] = 0;
                    trace.line(9).var("cell", "(" + i + ", " + j + ")")
                            .add(render(matrix, Set.of(new Scene.Cell(i, j)), Set.of(),
                                            rowsOf(zeroRow), colsOf(zeroCol), "обнуляем (" + i + ", " + j + ")"),
                                    "Обнуление",
                                    (zeroRow[i] ? "строка " + i + " помечена" : "столбец " + j + " помечен")
                                            + " → m[" + i + "][" + j + "] = 0.");
                }
            }
        }
        trace.line(11).add(render(matrix, Set.of(), Set.of(), List.of(), List.of(), "готово"),
                "Ответ", "Все строки и столбцы, содержавшие ноль, обнулены.");
        return trace.build();
    }
}
