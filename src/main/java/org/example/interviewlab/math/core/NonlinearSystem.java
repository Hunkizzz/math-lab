package org.example.interviewlab.math.core;

import java.util.List;
import java.util.Map;

/**
 * Newton solver for two nonlinear equations in two variables.
 */
public final class NonlinearSystem {

    private NonlinearSystem() {
    }

    public static Result solve(List<String> equations, String xVariable, String yVariable,
                               double startX, double startY, double tolerance,
                               int maxIterations) {
        if (equations == null || equations.size() != 2) {
            throw new IllegalArgumentException("Нужны ровно два уравнения");
        }
        Expr f1 = parseEquation(equations.get(0));
        Expr f2 = parseEquation(equations.get(1));
        double x = startX;
        double y = startY;
        for (int iteration = 0; iteration < maxIterations; iteration++) {
            Map<String, Double> point = Map.of(xVariable, x, yVariable, y);
            double a = f1.eval(point);
            double b = f2.eval(point);
            double residual = Math.hypot(a, b);
            if (residual < tolerance) {
                return new Result(x, y, residual, iteration, true,
                        "Сходимость по норме невязки; проверьте, что найден нужный корень");
            }
            double j11 = Numeric.partialDerivative(f1, xVariable, point);
            double j12 = Numeric.partialDerivative(f1, yVariable, point);
            double j21 = Numeric.partialDerivative(f2, xVariable, point);
            double j22 = Numeric.partialDerivative(f2, yVariable, point);
            double det = j11 * j22 - j12 * j21;
            if (Math.abs(det) < 1e-14) {
                return new Result(x, y, residual, iteration, false,
                        "Якобиан вырожден: метод Ньютона неприменим в этой точке");
            }
            double dx = (-a * j22 + b * j12) / det;
            double dy = (-b * j11 + a * j21) / det;
            x += dx;
            y += dy;
            if (!Double.isFinite(x) || !Double.isFinite(y)) {
                return new Result(x, y, residual, iteration, false, "Итерации разошлись");
            }
        }
        Map<String, Double> point = Map.of(xVariable, x, yVariable, y);
        return new Result(x, y, Math.hypot(f1.eval(point), f2.eval(point)), maxIterations,
                false, "Достигнут лимит итераций; решение не подтверждено");
    }

    private static Expr parseEquation(String equation) {
        String text = equation == null ? "" : equation.strip();
        int equals = text.indexOf('=');
        if (equals < 0) {
            throw new IllegalArgumentException("Уравнение должно содержать '=': " + text);
        }
        Expr left = Expr.parse(text.substring(0, equals));
        Expr right = Expr.parse(text.substring(equals + 1));
        return Symbolic.simplify(new Expr.Sub(left, right));
    }

    /**
     * Helper for UI: returns the equation strings split from a text area.
     */
    public static List<String> split(String text) {
        return java.util.Arrays.stream(text.split("\\R"))
                .map(String::strip)
                .filter(line -> !line.isBlank())
                .toList();
    }

    public record Result(double x, double y, double residual, int iterations,
                         boolean converged, String note) {
    }
}
