package org.example.interviewlab.math.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Numerical linear-system solver with an explicit linearity check.
 */
public final class LinearSystem {

    private LinearSystem() {
    }

    public static Result solve(List<String> equations, List<String> variables) {
        if (equations == null || equations.isEmpty()) {
            throw new IllegalArgumentException("Нужна хотя бы одна уравнения");
        }
        if (variables == null || variables.isEmpty()) {
            throw new IllegalArgumentException("Укажите переменные");
        }
        List<Expr> functions = new ArrayList<>();
        for (String equation : equations) {
            String text = equation == null ? "" : equation.strip();
            if (text.isEmpty()) {
                continue;
            }
            int equals = text.indexOf('=');
            if (equals < 0) {
                throw new IllegalArgumentException("Уравнение должно содержать '=': " + text);
            }
            Expr left = Expr.parse(text.substring(0, equals));
            Expr right = Expr.parse(text.substring(equals + 1));
            functions.add(Symbolic.simplify(new Expr.Sub(left, right)));
        }
        if (functions.isEmpty()) {
            throw new IllegalArgumentException("Нет уравнений");
        }
        int n = variables.size();
        double[][] matrix = new double[functions.size()][n];
        double[] rhs = new double[functions.size()];
        Map<String, Double> zero = new LinkedHashMap<>();
        variables.forEach(variable -> zero.put(variable, 0.0));
        Map<String, Double> probe = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            probe.put(variables.get(i), 0.7 + 0.3 * i);
        }
        for (int row = 0; row < functions.size(); row++) {
            Expr f = functions.get(row);
            double constant = f.eval(zero);
            rhs[row] = -constant;
            double predicted = constant;
            for (int col = 0; col < n; col++) {
                Map<String, Double> point = new LinkedHashMap<>(zero);
                point.put(variables.get(col), 1.0);
                matrix[row][col] = f.eval(point) - constant;
                predicted += matrix[row][col] * probe.get(variables.get(col));
            }
            double actual = f.eval(probe);
            if (Math.abs(actual - predicted) > 1e-6 * Math.max(1, Math.abs(actual))) {
                throw new IllegalArgumentException("Уравнение нелинейно по указанным переменным: "
                        + equations.get(row));
            }
        }
        return gaussian(matrix, rhs, variables);
    }

    private static Result gaussian(double[][] a, double[] b, List<String> variables) {
        int rows = a.length;
        int cols = a[0].length;
        double[][] work = new double[rows][cols + 1];
        for (int r = 0; r < rows; r++) {
            System.arraycopy(a[r], 0, work[r], 0, cols);
            work[r][cols] = b[r];
        }
        int rank = 0;
        for (int col = 0; col < cols && rank < rows; col++) {
            int pivot = rank;
            for (int r = rank + 1; r < rows; r++) {
                if (Math.abs(work[r][col]) > Math.abs(work[pivot][col])) {
                    pivot = r;
                }
            }
            if (Math.abs(work[pivot][col]) < 1e-11) {
                continue;
            }
            double[] tmp = work[rank];
            work[rank] = work[pivot];
            work[pivot] = tmp;
            for (int r = rank + 1; r < rows; r++) {
                double factor = work[r][col] / work[rank][col];
                for (int c = col; c <= cols; c++) {
                    work[r][c] -= factor * work[rank][c];
                }
            }
            rank++;
        }
        for (int r = 0; r < rows; r++) {
            boolean allZero = true;
            for (int c = 0; c < cols; c++) {
                if (Math.abs(work[r][c]) > 1e-9) {
                    allZero = false;
                    break;
                }
            }
            if (allZero && Math.abs(work[r][cols]) > 1e-7) {
                return new Result(new double[0], false, "Система несовместна: есть уравнение 0 = c, c ≠ 0");
            }
        }
        if (rank < cols) {
            return new Result(new double[0], false,
                    "Решений бесконечно много или недостаточно независимых уравнений; rank=" + rank
                            + ", переменных=" + cols);
        }
        double[] solution = new double[cols];
        for (int r = rank - 1; r >= 0; r--) {
            double sum = work[r][cols];
            for (int c = r + 1; c < cols; c++) {
                sum -= work[r][c] * solution[c];
            }
            solution[r] = sum / work[r][r];
        }
        Map<String, Double> values = new LinkedHashMap<>();
        for (int i = 0; i < cols; i++) {
            values.put(variables.get(i), solution[i]);
        }
        return new Result(solution, true, "Единственное решение: " + values);
    }

    public record Result(double[] values, boolean unique, String note) {
    }
}
