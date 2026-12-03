package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Inputs;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;

import java.util.ArrayList;
import java.util.List;

/**
 * Gaussian elimination with partial pivoting, computing the determinant.
 */
public final class GaussianEliminationVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            double determinant(int[][] matrix) {
                int n = matrix.length;
                double[][] a = new double[n][n];
                for (int i = 0; i < n; i++)
                    for (int j = 0; j < n; j++) a[i][j] = matrix[i][j];
                double det = 1.0;
                for (int col = 0; col < n; col++) {
                    int pivot = col;
                    for (int row = col + 1; row < n; row++)
                        if (Math.abs(a[row][col]) > Math.abs(a[pivot][col])) pivot = row;
                    if (Math.abs(a[pivot][col]) < 1e-12) return 0.0;
                    if (pivot != col) { swap(a, pivot, col); det = -det; }
                    det *= a[col][col];
                    for (int row = col + 1; row < n; row++) {
                        double factor = a[row][col] / a[col][col];
                        for (int j = col; j < n; j++) a[row][j] -= factor * a[col][j];
                    }
                }
                return det;
            }""";

    private static Scene render(double[][] a, int activeRow, int activeCol, String note) {
        int n = a.length;
        List<String> headers = new ArrayList<>();
        headers.add("");
        for (int j = 0; j < n; j++) {
            headers.add("j" + j);
        }
        List<List<String>> rows = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            List<String> row = new ArrayList<>();
            row.add("i" + i);
            for (int j = 0; j < n; j++) {
                row.add(String.format("%.3f", a[i][j]));
            }
            rows.add(row);
        }
        java.util.Set<Integer> active = new java.util.LinkedHashSet<>();
        if (activeRow >= 0) {
            active.add(activeRow);
        }
        java.util.Set<String> ignored = java.util.Set.of();
        return new Scene.Composite(List.of(
                new Scene.Table(headers, rows, active, note),
                new Scene.Text("Ведущий элемент: "
                        + (activeRow >= 0 && activeCol >= 0 ? String.format("%.3f", a[activeRow][activeCol]) : "—"),
                        "прямой ход Гаусса")), "");
    }

    @Override
    public String id() {
        return "gaussian-elimination";
    }

    @Override
    public String title() {
        return "Gaussian Elimination / Determinant";
    }

    @Override
    public String category() {
        return "Mathematics";
    }

    @Override
    public int level() {
        return 3;
    }

    @Override
    public String summary() {
        return "Прямой ход метода Гаусса с выбором ведущего элемента: обнуляем столбец под диагональю. "
                + "Определитель равен произведению диагоналей с учётом перестановок строк.";
    }

    @Override
    public String inputHint() {
        return "квадратная матрица — например: [[2,1],[1,3]]";
    }

    @Override
    public String defaultInput() {
        return "[[2,1],[1,3]]";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(n³) время, O(n²) память (здесь — копия матрицы).";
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
        double[][] a = new double[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                a[i][j] = matrix[i][j];
            }
        }
        double det = 1.0;
        boolean singular = false;
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        trace.line(5).var("n", n).var("det", 1.0)
                .add(render(a, -1, -1, "исходная матрица"),
                        "Инициализация",
                        "Определитель начнём с 1 и будем умножать на ведущие элементы.");
        for (int col = 0; col < n && !singular; col++) {
            int pivot = col;
            for (int row = col + 1; row < n; row++) {
                if (Math.abs(a[row][col]) > Math.abs(a[pivot][col])) {
                    pivot = row;
                }
            }
            trace.line(9).var("столбец", col).var("pivot row", pivot)
                    .add(render(a, pivot, col, "выбираем ведущую строку " + pivot),
                            "Выбор ведущего элемента",
                            "Максимальный по модулю элемент в столбце " + col + " — строка " + pivot
                                    + " (значение " + String.format("%.3f", a[pivot][col]) + ").");
            if (Math.abs(a[pivot][col]) < 1e-12) {
                singular = true;
                break;
            }
            if (pivot != col) {
                double[] tmp = a[pivot];
                a[pivot] = a[col];
                a[col] = tmp;
                det = -det;
                trace.line(10).var("det", det)
                        .add(render(a, col, col, "строки " + pivot + " и " + col + " переставлены"),
                                "Перестановка",
                                "Перестановка строк меняет знак определителя: det = " + det + ".");
            }
            double pivotValue = a[col][col];
            det *= pivotValue;
            trace.line(11).var("pivot", pivotValue).var("det", det)
                    .add(render(a, col, col, "det ×= " + String.format("%.3f", pivotValue)),
                            "Учёт диагонали",
                            "Текущий определитель: " + String.format("%.4f", det) + ".");
            for (int row = col + 1; row < n; row++) {
                double factor = a[row][col] / a[col][col];
                for (int j = col; j < n; j++) {
                    a[row][j] -= factor * a[col][j];
                }
                trace.line(14).var("row", row).var("factor", String.format("%.3f", factor))
                        .add(render(a, row, col, "row" + row + " -= " + String.format("%.3f", factor) + "·row" + col),
                                "Обнуление",
                                "Вычитаем из строки " + row + " строку " + col
                                        + ", умноженную на " + String.format("%.3f", factor) + ".");
            }
        }
        if (singular) {
            det = 0.0;
        }
        trace.line(20).var("определитель", String.format("%.6f", det))
                .add(render(a, -1, -1, "верхнетреугольный вид"),
                        "Ответ", "det = " + String.format("%.6f", det)
                                + (singular ? " (матрица вырождена: ведущий элемент 0)." : "."));
        return trace.build();
    }
}
