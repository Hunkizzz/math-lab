package org.example.interviewlab.math.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Dense complex matrix and the Hermitian operations required by the linear-algebra lab.
 */
public final class ComplexMatrix {

    private final Complex[][] cells;
    private final int rows;
    private final int cols;

    public ComplexMatrix(Complex[][] cells) {
        if (cells == null || cells.length == 0 || cells[0].length == 0) {
            throw new IllegalArgumentException("Пустая матрица");
        }
        this.rows = cells.length;
        this.cols = cells[0].length;
        this.cells = new Complex[rows][cols];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                this.cells[r][c] = cells[r][c] == null ? Complex.ZERO : cells[r][c];
            }
        }
    }

    public static ComplexMatrix parse(String text) {
        List<Complex[]> rowsList = new ArrayList<>();
        for (String line : text.strip().split("\\R")) {
            if (line.isBlank()) {
                continue;
            }
            String[] tokens = line.strip().split("[,;\\s]+");
            Complex[] row = new Complex[tokens.length];
            for (int i = 0; i < tokens.length; i++) {
                row[i] = parseComplex(tokens[i]);
            }
            rowsList.add(row);
        }
        return new ComplexMatrix(rowsList.toArray(Complex[][]::new));
    }

    public static Complex parseComplex(String token) {
        String value = token.strip().replace("i", "j").replace(" ", "");
        int j = value.indexOf('j');
        if (j < 0) {
            return new Complex(Double.parseDouble(value), 0);
        }
        String re = value.substring(0, j);
        String im = value.substring(j + 1);
        if (im.isEmpty() || im.equals("+")) {
            im = "1";
        } else if (im.equals("-")) {
            im = "-1";
        }
        if (re.isEmpty()) {
            re = "0";
        } else if (re.equals("+")) {
            re = "0";
        } else if (re.endsWith("+") || re.endsWith("-")) {
            if (im.equals("1")) {
                im = re.endsWith("-") ? "-1" : "1";
            }
            re = re.substring(0, re.length() - 1);
        }
        return new Complex(re.isEmpty() ? 0 : Double.parseDouble(re), Double.parseDouble(im));
    }

    public int rows() {
        return rows;
    }

    public int cols() {
        return cols;
    }

    public Complex get(int row, int col) {
        return cells[row][col];
    }

    public ComplexMatrix conjugateTranspose() {
        Complex[][] result = new Complex[cols][rows];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                result[c][r] = cells[r][c].conjugate();
            }
        }
        return new ComplexMatrix(result);
    }

    public ComplexMatrix multiply(ComplexMatrix other) {
        if (cols != other.rows) {
            throw new IllegalArgumentException("Несовместимые размеры");
        }
        Complex[][] result = new Complex[rows][other.cols];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < other.cols; c++) {
                Complex sum = Complex.ZERO;
                for (int k = 0; k < cols; k++) {
                    sum = sum.add(cells[r][k].multiply(other.cells[k][c]));
                }
                result[r][c] = sum;
            }
        }
        return new ComplexMatrix(result);
    }

    public boolean isHermitian(double tolerance) {
        if (rows != cols) {
            return false;
        }
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                Complex left = cells[r][c];
                Complex right = cells[c][r].conjugate();
                if (Math.abs(left.re() - right.re()) > tolerance
                        || Math.abs(left.im() - right.im()) > tolerance) {
                    return false;
                }
            }
        }
        return true;
    }

    public Complex quadraticForm(Complex[] vector) {
        if (vector.length != cols) {
            throw new IllegalArgumentException("Размер вектора не совпадает с матрицей");
        }
        Complex sum = Complex.ZERO;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                sum = sum.add(vector[r].conjugate().multiply(cells[r][c]).multiply(vector[c]));
            }
        }
        return sum;
    }

    /**
     * Eigenvalues of a 2×2 Hermitian matrix (always real).
     */
    public double[] eigenvalues2x2Hermitian() {
        if (rows != 2 || cols != 2 || !isHermitian(1e-9)) {
            throw new IllegalArgumentException("Нужна эрмитова матрица 2×2");
        }
        double a = cells[0][0].re();
        double d = cells[1][1].re();
        double b = cells[0][1].abs();
        double middle = (a + d) / 2;
        double delta = Math.hypot((a - d) / 2, b);
        return new double[]{middle - delta, middle + delta};
    }

    @Override
    public String toString() {
        StringBuilder builder = new StringBuilder();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                builder.append(c == 0 ? "" : "  ").append(cells[r][c]);
            }
            if (r < rows - 1) {
                builder.append('\n');
            }
        }
        return builder.toString();
    }
}
