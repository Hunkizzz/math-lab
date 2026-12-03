package org.example.interviewlab.math.core;

/**
 * Complex number with the usual arithmetic; educational double precision.
 */
public record Complex(double re, double im) {

    public static final Complex ZERO = new Complex(0, 0);
    public static final Complex ONE = new Complex(1, 0);
    public static final Complex I = new Complex(0, 1);

    private static String trim(double value) {
        if (Math.abs(value - Math.rint(value)) < 1e-10) {
            return Long.toString(Math.round(value));
        }
        return String.format(java.util.Locale.ROOT, "%.6f", value).replaceAll("0+$", "")
                .replaceAll("\\.$", "");
    }

    public Complex add(Complex other) {
        return new Complex(re + other.re, im + other.im);
    }

    public Complex subtract(Complex other) {
        return new Complex(re - other.re, im - other.im);
    }

    public Complex multiply(Complex other) {
        return new Complex(re * other.re - im * other.im, re * other.im + im * other.re);
    }

    public Complex divide(Complex other) {
        double denominator = other.re * other.re + other.im * other.im;
        if (denominator == 0) {
            throw new ArithmeticException("Деление на ноль");
        }
        return new Complex((re * other.re + im * other.im) / denominator,
                (im * other.re - re * other.im) / denominator);
    }

    public Complex conjugate() {
        return new Complex(re, -im);
    }

    public Complex negate() {
        return new Complex(-re, -im);
    }

    public double abs() {
        return Math.hypot(re, im);
    }

    public double arg() {
        return Math.atan2(im, re);
    }

    public boolean isReal() {
        return Math.abs(im) < 1e-12;
    }

    @Override
    public String toString() {
        if (Math.abs(im) < 1e-12) {
            return trim(re);
        }
        if (Math.abs(re) < 1e-12) {
            return trim(im) + "i";
        }
        return trim(re) + (im >= 0 ? " + " : " − ") + trim(Math.abs(im)) + "i";
    }
}
