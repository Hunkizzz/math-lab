package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Inputs;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;
import org.example.interviewlab.visualization.Scenes;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * One-pass running minimum: the only state is minPrice and the best profit so far.
 */
public final class BestTimeStockVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            int maxProfit(int[] prices) {
                int minPrice = Integer.MAX_VALUE;
                int best = 0;
                for (int price : prices) {
                    if (price < minPrice) minPrice = price;
                    else best = Math.max(best, price - minPrice);
                }
                return best;
            }""";

    private static java.util.Map<String, Object> vars(int day, int minIndex, int best) {
        java.util.Map<String, Object> map = new java.util.LinkedHashMap<>();
        if (day >= 0) {
            map.put("день", day);
        }
        map.put("minIndex", minIndex);
        map.put("best", best);
        return map;
    }

    private static Scene render(int[] prices, int day, int minIndex, int best, String note) {
        Set<Integer> active = new LinkedHashSet<>();
        if (day >= 0) {
            active.add(day);
        }
        Set<Integer> secondary = new LinkedHashSet<>();
        secondary.add(minIndex);
        List<Scene.Pointer> pointers = new ArrayList<>();
        if (day >= 0) {
            pointers.add(Scenes.ptr("sell", day));
        }
        pointers.add(Scenes.ptr("buy", minIndex, Scene.Style.SECONDARY));

        double[] bars = new double[prices.length];
        String[] labels = new String[prices.length];
        for (int i = 0; i < prices.length; i++) {
            bars[i] = prices[i];
            labels[i] = String.valueOf(i);
        }
        List<Scene.Span> spans = new ArrayList<>();
        if (day > minIndex) {
            spans.add(Scenes.span(minIndex, day, "сделка", Scene.Style.SUCCESS));
        }
        Scene.Array array = new Scene.Array(prices, null, pointers, active, secondary, Set.of(), spans, note);
        Scene.Bars chart = new Scene.Bars(bars, labels, active, secondary, "цена",
                "лучшая прибыль: " + best);
        Scene.Table table = Scenes.table(List.of("buy", "sell", "best"),
                List.of(List.of(String.valueOf(minIndex), day < 0 ? "—" : String.valueOf(day), String.valueOf(best))),
                "");
        return new Scene.Composite(List.of(chart, array, table), "");
    }

    @Override
    public String id() {
        return "best-time-stock";
    }

    @Override
    public String title() {
        return "Best Time to Buy and Sell Stock";
    }

    @Override
    public String category() {
        return "Arrays & Strings";
    }

    @Override
    public int level() {
        return 1;
    }

    @Override
    public String summary() {
        return "Прибыль для дня i — это price[i] минус минимум всех предыдущих дней. "
                + "Смотрите, как один указатель держит минимум, а второй считает потенциальную прибыль.";
    }

    @Override
    public String inputHint() {
        return "цены по дням — например: [7, 1, 5, 3, 6, 4]";
    }

    @Override
    public String defaultInput() {
        return "[7, 1, 5, 3, 6, 4]";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(n) время, O(1) память.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        int[] prices = Inputs.ints(input);
        if (prices.length == 0) {
            throw new VisualizerInputException("Нужен непустой массив цен");
        }
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        int minIndex = 0;
        int best = 0;

        trace.line(1).vars(vars(0, 0, 0))
                .add(render(prices, 0, 0, 0, "старт"),
                        "Инициализация",
                        "Считаем, что купили в день 0 по цене " + prices[0] + ". Прибыль пока 0.");

        for (int i = 1; i < prices.length; i++) {
            if (prices[i] < prices[minIndex]) {
                trace.line(4).vars(vars(i, minIndex, best))
                        .add(render(prices, i, minIndex, best, "новый минимум"),
                                "Новая минимальная цена",
                                "price[" + i + "] = " + prices[i] + " ниже текущего минимума "
                                        + prices[minIndex] + ". Теперь выгоднее покупать здесь.");
                minIndex = i;
            } else {
                int profit = prices[i] - prices[minIndex];
                int candidate = Math.max(best, profit);
                trace.line(5).vars(vars(i, minIndex, candidate))
                        .add(render(prices, i, minIndex, candidate,
                                        "profit = " + prices[i] + " − " + prices[minIndex] + " = " + profit),
                                "Потенциальная сделка",
                                "Покупка в день " + minIndex + " (" + prices[minIndex] + "), продажа в день "
                                        + i + " (" + prices[i] + ") даёт " + profit
                                        + ". Лучшая прибыль: " + candidate + ".");
                best = candidate;
            }
        }
        trace.line(7).var("результат", best)
                .add(render(prices, -1, minIndex, best, "готово"),
                        "Ответ", "Максимальная прибыль за один проход: " + best + ".");
        return trace.build();
    }
}
