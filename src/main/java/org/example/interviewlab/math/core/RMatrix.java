package org.example.interviewlab.math.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Exact matrix over {@link Rational} with educational step recording.
 */
public final class RMatrix {

    private final Rational[][] cells;
    private final int rows;
    private final int cols;

    public RMatrix(Rational[][] cells) {
        if (cells == null || cells.length == 0) {
            throw new IllegalArgumentException("Matrix must not be empty");
        }
        this.rows = cells.length;
        this.cols = cells[0].length;
        if (cols == 0) {
            throw new IllegalArgumentException("Matrix must have at least one column");
        }
        this.cells = new Rational[rows][cols];
        for (int r = 0; r < rows; r++) {
            if (cells[r].length != cols) {
                throw new IllegalArgumentException("Ragged matrix at row " + r);
            }
            for (int c = 0; c < cols; c++) {
                this.cells[r][c] = cells[r][c] == null ? Rational.ZERO : cells[r][c];
            }
        }
    }

    public static RMatrix parse(String text) {
        List<Rational[]> parsed = new ArrayList<>();
        for (String line : text.strip().split("\\R")) {
            if (line.isBlank()) {
                continue;
            }
            String[] tokens = line.strip().split("[,;\\s]+");
            Rational[] row = new Rational[tokens.length];
            for (int i = 0; i < tokens.length; i++) {
                row[i] = Rational.parse(tokens[i]);
            }
            parsed.add(row);
        }
        return new RMatrix(parsed.toArray(Rational[][]::new));
    }

    public static RMatrix identity(int size) {
        Rational[][] data = new Rational[size][size];
        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                data[r][c] = r == c ? Rational.ONE : Rational.ZERO;
            }
        }
        return new RMatrix(data);
    }

    private static void swap(Rational[][] matrix, int a, int b) {
        Rational[] tmp = matrix[a];
        matrix[a] = matrix[b];
        matrix[b] = tmp;
    }

    public int rows() {
        return rows;
    }

    public int cols() {
        return cols;
    }

    public Rational get(int row, int col) {
        return cells[row][col];
    }

    public RMatrix add(RMatrix other) {
        requireSameShape(other);
        Rational[][] result = new Rational[rows][cols];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                result[r][c] = cells[r][c].add(other.cells[r][c]);
            }
        }
        return new RMatrix(result);
    }

    public RMatrix subtract(RMatrix other) {
        requireSameShape(other);
        Rational[][] result = new Rational[rows][cols];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                result[r][c] = cells[r][c].subtract(other.cells[r][c]);
            }
        }
        return new RMatrix(result);
    }

    public RMatrix scale(Rational factor) {
        Rational[][] result = new Rational[rows][cols];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                result[r][c] = cells[r][c].multiply(factor);
            }
        }
        return new RMatrix(result);
    }

    public RMatrix multiply(RMatrix other) {
        if (cols != other.rows) {
            throw new IllegalArgumentException("Incompatible dimensions: " + rows + "x" + cols
                    + " * " + other.rows + "x" + other.cols);
        }
        Rational[][] result = new Rational[rows][other.cols];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < other.cols; c++) {
                Rational sum = Rational.ZERO;
                for (int k = 0; k < cols; k++) {
                    sum = sum.add(cells[r][k].multiply(other.cells[k][c]));
                }
                result[r][c] = sum;
            }
        }
        return new RMatrix(result);
    }

    public RMatrix transpose() {
        Rational[][] result = new Rational[cols][rows];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                result[c][r] = cells[r][c];
            }
        }
        return new RMatrix(result);
    }

    public RMatrix minor(int skipRow, int skipCol) {
        Rational[][] result = new Rational[rows - 1][cols - 1];
        int rr = 0;
        for (int r = 0; r < rows; r++) {
            if (r == skipRow) {
                continue;
            }
            int cc = 0;
            for (int c = 0; c < cols; c++) {
                if (c == skipCol) {
                    continue;
                }
                result[rr][cc++] = cells[r][c];
            }
            rr++;
        }
        return new RMatrix(result);
    }

    public DeterminantResult determinant() {
        if (rows != cols) {
            throw new IllegalArgumentException("Determinant requires a square matrix");
        }
        if (rows <= 5) {
            return determinantLaplace();
        }
        return determinantGauss();
    }

    /**
     * Laplace expansion by the first row, with every recursive minor recorded for the UI.
     */
    public DeterminantResult determinantLaplace() {
        if (rows != cols) {
            throw new IllegalArgumentException("Determinant requires a square matrix");
        }
        List<DetStep> steps = new ArrayList<>();
        Rational value = laplace(steps, "");
        return new DeterminantResult(value, steps, "Разложение Лапласа по первой строке");
    }

    private Rational laplace(List<DetStep> steps, String path) {
        if (rows == 1) {
            steps.add(new DetStep(path + "1×1", cells[0][0].toString(), this));
            return cells[0][0];
        }
        if (rows == 2) {
            Rational value = cells[0][0].multiply(cells[1][1])
                    .subtract(cells[0][1].multiply(cells[1][0]));
            steps.add(new DetStep(path + "2×2", "ad − bc = " + cells[0][0] + "·" + cells[1][1]
                    + " − " + cells[0][1] + "·" + cells[1][0] + " = " + value, this));
            return value;
        }
        Rational sum = Rational.ZERO;
        StringBuilder expansion = new StringBuilder();
        for (int c = 0; c < cols; c++) {
            RMatrix minor = minor(0, c);
            Rational cofactor = minor.laplace(steps, path + "M1" + (c + 1) + ": ");
            Rational signed = (c % 2 == 0 ? Rational.ONE : Rational.ONE.negate())
                    .multiply(cells[0][c]).multiply(cofactor);
            sum = sum.add(signed);
            expansion.append(c == 0 ? "" : (c % 2 == 0 ? " + " : " − "))
                    .append(cells[0][c]).append("·det(M1").append(c + 1).append(")");
        }
        steps.add(new DetStep(path + rows + "×" + cols,
                expansion + " = " + sum, this));
        return sum;
    }

    /**
     * Gaussian elimination with exact fractions; used for larger matrices.
     */
    public DeterminantResult determinantGauss() {
        if (rows != cols) {
            throw new IllegalArgumentException("Determinant requires a square matrix");
        }
        Rational[][] work = copyCells();
        Rational det = Rational.ONE;
        List<DetStep> steps = new ArrayList<>();
        for (int pivot = 0; pivot < rows; pivot++) {
            int best = pivot;
            while (best < rows && work[best][pivot].equals(Rational.ZERO)) {
                best++;
            }
            if (best == rows) {
                steps.add(new DetStep("Столбец " + (pivot + 1), "Нет ненулевого ведущего элемента → det = 0",
                        new RMatrix(work)));
                return new DeterminantResult(Rational.ZERO, steps, "Гаусс");
            }
            if (best != pivot) {
                Rational[] tmp = work[pivot];
                work[pivot] = work[best];
                work[best] = tmp;
                det = det.negate();
                steps.add(new DetStep("Перестановка строк", "Строки " + (pivot + 1) + " и "
                        + (best + 1) + " меняются местами, знак меняется", new RMatrix(work)));
            }
            Rational pivotValue = work[pivot][pivot];
            det = det.multiply(pivotValue);
            for (int r = pivot + 1; r < rows; r++) {
                Rational factor = work[r][pivot].divide(pivotValue);
                for (int c = pivot; c < cols; c++) {
                    work[r][c] = work[r][c].subtract(factor.multiply(work[pivot][c]));
                }
            }
            steps.add(new DetStep("Ведущий " + pivotValue,
                    "Обнуляем элементы ниже ведущего; произведение ведущих: " + det,
                    new RMatrix(work)));
        }
        return new DeterminantResult(det, steps, "Метод Гаусса");
    }

    /**
     * Gauss–Jordan inverse.
     */
    public RMatrix inverse() {
        if (rows != cols) {
            throw new IllegalArgumentException("Inverse requires a square matrix");
        }
        Rational[][] work = new Rational[rows][cols * 2];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                work[r][c] = cells[r][c];
                work[r][c + cols] = r == c ? Rational.ONE : Rational.ZERO;
            }
        }
        for (int pivot = 0; pivot < rows; pivot++) {
            int best = pivot;
            while (best < rows && work[best][pivot].equals(Rational.ZERO)) {
                best++;
            }
            if (best == rows) {
                throw new ArithmeticException("Матрица вырождена: обратной не существует");
            }
            if (best != pivot) {
                Rational[] tmp = work[pivot];
                work[pivot] = work[best];
                work[best] = tmp;
            }
            Rational pivotValue = work[pivot][pivot];
            for (int c = 0; c < cols * 2; c++) {
                work[pivot][c] = work[pivot][c].divide(pivotValue);
            }
            for (int r = 0; r < rows; r++) {
                if (r == pivot) {
                    continue;
                }
                Rational factor = work[r][pivot];
                for (int c = 0; c < cols * 2; c++) {
                    work[r][c] = work[r][c].subtract(factor.multiply(work[pivot][c]));
                }
            }
        }
        Rational[][] result = new Rational[rows][cols];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                result[r][c] = work[r][c + cols];
            }
        }
        return new RMatrix(result);
    }

    public RMatrix solve(RMatrix rhs) {
        if (rhs.rows != rows) {
            throw new IllegalArgumentException("Right-hand side must have " + rows + " rows");
        }
        return inverse().multiply(rhs);
    }

    public int rank() {
        Rational[][] work = copyCells();
        int rank = 0;
        for (int pivot = 0; pivot < cols && rank < rows; pivot++) {
            int best = rank;
            while (best < rows && work[best][pivot].equals(Rational.ZERO)) {
                best++;
            }
            if (best == rows) {
                continue;
            }
            Rational[] tmp = work[rank];
            work[rank] = work[best];
            work[best] = tmp;
            Rational pivotValue = work[rank][pivot];
            for (int c = pivot; c < cols; c++) {
                work[rank][c] = work[rank][c].divide(pivotValue);
            }
            for (int r = 0; r < rows; r++) {
                if (r == rank) {
                    continue;
                }
                Rational factor = work[r][pivot];
                for (int c = pivot; c < cols; c++) {
                    work[r][c] = work[r][c].subtract(factor.multiply(work[rank][c]));
                }
            }
            rank++;
        }
        return rank;
    }

    /**
     * Doolittle LU with row pivoting: P·A = L·U. Throws for singular matrices, where an LU
     * decomposition without a generalised inverse does not exist.
     */
    public LuResult lu() {
        if (rows != cols) {
            throw new IllegalArgumentException("LU требует квадратную матрицу");
        }
        int n = rows;
        Rational[][] u = copyCells();
        Rational[][] l = new Rational[n][n];
        Rational[][] p = new Rational[n][n];
        for (int r = 0; r < n; r++) {
            for (int c = 0; c < n; c++) {
                l[r][c] = r == c ? Rational.ONE : Rational.ZERO;
                p[r][c] = r == c ? Rational.ONE : Rational.ZERO;
            }
        }
        for (int k = 0; k < n; k++) {
            int pivot = k;
            while (pivot < n && u[pivot][k].equals(Rational.ZERO)) {
                pivot++;
            }
            if (pivot == n) {
                throw new ArithmeticException("Матрица вырождена: LU без обобщённой обратной не существует");
            }
            if (pivot != k) {
                swap(u, pivot, k);
                swap(p, pivot, k);
                for (int c = 0; c < k; c++) {
                    Rational tmp = l[pivot][c];
                    l[pivot][c] = l[k][c];
                    l[k][c] = tmp;
                }
            }
            Rational pivotValue = u[k][k];
            for (int r = k + 1; r < n; r++) {
                Rational factor = u[r][k].divide(pivotValue);
                l[r][k] = factor;
                for (int c = k; c < n; c++) {
                    u[r][c] = u[r][c].subtract(factor.multiply(u[k][c]));
                }
            }
        }
        return new LuResult(new RMatrix(l), new RMatrix(u), new RMatrix(p));
    }

    private Rational[][] copyCells() {
        Rational[][] copy = new Rational[rows][cols];
        for (int r = 0; r < rows; r++) {
            System.arraycopy(cells[r], 0, copy[r], 0, cols);
        }
        return copy;
    }

    private void requireSameShape(RMatrix other) {
        if (rows != other.rows || cols != other.cols) {
            throw new IllegalArgumentException("Dimensions differ: " + rows + "x" + cols
                    + " vs " + other.rows + "x" + other.cols);
        }
    }

    @Override
    public String toString() {
        StringBuilder builder = new StringBuilder();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                builder.append(c == 0 ? "" : " ").append(cells[r][c]);
            }
            if (r < rows - 1) {
                builder.append('\n');
            }
        }
        return builder.toString();
    }

    public record DetStep(String title, String detail, RMatrix matrix) {
    }

    public record DeterminantResult(Rational value, List<DetStep> steps, String method) {
    }

    public record LuResult(RMatrix l, RMatrix u, RMatrix p) {
    }
}
