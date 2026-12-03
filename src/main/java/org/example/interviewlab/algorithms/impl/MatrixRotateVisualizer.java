package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Inputs;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;

import java.util.List;
import java.util.Set;

/**
 * In-place 90° rotation via transpose + row reversal.
 */
public final class MatrixRotateVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            int[][] rotate(int[][] m) {
                int n = m.length;
                for (int i = 0; i < n; i++) {
                    for (int j = i + 1; j < n; j++) {
                        int tmp = m[i][j];
                        m[i][j] = m[j][i];
                        m[j][i] = tmp;
                    }
                }
                for (int i = 0; i < n; i++) {
                    for (int j = 0; j < n / 2; j++) {
                        int tmp = m[i][j];
                        m[i][j] = m[i][n - 1 - j];
                        m[i][n - 1 - j] = tmp;
                    }
                }
                return m;
            }""";

    private static Scene render(int[][] matrix, Scene.Cell first, Scene.Cell second, String note) {
        Set<Scene.Cell> active = new java.util.LinkedHashSet<>();
        if (first != null) {
            active.add(first);
        }
        if (second != null) {
            active.add(second);
        }
        return new Scene.Matrix(matrix, active, Set.of(), null, null, java.util.Map.of(), note);
    }

    @Override
    public String id() {
        return "matrix-rotate";
    }

    @Override
    public String title() {
        return "Rotate Image (90°)";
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
        return "Поворот на 90° по часовой: сначала транспонирование (обмен по диагонали), "
                + "затем реверс каждой строки. O(1) дополнительной памяти.";
    }

    @Override
    public String inputHint() {
        return "квадратная матрица — например: [[1,2,3],[4,5,6],[7,8,9]]";
    }

    @Override
    public String defaultInput() {
        return "[[1,2,3],[4,5,6],[7,8,9]]";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(n²) время, O(1) дополнительной памяти.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        int[][] matrix = Inputs.matrix(input);
        int n = matrix.length;
        for (int[] row : matrix) {
            if (row.length != n) {
                throw new VisualizerInputException("Нужна квадратная матрица");
            }
        }
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        trace.line(3).var("n", n)
                .add(render(matrix, null, null, "исходная матрица"),
                        "Инициализация", "Поворот на 90° по часовой стрелке выполняется в два прохода.");
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                int tmp = matrix[i][j];
                matrix[i][j] = matrix[j][i];
                matrix[j][i] = tmp;
                trace.line(5).var("swap", "(" + i + "," + j + ") ↔ (" + j + "," + i + ")")
                        .add(render(matrix, new Scene.Cell(i, j), new Scene.Cell(j, i), "транспонирование"),
                                "Обмен по диагонали",
                                "Меняем m[" + i + "][" + j + "] и m[" + j + "][" + i + "]. "
                                        + "После всех пар матрица транспонирована.");
            }
        }
        trace.add(render(matrix, null, null, "транспонировано"),
                "Транспонирование завершено",
                "Строки и столбцы поменялись местами. Осталось перевернуть каждую строку.");
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n / 2; j++) {
                int tmp = matrix[i][j];
                matrix[i][j] = matrix[i][n - 1 - j];
                matrix[i][n - 1 - j] = tmp;
                trace.line(11).var("row", i).var("swap", j + " ↔ " + (n - 1 - j))
                        .add(render(matrix, new Scene.Cell(i, j), new Scene.Cell(i, n - 1 - j),
                                        "реверс строки " + i),
                                "Реверс строки",
                                "Меняем местами элементы строки " + i + " симметрично относительно центра.");
            }
        }
        trace.line(16).add(render(matrix, null, null, "результат"),
                "Ответ", "Матрица повёрнута на 90° по часовой стрелке без дополнительной памяти.");
        return trace.build();
    }
}
