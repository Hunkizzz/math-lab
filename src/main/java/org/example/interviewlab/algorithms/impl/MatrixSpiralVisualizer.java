package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Inputs;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Spiral traversal with four shrinking boundaries.
 */
public final class MatrixSpiralVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            List<Integer> spiralOrder(int[][] m) {
                List<Integer> out = new ArrayList<>();
                int top = 0, bottom = m.length - 1, left = 0, right = m[0].length - 1;
                while (top <= bottom && left <= right) {
                    for (int j = left; j <= right; j++) out.add(m[top][j]);
                    top++;
                    for (int i = top; i <= bottom; i++) out.add(m[i][right]);
                    right--;
                    if (top <= bottom) {
                        for (int j = right; j >= left; j--) out.add(m[bottom][j]);
                        bottom--;
                    }
                    if (left <= right) {
                        for (int i = bottom; i >= top; i--) out.add(m[i][left]);
                        left++;
                    }
                }
                return out;
            }""";

    private static Scene render(int[][] matrix, Scene.Cell active, Set<Scene.Cell> visited, String note) {
        Set<Scene.Cell> activeSet = active == null ? Set.of() : Set.of(active);
        return new Scene.Matrix(matrix, activeSet, visited, null, null, java.util.Map.of(), note);
    }

    @Override
    public String id() {
        return "matrix-spiral";
    }

    @Override
    public String title() {
        return "Spiral Matrix";
    }

    @Override
    public String category() {
        return "Matrices";
    }

    @Override
    public int level() {
        return 2;
    }

    @Override
    public String summary() {
        return "Четыре границы top/bottom/left/right сжимаются после каждого прохода. "
                + "Показано, как проверки границ предотвращают дубли в неквадратной матрице.";
    }

    @Override
    public String inputHint() {
        return "матрица — например: [[1,2,3],[4,5,6],[7,8,9]]";
    }

    @Override
    public String defaultInput() {
        return "[[1,2,3],[4,5,6],[7,8,9]]";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(m·n) время, O(1) дополнительной памяти (кроме результата).";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        int[][] matrix = Inputs.matrix(input);
        int rows = matrix.length;
        int cols = matrix[0].length;
        int top = 0;
        int bottom = rows - 1;
        int left = 0;
        int right = cols - 1;
        List<Integer> order = new ArrayList<>();
        Set<Scene.Cell> visited = new LinkedHashSet<>();

        TraceBuilder<Scene> trace = new TraceBuilder<>();
        trace.line(2).var("размер", rows + "×" + cols)
                .add(render(matrix, null, visited, "старт: top=0, bottom=" + bottom
                                + ", left=0, right=" + right), "Инициализация",
                        "Границы охватывают всю матрицу. Двигаемся по часовой стрелке.");
        int round = 0;
        while (top <= bottom && left <= right) {
            round++;
            for (int j = left; j <= right; j++) {
                order.add(matrix[top][j]);
                visited.add(new Scene.Cell(top, j));
                trace.line(4).var("элемент", matrix[top][j]).var("направление", "→")
                        .counter("шагов", order.size())
                        .add(render(matrix, new Scene.Cell(top, j), visited,
                                        "верхняя строка: (" + top + ", " + j + ")"),
                                "Верхняя граница",
                                "Проходим строку " + top + " слева направо. Верхняя граница сдвинется вниз.");
            }
            top++;
            for (int i = top; i <= bottom; i++) {
                order.add(matrix[i][right]);
                visited.add(new Scene.Cell(i, right));
                trace.line(6).var("элемент", matrix[i][right]).var("направление", "↓")
                        .counter("шагов", order.size())
                        .add(render(matrix, new Scene.Cell(i, right), visited,
                                        "правый столбец: (" + i + ", " + right + ")"),
                                "Правая граница",
                                "Проходим столбец " + right + " сверху вниз. Правая граница сдвинется влево.");
            }
            right--;
            if (top <= bottom) {
                for (int j = right; j >= left; j--) {
                    order.add(matrix[bottom][j]);
                    visited.add(new Scene.Cell(bottom, j));
                    trace.line(9).var("элемент", matrix[bottom][j]).var("направление", "←")
                            .counter("шагов", order.size())
                            .add(render(matrix, new Scene.Cell(bottom, j), visited,
                                            "нижняя строка: (" + bottom + ", " + j + ")"),
                                    "Нижняя граница",
                                    "Строка " + bottom + " справа налево. Проверка top ≤ bottom обязательна.");
                }
                bottom--;
            }
            if (left <= right) {
                for (int i = bottom; i >= top; i--) {
                    order.add(matrix[i][left]);
                    visited.add(new Scene.Cell(i, left));
                    trace.line(13).var("элемент", matrix[i][left]).var("направление", "↑")
                            .counter("шагов", order.size())
                            .add(render(matrix, new Scene.Cell(i, left), visited,
                                            "левый столбец: (" + i + ", " + left + ")"),
                                    "Левая граница",
                                    "Столбец " + left + " снизу вверх. Проверка left ≤ right обязательна.");
                }
                left++;
            }
        }
        trace.line(17).var("результат", order.toString())
                .add(render(matrix, null, visited, "обход завершён за " + round + " витков"),
                        "Ответ", "Спиральный порядок: " + order + ".");
        return trace.build();
    }
}
