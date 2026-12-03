package org.example.interviewlab.math.ui;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import org.example.interviewlab.math.core.Expr;

import java.util.Map;

/**
 * Heat-map style surface plot for z=f(x,y) with axes and min/max readout.
 */
public final class SurfacePlot extends Canvas {

    private double minValue = 0;
    private double maxValue = 1;
    private String title = "";
    private double[][] grid;
    private double xMin = -2;
    private double xMax = 2;
    private double yMin = -2;
    private double yMax = 2;

    public SurfacePlot(double width, double height) {
        super(width, height);
        draw();
    }

    private static Color color(double t) {
        double clamped = Math.max(0, Math.min(1, t));
        if (clamped < 0.25) {
            return Color.color(0.1 + 0.2 * clamped * 4, 0.3 + 0.4 * clamped * 4, 0.9);
        }
        if (clamped < 0.5) {
            return Color.color(0.3 + 0.5 * (clamped - 0.25) * 4, 0.7, 0.9 - 0.5 * (clamped - 0.25) * 4);
        }
        if (clamped < 0.75) {
            return Color.color(0.8 + 0.2 * (clamped - 0.5) * 4, 0.7, 0.4 - 0.4 * (clamped - 0.5) * 4);
        }
        return Color.color(1.0, 0.7 - 0.5 * (clamped - 0.75) * 4, 0.0);
    }

    private static String fmt(double value) {
        return String.format(java.util.Locale.ROOT, "%.3g", value);
    }

    public void plot(Expr function, double xMin, double xMax, double yMin, double yMax, int steps) {
        if (steps < 2 || xMax <= xMin || yMax <= yMin) {
            throw new IllegalArgumentException("Нужны корректные диапазоны и steps ≥ 2");
        }
        this.xMin = xMin;
        this.xMax = xMax;
        this.yMin = yMin;
        this.yMax = yMax;
        grid = new double[steps][steps];
        minValue = Double.POSITIVE_INFINITY;
        maxValue = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < steps; i++) {
            double x = xMin + (xMax - xMin) * i / (steps - 1.0);
            for (int j = 0; j < steps; j++) {
                double y = yMin + (yMax - yMin) * j / (steps - 1.0);
                double z;
                try {
                    z = function.eval(Map.of("x", x, "y", y));
                } catch (RuntimeException e) {
                    z = Double.NaN;
                }
                grid[i][j] = z;
                if (Double.isFinite(z)) {
                    minValue = Math.min(minValue, z);
                    maxValue = Math.max(maxValue, z);
                }
            }
        }
        if (!Double.isFinite(minValue)) {
            minValue = 0;
            maxValue = 1;
        }
        if (Math.abs(maxValue - minValue) < 1e-9) {
            maxValue = minValue + 1;
        }
        title = "z = f(x,y), " + steps + "×" + steps;
        draw();
    }

    public double minValue() {
        return minValue;
    }

    public double maxValue() {
        return maxValue;
    }

    public void draw() {
        GraphicsContext gc = getGraphicsContext2D();
        double w = getWidth();
        double h = getHeight();
        gc.setFill(Color.web("#0f141b"));
        gc.fillRect(0, 0, w, h);
        if (grid == null) {
            gc.setFill(Color.web("#8e9bb3"));
            gc.setFont(Font.font("System", 12));
            gc.fillText("Введите f(x,y) и нажмите «Построить».", 20, 30);
            return;
        }
        int n = grid.length;
        double left = 56;
        double top = 24;
        double plotW = w - left - 22;
        double plotH = h - top - 42;
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                double z = grid[i][j];
                if (!Double.isFinite(z)) {
                    gc.setFill(Color.web("#26303c"));
                } else {
                    gc.setFill(color((z - minValue) / (maxValue - minValue)));
                }
                double px = left + plotW * i / n;
                double py = top + plotH * (n - 1 - j) / n;
                gc.fillRect(px, py, plotW / n + 1, plotH / n + 1);
            }
        }
        gc.setStroke(Color.web("#7f93ad"));
        gc.setLineWidth(1);
        gc.strokeRect(left, top, plotW, plotH);
        gc.setFill(Color.web("#e6edf6"));
        gc.setFont(Font.font("Cascadia Mono", 10));
        gc.fillText("x: " + fmt(xMin) + " … " + fmt(xMax), left, h - 22);
        gc.fillText("y: " + fmt(yMin) + " … " + fmt(yMax), left, h - 8);
        gc.fillText("f: " + fmt(minValue) + " … " + fmt(maxValue), left + plotW - 180, h - 8);
        gc.fillText("← x →", left + plotW / 2 - 15, h - 22);
        gc.fillText("↑ y", left - 38, top + 16);
        gc.setFill(Color.web("#e6edf6"));
        gc.setFont(Font.font("System", 12));
        gc.fillText(title, left, 16);
    }
}
