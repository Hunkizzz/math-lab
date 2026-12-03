package org.example.interviewlab.math.core;

import java.util.Map;

/**
 * Heuristic classification of an isolated singularity by sampling magnitudes on shrinking circles.
 * It illustrates the three cases but cannot replace a Laurent expansion; the UI says so.
 */
public final class ComplexSingularity {

    private ComplexSingularity() {
    }

    public static Result classify(Expr function, Complex center) {
        double previousMax = Double.NaN;
        double growth = 0;
        int stableDecades = 0;
        for (double radius : new double[]{1e-1, 1e-2, 1e-3, 1e-4, 1e-5, 1e-6}) {
            double min = Double.POSITIVE_INFINITY;
            double max = 0;
            boolean finite = true;
            for (int k = 0; k < 8; k++) {
                double angle = 2 * Math.PI * k / 8;
                Complex point = center.add(new Complex(radius * Math.cos(angle),
                        radius * Math.sin(angle)));
                try {
                    double magnitude = ComplexEval.eval(function, Map.of("z", point)).abs();
                    if (!Double.isFinite(magnitude)) {
                        finite = false;
                        break;
                    }
                    min = Math.min(min, magnitude);
                    max = Math.max(max, magnitude);
                } catch (RuntimeException e) {
                    finite = false;
                    break;
                }
            }
            if (!finite) {
                return new Result(Kind.POLE, 0,
                        "В окрестности точки значения неограниченны/не определены; "
                                + "проверьте полюс или существенную особенность вручную");
            }
            if (max > 1e8) {
                return new Result(Kind.POLE, estimateOrder(max, radius),
                        "Магнитуда растёт как r^-k; возможен полюс");
            }
            if (min > 0 && max / min > 100) {
                return new Result(Kind.ESSENTIAL, 0,
                        "На одной окружности магнитуда сильно меняется по углу: поведение "
                                + "похоже на существенную особенность");
            }
            if (Double.isFinite(previousMax)) {
                growth = max - previousMax;
                if (Math.abs(growth) < 1e-3 * Math.max(1, max)) {
                    stableDecades++;
                }
            }
            previousMax = max;
            if (radius == 1e-6 && stableDecades >= 3) {
                return new Result(Kind.REMOVABLE, 0,
                        "Магнитуда стабилизируется при r→0; вероятна устранимая особенность");
            }
            if (radius == 1e-6 && max > 1e3) {
                return new Result(Kind.POLE, estimateOrder(max, radius),
                        "Рост при уменьшении r указывает на полюс");
            }
        }
        return new Result(Kind.UNKNOWN, 0,
                "Численная выборка не дала устойчивого вывода; нужен ряд Лорана");
    }

    private static int estimateOrder(double magnitude, double radius) {
        if (magnitude <= 0) {
            return 0;
        }
        double order = Math.log(magnitude) / Math.log(1 / radius);
        return Math.max(1, (int) Math.round(order));
    }

    public enum Kind {
        REMOVABLE, POLE, ESSENTIAL, UNKNOWN
    }

    public record Result(Kind kind, int poleOrder, String detail) {
    }
}
