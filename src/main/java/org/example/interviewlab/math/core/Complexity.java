package org.example.interviewlab.math.core;

import java.util.Locale;

/**
 * Master theorem for divide-and-conquer recurrences T(n)=aT(n/b)+Θ(n^d).
 */
public final class Complexity {

    private Complexity() {
    }

    public static MasterResult masterTheorem(int a, int b, double d) {
        if (a < 1 || b < 2 || d < 0) {
            throw new IllegalArgumentException("Нужно a ≥ 1, b ≥ 2, d ≥ 0");
        }
        double critical = Math.log(a) / Math.log(b);
        double tolerance = 1e-9;
        if (d < critical - tolerance) {
            return new MasterResult(critical, 1,
                    "Θ(n^" + format(critical) + ")",
                    "Листья доминируют: d=" + format(d) + " < log_b(a)=" + format(critical));
        }
        if (Math.abs(d - critical) <= tolerance) {
            return new MasterResult(critical, 2,
                    "Θ(n^" + format(d) + " · log n)",
                    "Уровни сопоставимы: d = log_b(a) = " + format(critical));
        }
        return new MasterResult(critical, 3,
                "Θ(n^" + format(d) + ")",
                "Корень доминирует: d=" + format(d) + " > log_b(a)=" + format(critical));
    }

    private static String format(double value) {
        if (Math.abs(value - Math.rint(value)) < 1e-9) {
            return Long.toString(Math.round(value));
        }
        return String.format(Locale.ROOT, "%.4f", value);
    }

    public record MasterResult(double criticalExponent, int caseNumber, String complexity,
                               String explanation) {
    }
}
