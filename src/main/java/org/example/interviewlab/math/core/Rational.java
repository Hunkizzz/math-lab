package org.example.interviewlab.math.core;

import java.math.BigInteger;

/**
 * Exact rational number with normalised denominator and canonical sign.
 */
public record Rational(BigInteger numerator, BigInteger denominator) implements Comparable<Rational> {

    public static final Rational ZERO = new Rational(BigInteger.ZERO, BigInteger.ONE);
    public static final Rational ONE = new Rational(BigInteger.ONE, BigInteger.ONE);

    public Rational {
        if (denominator.signum() == 0) {
            throw new ArithmeticException("Denominator must not be zero");
        }
        if (denominator.signum() < 0) {
            numerator = numerator.negate();
            denominator = denominator.negate();
        }
        BigInteger gcd = numerator.gcd(denominator);
        if (!gcd.equals(BigInteger.ONE)) {
            numerator = numerator.divide(gcd);
            denominator = denominator.divide(gcd);
        }
    }

    public static Rational of(long value) {
        return new Rational(BigInteger.valueOf(value), BigInteger.ONE);
    }

    public static Rational of(BigInteger value) {
        return new Rational(value, BigInteger.ONE);
    }

    public static Rational of(long numerator, long denominator) {
        return new Rational(BigInteger.valueOf(numerator), BigInteger.valueOf(denominator));
    }

    /**
     * Accepts {@code 3}, {@code -5}, {@code 2/7} and decimal values with a finite fraction.
     */
    public static Rational parse(String text) {
        String value = text == null ? "" : text.strip();
        if (value.isEmpty()) {
            throw new IllegalArgumentException("Empty number");
        }
        int slash = value.indexOf('/');
        if (slash >= 0) {
            return new Rational(new BigInteger(value.substring(0, slash).strip()),
                    new BigInteger(value.substring(slash + 1).strip()));
        }
        if (value.contains(".")) {
            int dot = value.indexOf('.');
            String sign = value.startsWith("-") ? "-" : "";
            String digits = value.replace("-", "").replace(".", "");
            int scale = value.length() - dot - 1;
            return new Rational(new BigInteger(sign + digits), BigInteger.TEN.pow(scale));
        }
        return new Rational(new BigInteger(value), BigInteger.ONE);
    }

    public Rational add(Rational other) {
        return new Rational(numerator.multiply(other.denominator)
                .add(other.numerator.multiply(denominator)),
                denominator.multiply(other.denominator));
    }

    public Rational subtract(Rational other) {
        return add(other.negate());
    }

    public Rational multiply(Rational other) {
        return new Rational(numerator.multiply(other.numerator), denominator.multiply(other.denominator));
    }

    public Rational divide(Rational other) {
        if (other.numerator.signum() == 0) {
            throw new ArithmeticException("Division by zero");
        }
        return new Rational(numerator.multiply(other.denominator), denominator.multiply(other.numerator));
    }

    public Rational negate() {
        return new Rational(numerator.negate(), denominator);
    }

    public Rational abs() {
        return numerator.signum() < 0 ? negate() : this;
    }

    public Rational pow(int exponent) {
        if (exponent == 0) {
            return ONE;
        }
        if (exponent < 0) {
            return pow(-exponent).reciprocal();
        }
        return new Rational(numerator.pow(exponent), denominator.pow(exponent));
    }

    public Rational reciprocal() {
        if (numerator.signum() == 0) {
            throw new ArithmeticException("Division by zero");
        }
        return new Rational(denominator, numerator);
    }

    public boolean isInteger() {
        return denominator.equals(BigInteger.ONE);
    }

    public double toDouble() {
        return numerator.doubleValue() / denominator.doubleValue();
    }

    public BigInteger toBigIntegerExact() {
        if (!isInteger()) {
            throw new ArithmeticException("Not an integer: " + this);
        }
        return numerator;
    }

    @Override
    public int compareTo(Rational other) {
        return numerator.multiply(other.denominator).compareTo(other.numerator.multiply(denominator));
    }

    @Override
    public String toString() {
        return isInteger() ? numerator.toString() : numerator + "/" + denominator;
    }
}
