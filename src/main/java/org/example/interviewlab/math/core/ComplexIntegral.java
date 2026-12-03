package org.example.interviewlab.math.core;

import java.util.Map;

/**
 * Numerical contour integrals of complex functions over circles.
 */
public final class ComplexIntegral {

    private ComplexIntegral() {
    }

    public static Complex contourCircle(Expr function, Complex center, double radius, int steps) {
        if (radius <= 0 || steps < 8) {
            throw new IllegalArgumentException("Радиус > 0 и steps ≥ 8");
        }
        Complex sum = Complex.ZERO;
        double dt = 2 * Math.PI / steps;
        for (int i = 0; i < steps; i++) {
            double t = (i + 0.5) * dt;
            Complex onCircle = new Complex(Math.cos(t), Math.sin(t));
            Complex z = center.add(onCircle.multiply(new Complex(radius, 0)));
            Complex dz = new Complex(-Math.sin(t), Math.cos(t))
                    .multiply(new Complex(radius, 0)).multiply(new Complex(dt, 0));
            Complex value = ComplexEval.eval(function, Map.of("z", z));
            sum = sum.add(value.multiply(dz));
        }
        return sum;
    }

    /**
     * Numerical residue at a center: (1/2πi)∮f(z)dz. It equals the sum of residues inside the
     * circle; use a small radius around an isolated singularity to isolate one residue.
     */
    public static Complex residue(Expr function, Complex center, double radius, int steps) {
        Complex integral = contourCircle(function, center, radius, steps);
        return integral.divide(new Complex(0, 2 * Math.PI));
    }
}
