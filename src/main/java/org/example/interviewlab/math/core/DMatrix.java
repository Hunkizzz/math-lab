package org.example.interviewlab.math.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Dense double matrix used for numerical linear algebra (QR and symmetric eigensolver).
 */
public final class DMatrix {

    private final double[][] cells;
    private final int rows;
    private final int cols;

    public DMatrix(double[][] cells) {
        if (cells == null || cells.length == 0 || cells[0].length == 0) {
            throw new IllegalArgumentException("Пустая матрица");
        }
        this.rows = cells.length;
        this.cols = cells[0].length;
        this.cells = new double[rows][cols];
        for (int r = 0; r < rows; r++) {
            if (cells[r].length != cols) {
                throw new IllegalArgumentException("Рваная матрица в строке " + r);
            }
            System.arraycopy(cells[r], 0, this.cells[r], 0, cols);
        }
    }

    public static DMatrix parse(String text) {
        List<double[]> rowsList = new ArrayList<>();
        for (String line : text.strip().split("\\R")) {
            if (line.isBlank()) {
                continue;
            }
            String[] tokens = line.strip().split("[,;\\s]+");
            double[] row = new double[tokens.length];
            for (int i = 0; i < tokens.length; i++) {
                row[i] = Double.parseDouble(tokens[i]);
            }
            rowsList.add(row);
        }
        return new DMatrix(rowsList.toArray(double[][]::new));
    }

    public static DMatrix identity(int size) {
        double[][] data = new double[size][size];
        for (int i = 0; i < size; i++) {
            data[i][i] = 1;
        }
        return new DMatrix(data);
    }

    private static Complex polynomial(double[] coefficients, Complex z) {
        Complex result = Complex.ZERO;
        for (double coefficient : coefficients) {
            result = result.multiply(z).add(new Complex(coefficient, 0));
        }
        return result;
    }

    private static String trim(double value) {
        if (Math.abs(value - Math.rint(value)) < 1e-9) {
            return Long.toString(Math.round(value));
        }
        return String.format(Locale.ROOT, "%.6g", value);
    }

    public int rows() {
        return rows;
    }

    public int cols() {
        return cols;
    }

    public double get(int row, int col) {
        return cells[row][col];
    }

    public double[][] toArray() {
        double[][] copy = new double[rows][cols];
        for (int r = 0; r < rows; r++) {
            System.arraycopy(cells[r], 0, copy[r], 0, cols);
        }
        return copy;
    }

    public DMatrix multiply(DMatrix other) {
        if (cols != other.rows) {
            throw new IllegalArgumentException("Несовместимые размеры");
        }
        double[][] result = new double[rows][other.cols];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < other.cols; c++) {
                double sum = 0;
                for (int k = 0; k < cols; k++) {
                    sum += cells[r][k] * other.cells[k][c];
                }
                result[r][c] = sum;
            }
        }
        return new DMatrix(result);
    }

    public DMatrix add(DMatrix other) {
        if (rows != other.rows || cols != other.cols) {
            throw new IllegalArgumentException("Несовместимые размеры");
        }
        double[][] result = new double[rows][cols];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                result[r][c] = cells[r][c] + other.cells[r][c];
            }
        }
        return new DMatrix(result);
    }

    public DMatrix scale(double factor) {
        double[][] result = new double[rows][cols];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                result[r][c] = cells[r][c] * factor;
            }
        }
        return new DMatrix(result);
    }

    public DMatrix transpose() {
        double[][] result = new double[cols][rows];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                result[c][r] = cells[r][c];
            }
        }
        return new DMatrix(result);
    }

    /**
     * Modified Gram–Schmidt QR for tall or square matrices with independent columns.
     */
    public QrResult qr() {
        if (rows < cols) {
            throw new IllegalArgumentException("QR реализован для матриц с rows ≥ cols");
        }
        double[][] q = new double[rows][cols];
        double[][] r = new double[cols][cols];
        for (int j = 0; j < cols; j++) {
            double[] v = new double[rows];
            for (int i = 0; i < rows; i++) {
                v[i] = cells[i][j];
            }
            for (int i = 0; i < j; i++) {
                double dot = 0;
                for (int k = 0; k < rows; k++) {
                    dot += q[k][i] * v[k];
                }
                r[i][j] = dot;
                for (int k = 0; k < rows; k++) {
                    v[k] -= dot * q[k][i];
                }
            }
            double norm = 0;
            for (int k = 0; k < rows; k++) {
                norm += v[k] * v[k];
            }
            norm = Math.sqrt(norm);
            if (norm < 1e-12) {
                throw new ArithmeticException("Столбцы линейно зависимы: QR без регуляризации невозможен");
            }
            r[j][j] = norm;
            for (int k = 0; k < rows; k++) {
                q[k][j] = v[k] / norm;
            }
        }
        return new QrResult(new DMatrix(q), new DMatrix(r));
    }

    /**
     * Jacobi eigensolver for real symmetric matrices.
     */
    public EigenResult jacobiEigen(int maxIterations) {
        if (rows != cols) {
            throw new IllegalArgumentException("Собственные значения требуют квадратной матрицы");
        }
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (Math.abs(cells[r][c] - cells[c][r]) > 1e-9) {
                    throw new IllegalArgumentException("Матрица не симметрична; нужен общий eigensolver");
                }
            }
        }
        int n = rows;
        double[][] a = new double[n][n];
        double[][] v = new double[n][n];
        for (int r = 0; r < n; r++) {
            System.arraycopy(cells[r], 0, a[r], 0, n);
            v[r][r] = 1;
        }
        for (int iteration = 0; iteration < Math.max(20, maxIterations); iteration++) {
            int p = 0;
            int q = 1;
            double max = 0;
            for (int i = 0; i < n; i++) {
                for (int j = i + 1; j < n; j++) {
                    if (Math.abs(a[i][j]) > max) {
                        max = Math.abs(a[i][j]);
                        p = i;
                        q = j;
                    }
                }
            }
            if (max < 1e-12) {
                break;
            }
            double theta = 0.5 * Math.atan2(2 * a[p][q], a[q][q] - a[p][p]);
            double c = Math.cos(theta);
            double s = Math.sin(theta);
            for (int k = 0; k < n; k++) {
                double akp = a[k][p];
                double akq = a[k][q];
                a[k][p] = c * akp - s * akq;
                a[k][q] = s * akp + c * akq;
            }
            for (int k = 0; k < n; k++) {
                double apk = a[p][k];
                double aqk = a[q][k];
                a[p][k] = c * apk - s * aqk;
                a[q][k] = s * apk + c * aqk;
            }
            for (int k = 0; k < n; k++) {
                double vkp = v[k][p];
                double vkq = v[k][q];
                v[k][p] = c * vkp - s * vkq;
                v[k][q] = s * vkp + c * vkq;
            }
        }
        double[] values = new double[n];
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            values[i] = a[i][i];
            order.add(i);
        }
        order.sort((left, right) -> Double.compare(values[right], values[left]));
        double[] sortedValues = new double[n];
        double[][] vectors = new double[n][n];
        for (int i = 0; i < n; i++) {
            int source = order.get(i);
            sortedValues[i] = values[source];
            for (int r = 0; r < n; r++) {
                vectors[r][i] = v[r][source];
            }
        }
        return new EigenResult(sortedValues, new DMatrix(vectors));
    }

    /**
     * Thin SVD A = U·S·Vᵀ via the symmetric eigenproblem AᵀA. Only the first min(rows,cols)
     * singular triplets are returned; zero singular values are reported honestly and can make
     * the corresponding U columns degenerate.
     */
    public SvdResult svd() {
        DMatrix ata = transpose().multiply(this);
        EigenResult eigen = ata.jacobiEigen(1000);
        int k = Math.min(rows, cols);
        double[][] u = new double[rows][k];
        double[][] s = new double[k][k];
        double[][] v = new double[cols][k];
        for (int i = 0; i < k; i++) {
            double sigma = Math.sqrt(Math.max(0, eigen.values()[i]));
            s[i][i] = sigma;
            for (int r = 0; r < cols; r++) {
                v[r][i] = eigen.vectors().get(r, i);
            }
            if (sigma > 1e-10) {
                for (int r = 0; r < rows; r++) {
                    double sum = 0;
                    for (int c = 0; c < cols; c++) {
                        sum += cells[r][c] * v[c][i];
                    }
                    u[r][i] = sum / sigma;
                }
            }
        }
        return new SvdResult(new DMatrix(u), new DMatrix(s), new DMatrix(v));
    }

    /**
     * Characteristic polynomial coefficients using Faddeev–LeVerrier:
     * p(λ) = λⁿ + c₁λⁿ⁻¹ + … + cₙ.
     */
    public double[] characteristicCoefficients() {
        if (rows != cols) {
            throw new IllegalArgumentException("Характеристический полином требует квадратной матрицы");
        }
        int n = rows;
        double[] coefficients = new double[n + 1];
        coefficients[0] = 1;
        DMatrix m = identity(n);
        for (int k = 1; k <= n; k++) {
            DMatrix am = multiply(m);
            double trace = 0;
            for (int i = 0; i < n; i++) {
                trace += am.get(i, i);
            }
            double c = -trace / k;
            coefficients[k] = c;
            m = am.add(identity(n).scale(c));
        }
        return coefficients;
    }

    /**
     * All complex eigenvalues of a real matrix via the characteristic polynomial and
     * Durand–Kerner root finding. Intended for small educational matrices (n ≤ 8); repeated
     * roots can be slow to converge.
     */
    public ComplexEigenResult eigenvalues() {
        if (rows != cols) {
            throw new IllegalArgumentException("Собственные значения требуют квадратной матрицы");
        }
        int n = rows;
        if (n > 8) {
            throw new IllegalArgumentException("Общий спектр реализован для n ≤ 8");
        }
        double[] coefficients = characteristicCoefficients();
        Complex[] roots = new Complex[n];
        Complex seed = new Complex(0.4, 0.9);
        for (int i = 0; i < n; i++) {
            Complex value = Complex.ONE;
            for (int k = 0; k <= i; k++) {
                value = value.multiply(seed);
            }
            roots[i] = value;
        }
        int iteration = 0;
        boolean converged = false;
        for (; iteration < 2000; iteration++) {
            double maxDelta = 0;
            for (int i = 0; i < n; i++) {
                Complex denominator = Complex.ONE;
                for (int j = 0; j < n; j++) {
                    if (i != j) {
                        denominator = denominator.multiply(roots[i].subtract(roots[j]));
                    }
                }
                if (denominator.abs() < 1e-18) {
                    denominator = new Complex(1e-18, 0);
                }
                Complex delta = polynomial(coefficients, roots[i]).divide(denominator);
                roots[i] = roots[i].subtract(delta);
                maxDelta = Math.max(maxDelta, delta.abs());
            }
            if (maxDelta < 1e-12) {
                converged = true;
                break;
            }
        }
        java.util.Arrays.sort(roots, (left, right) -> {
            int real = Double.compare(right.re(), left.re());
            return real != 0 ? real : Double.compare(right.im(), left.im());
        });
        return new ComplexEigenResult(roots, converged, iteration);
    }

    @Override
    public String toString() {
        StringBuilder builder = new StringBuilder();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                builder.append(c == 0 ? "" : " ").append(trim(cells[r][c]));
            }
            if (r < rows - 1) {
                builder.append('\n');
            }
        }
        return builder.toString();
    }

    public record QrResult(DMatrix q, DMatrix r) {
    }

    public record EigenResult(double[] values, DMatrix vectors) {
    }

    public record ComplexEigenResult(Complex[] values, boolean converged, int iterations) {
    }

    public record SvdResult(DMatrix u, DMatrix s, DMatrix v) {
        public DMatrix reconstruct() {
            return u.multiply(s).multiply(v.transpose());
        }

        public double[] singularValues() {
            double[] result = new double[Math.min(u.cols(), v.cols())];
            for (int i = 0; i < result.length; i++) {
                result[i] = s.get(i, i);
            }
            return result;
        }
    }
}
