package org.example.interviewlab.math.core;

import java.math.BigInteger;

/**
 * Educational implementations of Karatsuba, Strassen and Winograd multiplication.
 */
public final class FastMath {

    private FastMath() {
    }

    public static KaratsubaResult karatsuba(BigInteger left, BigInteger right) {
        Counter counter = new Counter();
        BigInteger value = karatsuba(left.abs(), right.abs(), counter);
        if (left.signum() * right.signum() < 0) {
            value = value.negate();
        }
        return new KaratsubaResult(value, counter.calls, counter.multiplications);
    }

    private static BigInteger karatsuba(BigInteger left, BigInteger right, Counter counter) {
        counter.calls++;
        int bits = Math.max(left.bitLength(), right.bitLength());
        if (bits <= 64) {
            counter.multiplications++;
            return left.multiply(right);
        }
        int half = (bits + 1) / 2;
        BigInteger base = BigInteger.ONE.shiftLeft(half);
        BigInteger a = left.shiftRight(half);
        BigInteger b = left.subtract(a.shiftLeft(half));
        BigInteger c = right.shiftRight(half);
        BigInteger d = right.subtract(c.shiftLeft(half));

        BigInteger z0 = karatsuba(b, d, counter);
        BigInteger z2 = karatsuba(a, c, counter);
        BigInteger z1 = karatsuba(a.add(b), c.add(d), counter).subtract(z0).subtract(z2);
        return z2.shiftLeft(2 * half).add(z1.shiftLeft(half)).add(z0);
    }

    public static double[][] multiplyStandard(double[][] a, double[][] b) {
        int n = a.length;
        int m = b[0].length;
        int k = b.length;
        double[][] result = new double[n][m];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < m; j++) {
                double sum = 0;
                for (int t = 0; t < k; t++) {
                    sum += a[i][t] * b[t][j];
                }
                result[i][j] = sum;
            }
        }
        return result;
    }

    public static double[][] strassen(double[][] a, double[][] b) {
        int rows = a.length;
        int inner = b.length;
        int cols = b[0].length;
        if (a[0].length != inner) {
            throw new IllegalArgumentException("Несовместимые размеры матриц");
        }
        int size = 1;
        while (size < Math.max(Math.max(rows, cols), inner)) {
            size *= 2;
        }
        double[][] pa = pad(a, size, size);
        double[][] pb = pad(b, size, size);
        double[][] product = strassenRecursive(pa, pb, 32);
        double[][] result = new double[rows][cols];
        for (int r = 0; r < rows; r++) {
            System.arraycopy(product[r], 0, result[r], 0, cols);
        }
        return result;
    }

    private static double[][] strassenRecursive(double[][] a, double[][] b, int threshold) {
        int n = a.length;
        if (n <= threshold) {
            return multiplyStandard(a, b);
        }
        int half = n / 2;
        double[][] a11 = part(a, 0, 0, half);
        double[][] a12 = part(a, 0, half, half);
        double[][] a21 = part(a, half, 0, half);
        double[][] a22 = part(a, half, half, half);
        double[][] b11 = part(b, 0, 0, half);
        double[][] b12 = part(b, 0, half, half);
        double[][] b21 = part(b, half, 0, half);
        double[][] b22 = part(b, half, half, half);

        double[][] m1 = strassenRecursive(add(a11, a22), add(b11, b22), threshold);
        double[][] m2 = strassenRecursive(add(a21, a22), b11, threshold);
        double[][] m3 = strassenRecursive(a11, subtract(b12, b22), threshold);
        double[][] m4 = strassenRecursive(a22, subtract(b21, b11), threshold);
        double[][] m5 = strassenRecursive(add(a11, a12), b22, threshold);
        double[][] m6 = strassenRecursive(subtract(a21, a11), add(b11, b12), threshold);
        double[][] m7 = strassenRecursive(subtract(a12, a22), add(b21, b22), threshold);

        double[][] c11 = add(subtract(add(m1, m4), m5), m7);
        double[][] c12 = add(m3, m5);
        double[][] c21 = add(m2, m4);
        double[][] c22 = add(subtract(add(m1, m3), m2), m6);

        double[][] result = new double[n][n];
        for (int r = 0; r < half; r++) {
            System.arraycopy(c11[r], 0, result[r], 0, half);
            System.arraycopy(c12[r], 0, result[r], half, half);
            System.arraycopy(c21[r], 0, result[r + half], 0, half);
            System.arraycopy(c22[r], 0, result[r + half], half, half);
        }
        return result;
    }

    /**
     * Classic Winograd matrix multiplication. This is the row/column-factor Winograd algorithm,
     * not the Strassen–Winograd naming variant; see docs/mathematics-lab.md.
     */
    public static double[][] winograd(double[][] a, double[][] b) {
        int n = a.length;
        int p = a[0].length;
        int m = b[0].length;
        if (b.length != p) {
            throw new IllegalArgumentException("Несовместимые размеры матриц");
        }
        double[] rowFactor = new double[n];
        for (int i = 0; i < n; i++) {
            for (int k = 0; k < p / 2; k++) {
                rowFactor[i] += a[i][2 * k] * a[i][2 * k + 1];
            }
        }
        double[] colFactor = new double[m];
        for (int j = 0; j < m; j++) {
            for (int k = 0; k < p / 2; k++) {
                colFactor[j] += b[2 * k][j] * b[2 * k + 1][j];
            }
        }
        double[][] result = new double[n][m];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < m; j++) {
                double sum = -rowFactor[i] - colFactor[j];
                for (int k = 0; k < p / 2; k++) {
                    sum += (a[i][2 * k] + b[2 * k + 1][j])
                            * (a[i][2 * k + 1] + b[2 * k][j]);
                }
                if (p % 2 != 0) {
                    sum += a[i][p - 1] * b[p - 1][j];
                }
                result[i][j] = sum;
            }
        }
        return result;
    }

    private static double[][] part(double[][] matrix, int row, int col, int size) {
        double[][] result = new double[size][size];
        for (int r = 0; r < size; r++) {
            System.arraycopy(matrix[row + r], col, result[r], 0, size);
        }
        return result;
    }

    private static double[][] add(double[][] a, double[][] b) {
        double[][] result = new double[a.length][a[0].length];
        for (int r = 0; r < a.length; r++) {
            for (int c = 0; c < a[0].length; c++) {
                result[r][c] = a[r][c] + b[r][c];
            }
        }
        return result;
    }

    private static double[][] subtract(double[][] a, double[][] b) {
        double[][] result = new double[a.length][a[0].length];
        for (int r = 0; r < a.length; r++) {
            for (int c = 0; c < a[0].length; c++) {
                result[r][c] = a[r][c] - b[r][c];
            }
        }
        return result;
    }

    private static double[][] pad(double[][] source, int rows, int cols) {
        double[][] result = new double[rows][cols];
        for (int r = 0; r < source.length; r++) {
            System.arraycopy(source[r], 0, result[r], 0, source[r].length);
        }
        return result;
    }

    public record KaratsubaResult(BigInteger value, long recursiveCalls, long multiplications) {
    }

    private static final class Counter {
        private long calls;
        private long multiplications;
    }
}
