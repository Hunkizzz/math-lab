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
 * 2-D DP for longest common subsequence, filling row by row.
 */
public final class LcsVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            int longestCommonSubsequence(String a, String b) {
                int n = a.length(), m = b.length();
                int[][] dp = new int[n + 1][m + 1];
                for (int i = 1; i <= n; i++) {
                    for (int j = 1; j <= m; j++) {
                        if (a.charAt(i - 1) == b.charAt(j - 1)) {
                            dp[i][j] = dp[i - 1][j - 1] + 1;
                        } else {
                            dp[i][j] = Math.max(dp[i - 1][j], dp[i][j - 1]);
                        }
                    }
                }
                return dp[n][m];
            }""";

    private static Scene render(int[][] dp, int activeRow, int activeCol, int secondaryRow, int secondaryCol,
                                String[] rowLabels, String[] colLabels, String note) {
        Set<Scene.Cell> active = new LinkedHashSet<>();
        if (activeRow > 0 || activeCol > 0) {
            active.add(new Scene.Cell(activeRow, activeCol));
        }
        Set<Scene.Cell> secondary = new LinkedHashSet<>();
        if (secondaryRow > 0 || secondaryCol > 0) {
            secondary.add(new Scene.Cell(secondaryRow, secondaryCol));
        }
        return new Scene.Matrix(dp, active, secondary, rowLabels, colLabels,
                java.util.Map.of(), note);
    }

    @Override
    public String id() {
        return "lcs";
    }

    @Override
    public String title() {
        return "DP: Longest Common Subsequence";
    }

    @Override
    public String category() {
        return "Dynamic Programming";
    }

    @Override
    public int level() {
        return 2;
    }

    @Override
    public String summary() {
        return "Двумерная таблица: совпадение символов продолжает диагональ, несовпадение берёт "
                + "максимум сверху или слева. Каждая ячейка — LCS двух префиксов.";
    }

    @Override
    public String inputHint() {
        return "две строки через ';' — например: abcde; ace";
    }

    @Override
    public String defaultInput() {
        return "abcde; ace";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(n·m) время и память (можно сократить до O(min(n,m)) по памяти).";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        String[] parts = Inputs.parts(input, 2);
        String a = Inputs.word(parts[0]);
        String b = Inputs.word(parts[1]);
        if (a.isEmpty() || b.isEmpty()) {
            throw new VisualizerInputException("Обе строки должны быть непустыми");
        }
        if (a.length() > 12 || b.length() > 12) {
            throw new VisualizerInputException("Для визуализации используйте строки не длиннее 12 символов");
        }
        int n = a.length();
        int m = b.length();
        int[][] dp = new int[n + 1][m + 1];

        String[] rowLabels = new String[n + 1];
        String[] colLabels = new String[m + 1];
        rowLabels[0] = "∅";
        colLabels[0] = "∅";
        for (int i = 1; i <= n; i++) {
            rowLabels[i] = String.valueOf(a.charAt(i - 1));
        }
        for (int j = 1; j <= m; j++) {
            colLabels[j] = String.valueOf(b.charAt(j - 1));
        }

        TraceBuilder<Scene> trace = new TraceBuilder<>();
        trace.line(3).var("a", a).var("b", b)
                .add(render(dp, 0, 0, 0, 0, rowLabels, colLabels, "нулевая строка и столбец — база"),
                        "Инициализация",
                        "dp[0][*] = dp[*][0] = 0: пустая строка не имеет общей подпоследовательности.");

        for (int i = 1; i <= n; i++) {
            for (int j = 1; j <= m; j++) {
                boolean match = a.charAt(i - 1) == b.charAt(j - 1);
                trace.line(6).var("i", i).var("j", j)
                        .var("a[i]", a.charAt(i - 1)).var("b[j]", b.charAt(j - 1))
                        .add(render(dp, i, j, i - 1, j - 1, rowLabels, colLabels,
                                        match ? "символы совпали" : "символы различны"),
                                "Сравнение символов",
                                "a[" + i + "] = '" + a.charAt(i - 1) + "', b[" + j + "] = '"
                                        + b.charAt(j - 1) + "' — " + (match ? "совпадение." : "не совпадают."));
                if (match) {
                    dp[i][j] = dp[i - 1][j - 1] + 1;
                } else {
                    dp[i][j] = Math.max(dp[i - 1][j], dp[i][j - 1]);
                }
                trace.line(match ? 7 : 9).var("dp[i][j]", dp[i][j])
                        .add(render(dp, i, j, i - 1, match ? j - 1 : j, rowLabels, colLabels,
                                        match ? "диагональ + 1" : "max(сверху, слева)"),
                                "Переход",
                                match ? "dp[" + i + "][" + j + "] = dp[" + (i - 1) + "][" + (j - 1)
                                        + "] + 1 = " + dp[i][j]
                                        : "dp[" + i + "][" + j + "] = max(" + dp[i - 1][j] + ", "
                                        + dp[i][j - 1] + ") = " + dp[i][j]);
            }
        }
        trace.line(12).var("результат", dp[n][m])
                .add(render(dp, n, m, 0, 0, rowLabels, colLabels, "LCS = " + dp[n][m]),
                        "Ответ", "Длина наибольшей общей подпоследовательности — " + dp[n][m] + ".");
        return trace.build();
    }
}
