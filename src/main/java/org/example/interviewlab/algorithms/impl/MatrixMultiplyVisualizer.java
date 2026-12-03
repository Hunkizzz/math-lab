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
 * Matrix multiplication with the row×column dot product shown step by step.
 */
public final class MatrixMultiplyVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            int[][] multiply(int[][] a, int[][] b) {
                int m = a.length, k = a[0].length, n = b[0].length;
                int[][] c = new int[m][n];
                for (int i = 0; i < m; i++) {
                    for (int j = 0; j < n; j++) {
                        for (int t = 0; t < k; t++) {
                            c[i][j] += a[i][t] * b[t][j];
                        }
                    }
                }
                return c;
            }""";

    private static Scene render(int[][] a, int[][] b, int[][] c, int i, int j, int t, String note) {
        Set<Scene.Cell> activeA = new LinkedHashSet<>();
        Set<Scene.Cell> activeB = new LinkedHashSet<>();
        Set<Scene.Cell> activeC = new LinkedHashSet<>();
        if (i >= 0 && j >= 0) {
            if (t >= 0) {
                activeA.add(new Scene.Cell(i, t));
                activeB.add(new Scene.Cell(t, j));
            }
            activeC.add(new Scene.Cell(i, j));
        }
        Scene.Matrix matrixA = new Scene.Matrix(a, activeA, Set.of(), null, null,
                java.util.Map.of(), "A");
        Scene.Matrix matrixB = new Scene.Matrix(b, activeB, Set.of(), null, null,
                java.util.Map.of(), "B");
        Scene.Matrix matrixC = new Scene.Matrix(c, activeC, Set.of(), null, null,
                java.util.Map.of(), "C = A × B");
        return new Scene.Composite(List.of(matrixA, matrixB, matrixC), note);
    }

    @Override
    public String id() {
        return "matrix-multiply";
    }

    @Override
    public String title() {
        return "Matrix Multiplication";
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
        return "Строка A умножается на столбец B: c[i][j] — сумма a[i][t]·b[t][j]. "
                + "Видно каждое слагаемое и накопление результата.";
    }

    @Override
    public String inputHint() {
        return "две матрицы через ';' — например: [[1,2],[3,4]]; [[5,6],[7,8]]";
    }

    @Override
    public String defaultInput() {
        return "[[1,2],[3,4]]; [[5,6],[7,8]]";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(m·k·n) время, O(m·n) память на результат.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        String[] parts = Inputs.parts(input, 2);
        int[][] a = Inputs.matrix(parts[0]);
        int[][] b = Inputs.matrix(parts[1]);
        int m = a.length;
        int k = a[0].length;
        if (b.length != k) {
            throw new VisualizerInputException("Число столбцов A (" + k + ") должно совпадать с числом строк B ("
                    + b.length + ")");
        }
        int n = b[0].length;
        for (int[] row : b) {
            if (row.length != n) {
                throw new VisualizerInputException("Матрица B должна быть прямоугольной");
            }
        }
        int[][] c = new int[m][n];
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        trace.line(3).vars(java.util.Map.of("m", m, "k", k, "n", n))
                .add(render(a, b, c, -1, -1, -1, "размерности: " + m + "×" + k + " · " + k + "×" + n),
                        "Инициализация",
                        "Результат будет " + m + "×" + n
                                + ". Для каждой пары (i, j) считаем скалярное произведение.");
        for (int i = 0; i < m; i++) {
            for (int j = 0; j < n; j++) {
                trace.line(6).var("i", i).var("j", j).var("накоплено", 0)
                        .add(render(a, b, c, i, j, -1, "c[" + i + "][" + j + "] = 0"),
                                "Новая ячейка",
                                "Считаем c[" + i + "][" + j + "]: строка " + i + " × столбец " + j + ".");
                for (int t = 0; t < k; t++) {
                    int term = a[i][t] * b[t][j];
                    c[i][j] += term;
                    trace.line(8).var("t", t).var("a[i][t]", a[i][t]).var("b[t][j]", b[t][j])
                            .var("слагаемое", term).var("c[i][j]", c[i][j])
                            .add(render(a, b, c, i, j, t,
                                            a[i][t] + " × " + b[t][j] + " = " + term
                                                    + ", сумма " + c[i][j]),
                                    "Слагаемое",
                                    "Умножаем a[" + i + "][" + t + "] на b[" + t + "][" + j + "] и прибавляем.");
                }
                trace.line(11).var("c[i][j]", c[i][j])
                        .add(render(a, b, c, i, j, -1, "c[" + i + "][" + j + "] = " + c[i][j]),
                                "Ячейка готова",
                                "Итог для (" + i + ", " + j + "): " + c[i][j] + ".");
            }
        }
        trace.line(13).add(render(a, b, c, -1, -1, -1, "результат"),
                "Ответ", "Произведение матриц вычислено.");
        return trace.build();
    }
}
