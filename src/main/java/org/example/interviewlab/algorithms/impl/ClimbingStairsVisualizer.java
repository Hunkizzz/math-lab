package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Inputs;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;
import org.example.interviewlab.visualization.Scenes;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 1-D dynamic programming table with the two dependency cells highlighted.
 */
public final class ClimbingStairsVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            int climbStairs(int n) {
                int[] dp = new int[n + 1];
                dp[0] = 1;
                dp[1] = 1;
                for (int i = 2; i <= n; i++) {
                    dp[i] = dp[i - 1] + dp[i - 2];
                }
                return dp[n];
            }""";

    private static Scene render(int[] dp, int activeIndex, String note) {
        Set<Integer> active = new LinkedHashSet<>();
        active.add(activeIndex);
        Set<Integer> secondary = new LinkedHashSet<>();
        if (activeIndex >= 2) {
            secondary.add(activeIndex - 1);
            secondary.add(activeIndex - 2);
        }
        return new Scene.Array(dp, null, List.of(Scenes.ptr("i", activeIndex)), active, secondary,
                Set.of(), List.of(), note);
    }

    @Override
    public String id() {
        return "climbing-stairs";
    }

    @Override
    public String title() {
        return "DP: Climbing Stairs";
    }

    @Override
    public String category() {
        return "Dynamic Programming";
    }

    @Override
    public int level() {
        return 1;
    }

    @Override
    public String summary() {
        return "Состояние dp[i] — число способов подняться на i ступеней. Каждая ячейка зависит "
                + "только от двух предыдущих, поэтому память можно сократить до O(1).";
    }

    @Override
    public String inputHint() {
        return "целое n (1..30) — например: 6";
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
        return "O(n) время; O(n) память в табличной версии, O(1) при двух переменных.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        int n = Inputs.integer(input);
        if (n < 1 || n > 30) {
            throw new VisualizerInputException("n должно быть в диапазоне 1..30");
        }
        int[] dp = new int[n + 1];
        dp[0] = 1;
        dp[1] = 1;

        TraceBuilder<Scene> trace = new TraceBuilder<>();
        trace.line(1).var("n", n)
                .add(render(dp, 0, "dp[0] = 1 — один способ ничего не делать"),
                        "База", "Нулевая ступень: один способ. Первая ступень: один шаг на 1.");
        trace.line(2).var("dp[0]", 1).var("dp[1]", 1)
                .add(render(dp, 1, "dp[1] = 1"), "Вторая база",
                        "На первую ступень можно попасть только одним шагом на 1.");
        for (int i = 2; i <= n; i++) {
            trace.line(4).var("i", i).var("dp[i-1]", dp[i - 1]).var("dp[i-2]", dp[i - 2])
                    .add(render(dp, i - 1, "берём dp[" + (i - 1) + "] и dp[" + (i - 2) + "]"),
                            "Зависимости",
                            "Чтобы попасть на ступень " + i + ", последний шаг был с " + (i - 1)
                                    + " (шаг 1) или с " + (i - 2) + " (шаг 2).");
            dp[i] = dp[i - 1] + dp[i - 2];
            trace.line(4).var("dp[i]", dp[i])
                    .add(render(dp, i, "dp[" + i + "] = " + dp[i]),
                            "Переход",
                            "dp[" + i + "] = " + dp[i - 1] + " + " + dp[i - 2] + " = " + dp[i] + ".");
        }
        trace.line(6).var("результат", dp[n])
                .add(render(dp, n, "ответ: " + dp[n]),
                        "Ответ", "Число способов подняться на " + n + " ступеней равно " + dp[n] + ".");
        return trace.build();
    }
}
