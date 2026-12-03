package org.example.interviewlab.math.core;

/**
 * Numerical real Fourier coefficients and partial sums on [−π, π].
 */
public final class Fourier {

    private Fourier() {
    }

    public static Series coefficients(Expr function, int terms, int steps) {
        if (terms < 1 || steps < 16) {
            throw new IllegalArgumentException("Нужно terms ≥ 1 и steps ≥ 16");
        }
        Expr x = new Expr.Var("x");
        double a0 = Numeric.integrateSimpson(function, "x", -Math.PI, Math.PI, steps) / Math.PI;
        double[] an = new double[terms + 1];
        double[] bn = new double[terms + 1];
        for (int n = 1; n <= terms; n++) {
            Expr angle = new Expr.Mul(new Expr.Num(n), x);
            Expr cos = new Expr.Mul(function, new Expr.Func("cos", angle));
            Expr sin = new Expr.Mul(function, new Expr.Func("sin", angle));
            an[n] = Numeric.integrateSimpson(cos, "x", -Math.PI, Math.PI, steps) / Math.PI;
            bn[n] = Numeric.integrateSimpson(sin, "x", -Math.PI, Math.PI, steps) / Math.PI;
        }
        return new Series(a0, an, bn);
    }

    public static double partialSum(Series series, double x) {
        double sum = series.a0() / 2;
        for (int n = 1; n < series.an().length; n++) {
            sum += series.an()[n] * Math.cos(n * x) + series.bn()[n] * Math.sin(n * x);
        }
        return sum;
    }

    public record Series(double a0, double[] an, double[] bn) {
        public double at(double x) {
            return partialSum(this, x);
        }
    }
}
