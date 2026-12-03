package org.example.interviewlab.math.core;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

/**
 * Exact combinatorics on BigInteger values.
 */
public final class Combinatorics {

    private Combinatorics() {
    }

    public static BigInteger factorial(int n) {
        if (n < 0) {
            throw new IllegalArgumentException("n должно быть ≥ 0");
        }
        BigInteger result = BigInteger.ONE;
        for (int i = 2; i <= n; i++) {
            result = result.multiply(BigInteger.valueOf(i));
        }
        return result;
    }

    public static BigInteger permutations(int n, int k) {
        if (n < 0 || k < 0 || k > n) {
            throw new IllegalArgumentException("Нужно 0 ≤ k ≤ n");
        }
        BigInteger result = BigInteger.ONE;
        for (int i = 0; i < k; i++) {
            result = result.multiply(BigInteger.valueOf(n - i));
        }
        return result;
    }

    public static BigInteger combinations(int n, int k) {
        if (n < 0 || k < 0 || k > n) {
            throw new IllegalArgumentException("Нужно 0 ≤ k ≤ n");
        }
        int kk = Math.min(k, n - k);
        BigInteger result = BigInteger.ONE;
        for (int i = 1; i <= kk; i++) {
            result = result.multiply(BigInteger.valueOf(n - kk + i))
                    .divide(BigInteger.valueOf(i));
        }
        return result;
    }

    /**
     * Multiset permutations: n! / (n1! n2! ...).
     */
    public static BigInteger multisetPermutations(int[] multiplicities) {
        int total = 0;
        BigInteger denominator = BigInteger.ONE;
        for (int value : multiplicities) {
            if (value < 0) {
                throw new IllegalArgumentException("Кратности должны быть ≥ 0");
            }
            total += value;
            denominator = denominator.multiply(factorial(value));
        }
        return factorial(total).divide(denominator);
    }

    public static BigInteger catalan(int n) {
        if (n < 0) {
            throw new IllegalArgumentException("n должно быть ≥ 0");
        }
        return combinations(2 * n, n).divide(BigInteger.valueOf(n + 1));
    }

    public static List<BigInteger> pascalRow(int n) {
        List<BigInteger> row = new ArrayList<>(n + 1);
        for (int k = 0; k <= n; k++) {
            row.add(combinations(n, k));
        }
        return row;
    }

    public static List<BigInteger> binomialCoefficients(int n) {
        return pascalRow(n);
    }

    /**
     * Number of lattice paths from (0,0) to (right,down) moving only right/down.
     */
    public static BigInteger latticePaths(int right, int down) {
        return combinations(right + down, right);
    }

    /**
     * Inclusion–exclusion for the size of a union given |A_i| and intersections.
     */
    public static long inclusionExclusion(long[] single, long[] pairIntersections) {
        long total = 0;
        for (long value : single) {
            total += value;
        }
        for (long value : pairIntersections) {
            total -= value;
        }
        return total;
    }

    public static BigInteger derangements(int n) {
        if (n < 0) {
            throw new IllegalArgumentException("n должно быть ≥ 0");
        }
        BigInteger a = BigInteger.ONE;
        BigInteger b = BigInteger.ZERO;
        for (int i = 1; i <= n; i++) {
            BigInteger next = BigInteger.valueOf(i - 1).multiply(a.add(b));
            a = b;
            b = next;
        }
        return n == 0 ? BigInteger.ONE : b;
    }
}
