package org.example.interviewlab.math.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Numerical Laurent coefficients around an isolated point.
 */
public final class ComplexSeries {

    private ComplexSeries() {
    }

    /**
     * c_n = (1/2πi)∮ f(z)/(z−z₀)^{n+1} dz on a circle around z₀. The result is a numerical
     * approximation; the circle must lie inside an annulus where f is holomorphic.
     */
    public static List<Coefficient> laurent(Expr function, Complex center, double radius,
                                            int minOrder, int maxOrder, int steps) {
        if (radius <= 0 || minOrder > maxOrder || steps < 32) {
            throw new IllegalArgumentException("Нужны radius > 0, minOrder ≤ maxOrder, steps ≥ 32");
        }
        List<Coefficient> result = new ArrayList<>();
        double dt = 2 * Math.PI / steps;
        for (int order = minOrder; order <= maxOrder; order++) {
            Complex sum = Complex.ZERO;
            for (int k = 0; k < steps; k++) {
                double t = (k + 0.5) * dt;
                Complex w = new Complex(radius * Math.cos(t), radius * Math.sin(t));
                Complex z = center.add(w);
                Complex fz = ComplexEval.eval(function, Map.of("z", z));
                Complex denominator = power(w, order + 1);
                Complex dz = new Complex(-radius * Math.sin(t), radius * Math.cos(t))
                        .multiply(new Complex(dt, 0));
                sum = sum.add(fz.divide(denominator).multiply(dz));
            }
            result.add(new Coefficient(order,
                    sum.divide(new Complex(0, 2 * Math.PI))));
        }
        return result;
    }

    private static Complex power(Complex base, int exponent) {
        if (exponent == 0) {
            return Complex.ONE;
        }
        if (exponent < 0) {
            return Complex.ONE.divide(power(base, -exponent));
        }
        Complex result = Complex.ONE;
        for (int i = 0; i < exponent; i++) {
            result = result.multiply(base);
        }
        return result;
    }

    public record Coefficient(int order, Complex value) {
    }
}
