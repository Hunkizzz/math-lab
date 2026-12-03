package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Inputs;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Pascal's triangle built row by row; also explains binomial coefficients.
 */
public final class PascalTriangleVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            int[][] pascal(int rows) {
                int[][] t = new int[rows][rows];
                for (int i = 0; i < rows; i++) {
                    t[i][0] = 1;
                    t[i][i] = 1;
                    for (int j = 1; j < i; j++) {
                        t[i][j] = t[i - 1][j - 1] + t[i - 1][j];
                    }
                }
                return t;
            }""";

    private static Scene render(int[][] triangle, int activeRow, int activeCol, String note) {
        Set<Scene.Cell> active = new LinkedHashSet<>();
        if (activeRow >= 0) {
            if (activeCol >= 0) {
                active.add(new Scene.Cell(activeRow, activeCol));
            } else {
                for (int j = 0; j <= activeRow; j++) {
                    active.add(new Scene.Cell(activeRow, j));
                }
            }
        }
        return new Scene.Matrix(triangle, active, Set.of(), null, null, java.util.Map.of(), note);
    }

    @Override
    public String id() {
        return "pascal-triangle";
    }

    @Override
    public String title() {
        return "Pascal's Triangle / Binomial Coefficients";
    }

    @Override
    public String category() {
        return "Mathematics";
    }

    @Override
    public int level() {
        return 2;
    }

    @Override
    public String summary() {
        return "Каждая ячейка — сумма двух над ней: C(n,k) = C(n−1,k−1) + C(n−1,k). "
                + "Отсюда же число путей в сетке и биномиальные коэффициенты.";
    }

    @Override
    public String inputHint() {
        return "число строк (1..12) — например: 6";
    }

    @Override
    public String defaultInput() {
        return "6";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(rows²) время и память; для одного C(n,k) достаточно O(k) памяти.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        int rows = Inputs.integer(input);
        if (rows < 1 || rows > 12) {
            throw new VisualizerInputException("Число строк должно быть 1..12");
        }
        int[][] triangle = new int[rows][rows];
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        trace.line(2).var("rows", rows)
                .add(render(triangle, -1, -1, "пустая таблица"),
                        "Инициализация", "Строим треугольник Паскаля построчно.");
        for (int i = 0; i < rows; i++) {
            triangle[i][0] = 1;
            triangle[i][i] = 1;
            trace.line(4).var("строка", i).var("края", "1")
                    .add(render(triangle, i, 0, "строка " + i + ": края равны 1"),
                            "Края строки",
                            "Первый и последний элементы строки " + i + " равны 1.");
            for (int j = 1; j < i; j++) {
                triangle[i][j] = triangle[i - 1][j - 1] + triangle[i - 1][j];
                trace.line(6).var("i", i).var("j", j)
                        .var("слагаемые", triangle[i - 1][j - 1] + " + " + triangle[i - 1][j])
                        .var("результат", triangle[i][j])
                        .add(render(triangle, i, j, "C(" + i + "," + j + ") = " + triangle[i][j]),
                                "Сумма двух сверху",
                                triangle[i - 1][j - 1] + " + " + triangle[i - 1][j] + " = "
                                        + triangle[i][j] + ".");
            }
        }
        trace.line(8).var("строка", rows - 1)
                .add(render(triangle, rows - 1, -1, "последняя строка"),
                        "Ответ", "Строка " + (rows - 1) + " содержит биномиальные коэффициенты C("
                                + (rows - 1) + ", k).");
        return trace.build();
    }
}
