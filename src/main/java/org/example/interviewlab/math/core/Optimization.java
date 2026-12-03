package org.example.interviewlab.math.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Numerical gradient descent for two-variable functions.
 */
public final class Optimization {

    private Optimization() {
    }

    public static Result gradientDescent(Expr function, double startX, double startY,
                                         double learningRate, int iterations) {
        if (learningRate <= 0 || iterations < 1) {
            throw new IllegalArgumentException("Шаг и число итераций должны быть положительными");
        }
        double x = startX;
        double y = startY;
        List<Step> path = new ArrayList<>();
        boolean converged = false;
        int used = 0;
        for (int i = 0; i < iterations; i++) {
            double value = function.eval(Map.of("x", x, "y", y));
            double[] gradient = Numeric.gradient(function, "x", "y", x, y);
            double norm = Math.hypot(gradient[0], gradient[1]);
            path.add(new Step(x, y, value, norm));
            used = i + 1;
            if (!Double.isFinite(value) || norm < 1e-9) {
                converged = Double.isFinite(value);
                break;
            }
            x -= learningRate * gradient[0];
            y -= learningRate * gradient[1];
        }
        double value = function.eval(Map.of("x", x, "y", y));
        return new Result(path, x, y, value, converged, used);
    }

    public static Result gradientDescentWithRestarts(Expr function, double startX, double startY,
                                                     double learningRate, int iterations,
                                                     int restarts) {
        Result best = null;
        for (int i = 0; i < Math.max(1, restarts); i++) {
            double offset = i * 0.75;
            Result candidate = gradientDescent(function, startX + offset, startY - offset,
                    learningRate, iterations);
            if (best == null || candidate.value() < best.value()) {
                best = candidate;
            }
        }
        return best;
    }

    public record Step(double x, double y, double value, double gradientNorm) {
    }

    public record Result(List<Step> path, double x, double y, double value,
                         boolean converged, int iterations) {
    }
}
