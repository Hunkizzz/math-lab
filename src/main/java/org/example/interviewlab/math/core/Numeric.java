package org.example.interviewlab.math.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Numerical methods with explicit tolerances and honest error reporting.
 */
public final class Numeric {

    private Numeric() {
    }

    public static double derivative(Expr expr, String variable, double point) {
        double h = Math.cbrt(1e-6) * Math.max(1, Math.abs(point));
        double plus = expr.eval(Map.of(variable, point + h));
        double minus = expr.eval(Map.of(variable, point - h));
        return (plus - minus) / (2 * h);
    }

    public static double partialDerivative(Expr expr, String variable, Map<String, Double> point) {
        double value = point.getOrDefault(variable, 0.0);
        double h = Math.cbrt(1e-6) * Math.max(1, Math.abs(value));
        Map<String, Double> plus = new java.util.LinkedHashMap<>(point);
        Map<String, Double> minus = new java.util.LinkedHashMap<>(point);
        plus.put(variable, value + h);
        minus.put(variable, value - h);
        return (expr.eval(plus) - expr.eval(minus)) / (2 * h);
    }

    public static double[] gradient(Expr expr, String xVariable, String yVariable,
                                    double x, double y) {
        Map<String, Double> point = Map.of(xVariable, x, yVariable, y);
        return new double[]{
                partialDerivative(expr, xVariable, point),
                partialDerivative(expr, yVariable, point)
        };
    }

    public static double integrateSimpson(Expr expr, String variable, double a, double b, int intervals) {
        if (intervals < 2) {
            throw new IllegalArgumentException("Число интервалов должно быть ≥ 2");
        }
        int n = intervals % 2 == 0 ? intervals : intervals + 1;
        double h = (b - a) / n;
        double sum = expr.eval(Map.of(variable, a)) + expr.eval(Map.of(variable, b));
        for (int i = 1; i < n; i++) {
            double x = a + i * h;
            sum += (i % 2 == 0 ? 2 : 4) * expr.eval(Map.of(variable, x));
        }
        return sum * h / 3;
    }

    public static double integrateTrapezoid(Expr expr, String variable, double a, double b, int intervals) {
        int n = Math.max(1, intervals);
        double h = (b - a) / n;
        double sum = 0.5 * (expr.eval(Map.of(variable, a)) + expr.eval(Map.of(variable, b)));
        for (int i = 1; i < n; i++) {
            sum += expr.eval(Map.of(variable, a + i * h));
        }
        return sum * h;
    }

    public static List<Double> partialSums(Expr term, String indexVariable, int count) {
        if (count < 1) {
            throw new IllegalArgumentException("Количество членов должно быть ≥ 1");
        }
        List<Double> sums = new ArrayList<>(count);
        double sum = 0;
        for (int i = 1; i <= count; i++) {
            sum += term.eval(Map.of(indexVariable, (double) i));
            sums.add(sum);
        }
        return sums;
    }

    public static double bisection(Expr expr, String variable, double left, double right,
                                   double tolerance, int maxIterations) {
        double fl = expr.eval(Map.of(variable, left));
        double fr = expr.eval(Map.of(variable, right));
        if (fl == 0) {
            return left;
        }
        if (fr == 0) {
            return right;
        }
        if (fl * fr > 0) {
            throw new IllegalArgumentException("На концах интервала функция имеет одинаковый знак");
        }
        double a = left;
        double b = right;
        for (int i = 0; i < maxIterations; i++) {
            double middle = (a + b) / 2;
            double fm = expr.eval(Map.of(variable, middle));
            if (Math.abs(fm) < tolerance || (b - a) / 2 < tolerance) {
                return middle;
            }
            if (fl * fm < 0) {
                b = middle;
                fr = fm;
            } else {
                a = middle;
                fl = fm;
            }
        }
        return (a + b) / 2;
    }

    public static double newton(Expr expr, String variable, double start, double tolerance,
                                int maxIterations) {
        double x = start;
        for (int i = 0; i < maxIterations; i++) {
            double fx = expr.eval(Map.of(variable, x));
            if (Math.abs(fx) < tolerance) {
                return x;
            }
            double dfx = derivative(expr, variable, x);
            if (!Double.isFinite(dfx) || Math.abs(dfx) < 1e-14) {
                throw new IllegalArgumentException("Производная близка к нулю — метод Ньютона неприменим");
            }
            x -= fx / dfx;
        }
        return x;
    }

    public static LimitResult limit(Expr expr, String variable, double point) {
        double[] steps = {1e-1, 1e-2, 1e-3, 1e-4, 1e-5, 1e-6};
        Double left = null;
        Double right = null;
        for (double h : steps) {
            try {
                double value = expr.eval(Map.of(variable, point - h));
                if (Double.isFinite(value)) {
                    left = value;
                }
            } catch (RuntimeException ignored) {
                // domain boundary
            }
            try {
                double value = expr.eval(Map.of(variable, point + h));
                if (Double.isFinite(value)) {
                    right = value;
                }
            } catch (RuntimeException ignored) {
                // domain boundary
            }
        }
        double valueAtPoint;
        boolean defined;
        try {
            valueAtPoint = expr.eval(Map.of(variable, point));
            defined = Double.isFinite(valueAtPoint);
        } catch (RuntimeException e) {
            valueAtPoint = Double.NaN;
            defined = false;
        }
        boolean leftInfinite = left == null || !Double.isFinite(left) || Math.abs(left) > 1e5;
        boolean rightInfinite = right == null || !Double.isFinite(right) || Math.abs(right) > 1e5;
        if (leftInfinite || rightInfinite) {
            return new LimitResult(left, right, Double.NaN, false, "разрыв второго рода",
                    "Предел не конечен (стремление к ±∞ или функция не определена в окрестности).",
                    defined, valueAtPoint);
        }
        double difference = Math.abs(left - right);
        boolean exists = difference < 1e-3 * Math.max(1, Math.max(Math.abs(left), Math.abs(right)));
        if (!exists) {
            return new LimitResult(left, right, Double.NaN, false, "разрыв первого рода (скачок)",
                    "Односторонние пределы конечны, но различаются: " + left + " и " + right + ".",
                    defined, valueAtPoint);
        }
        double limit = (left + right) / 2;
        if (!defined || Math.abs(limit - valueAtPoint) > 1e-4 * Math.max(1, Math.abs(limit))) {
            return new LimitResult(left, right, limit, true, "устранимый разрыв",
                    "Двусторонний предел существует, но значение в точке отсутствует или не совпадает с ним.",
                    defined, valueAtPoint);
        }
        return new LimitResult(left, right, limit, true, "непрерывна",
                "Значение функции совпадает с двусторонним пределом.", true, valueAtPoint);
    }

    public static List<Double> sample(Expr expr, String variable, double from, double to, int points) {
        List<Double> values = new ArrayList<>(points);
        for (int i = 0; i < points; i++) {
            double x = points == 1 ? from : from + (to - from) * i / (points - 1);
            try {
                values.add(expr.eval(Map.of(variable, x)));
            } catch (RuntimeException e) {
                values.add(Double.NaN);
            }
        }
        return values;
    }

    public static double[] adaptivelyIntegrate(Expr expr, String variable, double a, double b) {
        double previous = integrateSimpson(expr, variable, a, b, 64);
        for (int n = 128; n <= 4096; n *= 2) {
            double current = integrateSimpson(expr, variable, a, b, n);
            if (Math.abs(current - previous) < 1e-8 * Math.max(1, Math.abs(current))) {
                return new double[]{current, n, Math.abs(current - previous)};
            }
            previous = current;
        }
        return new double[]{previous, 4096, Double.NaN};
    }

    /**
     * Checks a user-supplied ε-δ neighbourhood by sampling. This is a numerical illustration, not a
     * proof: a finite sample cannot establish a limit for every point.
     */
    public static EpsilonDeltaResult checkEpsilonDelta(Expr expr, String variable, double point,
                                                       double limit, double epsilon, double delta) {
        if (epsilon <= 0 || delta <= 0) {
            throw new IllegalArgumentException("ε и δ должны быть положительными");
        }
        int samples = 400;
        double maxDeviation = 0;
        boolean satisfied = true;
        int checked = 0;
        for (int i = 1; i <= samples; i++) {
            double offset = delta * i / (samples + 1.0);
            for (int sign : new int[]{-1, 1}) {
                double x = point + sign * offset;
                try {
                    double value = expr.eval(Map.of(variable, x));
                    if (!Double.isFinite(value)) {
                        satisfied = false;
                        continue;
                    }
                    double deviation = Math.abs(value - limit);
                    maxDeviation = Math.max(maxDeviation, deviation);
                    if (deviation >= epsilon) {
                        satisfied = false;
                    }
                    checked++;
                } catch (RuntimeException e) {
                    satisfied = false;
                }
            }
        }
        return new EpsilonDeltaResult(delta, maxDeviation, satisfied, checked);
    }

    /**
     * Finds a practical δ by scanning shrinking neighbourhoods. The result only demonstrates the
     * definition numerically and is not a formal existence proof.
     */
    public static double suggestDelta(Expr expr, String variable, double point, double limit,
                                      double epsilon) {
        for (double delta = 1.0; delta >= 1e-8; delta /= 1.6) {
            if (checkEpsilonDelta(expr, variable, point, limit, epsilon, delta).satisfied()) {
                return delta;
            }
        }
        throw new IllegalArgumentException("Не удалось подобрать δ в диапазоне 1..1e-8; "
                + "проверьте предел, ε или поведение функции");
    }

    /**
     * Double integral over x∈[a,b], y∈[yl(x), yh(x)] using midpoint cells.
     */
    public static double integrateRegion(Expr function, String xVariable, String yVariable,
                                         double fromX, double toX, Expr lowerY, Expr upperY,
                                         int steps) {
        if (steps < 2 || toX <= fromX) {
            throw new IllegalArgumentException("Нужны корректные пределы и steps ≥ 2");
        }
        double hx = (toX - fromX) / steps;
        double sum = 0;
        for (int i = 0; i < steps; i++) {
            double x = fromX + (i + 0.5) * hx;
            double low = lowerY.eval(Map.of(xVariable, x));
            double high = upperY.eval(Map.of(xVariable, x));
            if (!Double.isFinite(low) || !Double.isFinite(high) || high <= low) {
                continue;
            }
            double hy = (high - low) / steps;
            for (int j = 0; j < steps; j++) {
                double y = low + (j + 0.5) * hy;
                sum += function.eval(Map.of(xVariable, x, yVariable, y)) * hx * hy;
            }
        }
        return sum;
    }

    /**
     * Scalar surface integral over a sphere x²+y²+z²=R² with dS = R² sinθ dθ dφ.
     * This is a numerical approximation, not a symbolic surface integration.
     */
    public static double integrateSphereSurface(Expr function, double radius, int steps) {
        if (radius <= 0 || steps < 2) {
            throw new IllegalArgumentException("Радиус и число шагов должны быть положительными");
        }
        double dTheta = Math.PI / steps;
        double dPhi = 2 * Math.PI / steps;
        double sum = 0;
        for (int i = 0; i < steps; i++) {
            double theta = (i + 0.5) * dTheta;
            for (int j = 0; j < steps; j++) {
                double phi = (j + 0.5) * dPhi;
                double x = radius * Math.sin(theta) * Math.cos(phi);
                double y = radius * Math.sin(theta) * Math.sin(phi);
                double z = radius * Math.cos(theta);
                double dS = radius * radius * Math.sin(theta) * dTheta * dPhi;
                sum += function.eval(Map.of("x", x, "y", y, "z", z)) * dS;
            }
        }
        return sum;
    }

    /**
     * Scalar integral over the lateral surface of a cylinder (no caps).
     */
    public static double integrateCylinderSurface(Expr function, double radius, double height,
                                                  int steps) {
        if (radius <= 0 || height <= 0 || steps < 2) {
            throw new IllegalArgumentException("Радиус, высота и число шагов должны быть положительными");
        }
        double dPhi = 2 * Math.PI / steps;
        double dz = height / steps;
        double sum = 0;
        for (int i = 0; i < steps; i++) {
            double phi = (i + 0.5) * dPhi;
            double x = radius * Math.cos(phi);
            double y = radius * Math.sin(phi);
            for (int j = 0; j < steps; j++) {
                double z = (j + 0.5) * dz;
                sum += function.eval(Map.of("x", x, "y", y, "z", z)) * radius * dPhi * dz;
            }
        }
        return sum;
    }

    /**
     * Scalar surface integral over a parametric surface r(u,v). The area element is
     * |r_u × r_v| du dv, with derivatives computed by central differences.
     */
    public static double integrateParametricSurface(Expr xExpr, Expr yExpr, Expr zExpr,
                                                    Expr density, double u0, double u1,
                                                    double v0, double v1, int steps) {
        if (steps < 2 || u1 <= u0 || v1 <= v0) {
            throw new IllegalArgumentException("Нужны корректные пределы и steps ≥ 2");
        }
        double du = (u1 - u0) / steps;
        double dv = (v1 - v0) / steps;
        double sum = 0;
        for (int i = 0; i < steps; i++) {
            double u = u0 + (i + 0.5) * du;
            for (int j = 0; j < steps; j++) {
                double v = v0 + (j + 0.5) * dv;
                double h = Math.cbrt(1e-6) * Math.max(1, Math.max(Math.abs(u), Math.abs(v)));
                double[] ru = {
                        (xExpr.eval(Map.of("u", u + h, "v", v)) - xExpr.eval(Map.of("u", u - h, "v", v))) / (2 * h),
                        (yExpr.eval(Map.of("u", u + h, "v", v)) - yExpr.eval(Map.of("u", u - h, "v", v))) / (2 * h),
                        (zExpr.eval(Map.of("u", u + h, "v", v)) - zExpr.eval(Map.of("u", u - h, "v", v))) / (2 * h)
                };
                double[] rv = {
                        (xExpr.eval(Map.of("u", u, "v", v + h)) - xExpr.eval(Map.of("u", u, "v", v - h))) / (2 * h),
                        (yExpr.eval(Map.of("u", u, "v", v + h)) - yExpr.eval(Map.of("u", u, "v", v - h))) / (2 * h),
                        (zExpr.eval(Map.of("u", u, "v", v + h)) - zExpr.eval(Map.of("u", u, "v", v - h))) / (2 * h)
                };
                double crossX = ru[1] * rv[2] - ru[2] * rv[1];
                double crossY = ru[2] * rv[0] - ru[0] * rv[2];
                double crossZ = ru[0] * rv[1] - ru[1] * rv[0];
                double dS = Math.sqrt(crossX * crossX + crossY * crossY + crossZ * crossZ) * du * dv;
                double x = xExpr.eval(Map.of("u", u, "v", v));
                double y = yExpr.eval(Map.of("u", u, "v", v));
                double z = zExpr.eval(Map.of("u", u, "v", v));
                sum += density.eval(Map.of("x", x, "y", y, "z", z)) * dS;
            }
        }
        return sum;
    }

    public record EpsilonDeltaResult(double delta, double maxDeviation, boolean satisfied,
                                     int samples) {
    }

    public record LimitResult(Double left, Double right, double limit, boolean exists,
                              String classification, String explanation, boolean definedAtPoint,
                              double valueAtPoint) {
    }
}
