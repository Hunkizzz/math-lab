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
 * Staircase search in a row- and column-sorted matrix.
 */
public final class MatrixSearchVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            boolean searchMatrix(int[][] m, int target) {
                int row = 0, col = m[0].length - 1;
                while (row < m.length && col >= 0) {
                    int value = m[row][col];
                    if (value == target) return true;
                    if (value > target) col--;
                    else row++;
                }
                return false;
            }""";

    private static Scene render(int[][] matrix, int row, int col, Set<Scene.Cell> eliminated, String note) {
        Set<Scene.Cell> active = new LinkedHashSet<>();
        if (row >= 0 && row < matrix.length && col >= 0 && col < matrix[0].length) {
            active.add(new Scene.Cell(row, col));
        }
        return new Scene.Matrix(matrix, active, eliminated, null, null, java.util.Map.of(), note);
    }

    @Override
    public String id() {
        return "matrix-search";
    }

    @Override
    public String title() {
        return "Search a 2D Matrix (staircase)";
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
        return "Старт из правого верхнего угла: больше target — влево, меньше — вниз. "
                + "Каждый шаг отбрасывает строку или столбец, поэтому O(m+n).";
    }

    @Override
    public String inputHint() {
        return "матрица; target — например: [[1,4,7],[2,5,8],[3,6,9]]; 5";
    }

    @Override
    public String defaultInput() {
        return "[[1,4,7],[2,5,8],[3,6,9]]; 5";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(m+n) время, O(1) память. Матрица должна быть отсортирована по строкам и столбцам.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        String[] parts = Inputs.parts(input, 2);
        int[][] matrix = Inputs.matrix(parts[0]);
        int target = Inputs.integer(parts[1]);
        int row = 0;
        int col = matrix[0].length - 1;
        Set<Scene.Cell> eliminated = new LinkedHashSet<>();
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        trace.line(2).var("target", target).var("позиция", "(" + row + ", " + col + ")")
                .add(render(matrix, row, col, eliminated, "старт в правом верхнем углу"),
                        "Инициализация",
                        "Начинаем с (" + row + ", " + col + "): слева значения меньше, снизу — больше.");
        while (row < matrix.length && col >= 0) {
            int value = matrix[row][col];
            trace.line(4).var("value", value).var("row", row).var("col", col)
                    .add(render(matrix, row, col, eliminated, "сравниваем " + value + " и " + target),
                            "Сравнение",
                            "m[" + row + "][" + col + "] = " + value + ".");
            if (value == target) {
                trace.line(5).var("результат", true)
                        .add(render(matrix, row, col, eliminated, "найдено"),
                                "Найдено", "Значение совпало с target = " + target
                                        + ". Возвращаем true.");
                return trace.build();
            }
            if (value > target) {
                for (int r = row; r < matrix.length; r++) {
                    eliminated.add(new Scene.Cell(r, col));
                }
                col--;
                trace.line(6).var("решение", "влево").var("col", col)
                        .add(render(matrix, row, Math.max(col, 0), eliminated,
                                        value + " > " + target + " → отбрасываем столбец"),
                                "Двигаемся влево",
                                "Все элементы столбца " + (col + 1) + " не меньше " + value
                                        + ", значит больше target — столбец исключён.");
            } else {
                for (int c = 0; c <= col; c++) {
                    eliminated.add(new Scene.Cell(row, c));
                }
                row++;
                trace.line(7).var("решение", "вниз").var("row", row)
                        .add(render(matrix, Math.min(row, matrix.length - 1), col, eliminated,
                                        value + " < " + target + " → отбрасываем строку"),
                                "Двигаемся вниз",
                                "Все элементы строки " + (row - 1) + " не больше " + value
                                        + ", значит меньше target — строка исключена.");
            }
        }
        trace.line(9).var("результат", false)
                .add(render(matrix, -1, -1, eliminated, "не найдено"),
                        "Не найдено", "Указатели вышли за границы: target " + target + " отсутствует.");
        return trace.build();
    }
}
