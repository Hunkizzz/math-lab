package org.example.interviewlab.math.core;

import java.util.Map;

/**
 * Series helpers with explicit, testable convergence checks.
 */
public final class Series {

    private Series() {
    }

    public static double geometricSum(double first, double ratio, int terms) {
        if (terms < 0) {
            throw new IllegalArgumentException("Число членов должно быть ≥ 0");
        }
        if (Math.abs(ratio - 1) < 1e-15) {
            return first * terms;
        }
        return first * (1 - Math.pow(ratio, terms)) / (1 - ratio);
    }

    public static double sum(Expr term, String variable, int from, int to) {
        if (to < from) {
            throw new IllegalArgumentException("Верхняя граница меньше нижней");
        }
        double sum = 0;
        for (int i = from; i <= to; i++) {
            sum += term.eval(Map.of(variable, (double) i));
        }
        return sum;
    }

    public static double pSeries(int p) {
        if (p <= 1) {
            throw new IllegalArgumentException("p-ряд сходится только при p > 1");
        }
        // A finite partial sum is returned as an illustration, never as the exact infinite sum.
        return sum(new Expr.Div(new Expr.Num(1), new Expr.Pow(new Expr.Var("n"), new Expr.Num(p))),
                "n", 1, 200_000);
    }

    /**
     * Ratio test by sampling |a_{n+1}/a_n|; a limit of exactly 1 is reported as inconclusive.
     */
    public static Convergence ratioTest(Expr term, String variable) {
        double previous = Double.NaN;
        double value = Double.NaN;
        for (int n : new int[]{10, 50, 100, 500}) {
            double current = ratio(term, variable, n);
            if (!Double.isFinite(current)) {
                return new Convergence("признак Даламбера", false, false,
                        "отношение не определено или бесконечно", n);
            }
            previous = value;
            value = current;
        }
        String detail = String.format(java.util.Locale.ROOT,
                "|a_{n+1}/a_n| → %.6f (выборка до n=500)", value);
        if (value < 0.99) {
            return new Convergence("признак Даламбера", true, false, detail, 500);
        }
        if (value > 1.01) {
            return new Convergence("признак Даламбера", false, true, detail, 500);
        }
        return new Convergence("признак Даламбера", false, false,
                detail + "; предел близок к 1 — признак не даёт ответа", 500);
    }

    public static Convergence rootTest(Expr term, String variable) {
        double value = Double.NaN;
        for (int n : new int[]{10, 50, 100, 500}) {
            double a = Math.abs(term.eval(Map.of(variable, (double) n)));
            value = Math.pow(a, 1.0 / n);
        }
        String detail = String.format(java.util.Locale.ROOT,
                "|a_n|^(1/n) → %.6f", value);
        if (value < 0.99) {
            return new Convergence("радикальный признак Коши", true, false, detail, 500);
        }
        if (value > 1.01) {
            return new Convergence("радикальный признак Коши", false, true, detail, 500);
        }
        return new Convergence("радикальный признак Коши", false, false,
                detail + "; предел близок к 1 — признак не даёт ответа", 500);
    }

    public static Convergence geometric(double first, double ratio) {
        if (Math.abs(ratio) < 1) {
            return new Convergence("геометрический ряд", true, false,
                    "|r| < 1, сумма = " + first / (1 - ratio), 0);
        }
        if (Math.abs(ratio) >= 1) {
            return new Convergence("геометрический ряд", false, true,
                    "|r| ≥ 1, члены не стремятся к нулю достаточно быстро", 0);
        }
        return new Convergence("геометрический ряд", false, false, "не определено", 0);
    }

    private static double ratio(Expr term, String variable, int n) {
        double current = term.eval(Map.of(variable, (double) n));
        double next = term.eval(Map.of(variable, (double) (n + 1)));
        if (Math.abs(current) < 1e-300) {
            return Double.NaN;
        }
        return Math.abs(next / current);
    }

    /**
     * Leibniz test for an alternating series: |a_n| must decrease monotonically to zero. The
     * remainder after N terms is bounded by |a_{N+1}|.
     */
    public static Leibniz leibniz(Expr term, String variable) {
        int n = 100;
        double current = term.eval(Map.of(variable, (double) n));
        double next = term.eval(Map.of(variable, (double) (n + 1)));
        double after = term.eval(Map.of(variable, (double) (n + 2)));
        boolean alternating = current * next < 0 && next * after < 0;
        boolean decreasing = Math.abs(next) < Math.abs(current)
                && Math.abs(after) < Math.abs(next);
        boolean tendsToZero = Math.abs(next) < Math.abs(current) * 0.999;
        boolean applies = alternating && decreasing && tendsToZero;
        String detail = String.format(java.util.Locale.ROOT,
                "a100=%.6g, a101=%.6g, a102=%.6g; чередование=%s, убывание=%s",
                current, next, after, alternating, decreasing);
        return new Leibniz(applies, applies ? Math.abs(next) : Double.NaN,
                "признак Лейбница", detail);
    }

    public record Convergence(String test, boolean converges, boolean diverges,
                              String detail, int sampledTo) {
        public String verdict() {
            return converges ? "сходится" : diverges ? "расходится" : "признак не даёт ответа";
        }
    }

    public record Leibniz(boolean applies, double remainderBound, String test, String detail) {
    }
}
