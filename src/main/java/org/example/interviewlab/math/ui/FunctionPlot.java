package org.example.interviewlab.math.ui;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import org.example.interviewlab.math.core.Expr;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleUnaryOperator;

/**
 * Small JavaFX canvas plotter for real functions, points, tangents and integration areas.
 */
public final class FunctionPlot extends Canvas {

    private final List<Curve> curves = new ArrayList<>();
    private final List<Marker> markers = new ArrayList<>();
    private final List<Area> areas = new ArrayList<>();
    private double minX = -5;
    private double maxX = 5;
    private double minY = -5;
    private double maxY = 5;
    private String title = "";

    public FunctionPlot(double width, double height) {
        super(width, height);
        draw();
    }

    private static double safeEval(Expr expression, double x) {
        try {
            return expression.eval(Map.of("x", x));
        } catch (RuntimeException e) {
            return Double.NaN;
        }
    }

    private static String format(double value) {
        if (Math.abs(value - Math.rint(value)) < 1e-9) {
            return Long.toString(Math.round(value));
        }
        return String.format(java.util.Locale.ROOT, "%.1f", value);
    }

    public void setRange(double minX, double maxX, double minY, double maxY) {
        this.minX = minX;
        this.maxX = maxX;
        this.minY = minY;
        this.maxY = maxY;
        draw();
    }

    public void setTitle(String title) {
        this.title = title;
        draw();
    }

    public void clear() {
        curves.clear();
        markers.clear();
        areas.clear();
        draw();
    }

    public void addFunction(Expr expression, Color color, String label) {
        addFunction(x -> safeEval(expression, x), color, label);
    }

    public void addFunction(DoubleUnaryOperator function, Color color, String label) {
        curves.add(new Curve(function, color, label));
        draw();
    }

    public void addArea(Expr expression, double from, double to, Color color) {
        areas.add(new Area(expression, from, to, color));
        draw();
    }

    public void addMarker(double x, double y, String label, Color color) {
        markers.add(new Marker(x, y, label, color));
        draw();
    }

    private void autoRange() {
        // Keep an explicit range chosen by the caller; auto-range only when the caller did not.
    }

    public void draw() {
        GraphicsContext gc = getGraphicsContext2D();
        double w = getWidth();
        double h = getHeight();
        gc.setFill(Color.web("#0f141b"));
        gc.fillRect(0, 0, w, h);
        if (w <= 0 || h <= 0) {
            return;
        }
        double left = 52;
        double bottom = 30;
        double plotW = w - left - 16;
        double plotH = h - bottom - 22;
        if (plotW <= 0 || plotH <= 0) {
            return;
        }
        gc.setStroke(Color.web("#26303c"));
        gc.setLineWidth(1);
        for (int i = 0; i <= 8; i++) {
            double x = left + plotW * i / 8;
            double y = 22 + plotH * i / 8;
            gc.strokeLine(x, 22, x, 22 + plotH);
            gc.strokeLine(left, y, left + plotW, y);
        }
        double zeroX = left + (0 - minX) / (maxX - minX) * plotW;
        double zeroY = 22 + (maxY - 0) / (maxY - minY) * plotH;
        gc.setStroke(Color.web("#7f93ad"));
        gc.setLineWidth(1.4);
        if (zeroX >= left && zeroX <= left + plotW) {
            gc.strokeLine(zeroX, 22, zeroX, 22 + plotH);
        }
        if (zeroY >= 22 && zeroY <= 22 + plotH) {
            gc.strokeLine(left, zeroY, left + plotW, zeroY);
        }
        gc.setFill(Color.web("#8e9bb3"));
        gc.setFont(Font.font("Cascadia Mono", 10));
        for (int i = 0; i <= 8; i += 2) {
            double xValue = minX + (maxX - minX) * i / 8;
            double x = left + plotW * i / 8;
            gc.fillText(format(xValue), x - 10, 22 + plotH + 16);
        }
        for (int i = 0; i <= 8; i += 2) {
            double yValue = maxY - (maxY - minY) * i / 8;
            double y = 22 + plotH * i / 8;
            gc.fillText(format(yValue), 4, y + 3);
        }

        for (Area area : areas) {
            gc.setFill(area.color());
            for (double px = 0; px < plotW; px++) {
                double x = minX + (maxX - minX) * px / plotW;
                if (x < area.from() || x > area.to()) {
                    continue;
                }
                double y = safeEval(area.expression(), x);
                if (!Double.isFinite(y)) {
                    continue;
                }
                double screenY = 22 + (maxY - y) / (maxY - minY) * plotH;
                double baseY = 22 + (maxY - 0) / (maxY - minY) * plotH;
                gc.fillRect(left + px, Math.min(screenY, baseY), 1.4,
                        Math.abs(baseY - screenY));
            }
        }

        for (Curve curve : curves) {
            gc.setStroke(curve.color());
            gc.setLineWidth(2);
            boolean started = false;
            for (int i = 0; i <= 700; i++) {
                double x = minX + (maxX - minX) * i / 700;
                double y = curve.function().applyAsDouble(x);
                if (!Double.isFinite(y) || y < minY - (maxY - minY) * 2
                        || y > maxY + (maxY - minY) * 2) {
                    started = false;
                    continue;
                }
                double sx = left + (x - minX) / (maxX - minX) * plotW;
                double sy = 22 + (maxY - y) / (maxY - minY) * plotH;
                if (!started) {
                    gc.beginPath();
                    gc.moveTo(sx, sy);
                    started = true;
                } else {
                    gc.lineTo(sx, sy);
                }
            }
            gc.stroke();
        }

        for (Marker marker : markers) {
            double sx = left + (marker.x() - minX) / (maxX - minX) * plotW;
            double sy = 22 + (maxY - marker.y()) / (maxY - minY) * plotH;
            gc.setFill(marker.color());
            gc.fillOval(sx - 4, sy - 4, 8, 8);
            gc.setFill(Color.web("#e6edf6"));
            gc.fillText(marker.label(), sx + 7, sy - 6);
        }

        gc.setFill(Color.web("#e6edf6"));
        gc.setFont(Font.font("System", 12));
        if (!title.isBlank()) {
            gc.fillText(title, left, 16);
        }
        gc.setStroke(Color.web("#4cc2ff"));
        gc.setLineWidth(1);
        gc.strokeRect(left, 22, plotW, plotH);
    }

    private record Curve(DoubleUnaryOperator function, Color color, String label) {
    }

    private record Marker(double x, double y, String label, Color color) {
    }

    private record Area(Expr expression, double from, double to, Color color) {
    }
}
