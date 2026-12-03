package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Inputs;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;

import java.util.ArrayList;
import java.util.List;

/**
 * Token bucket rate limiter: tokens refill lazily, requests consume or are rejected.
 */
public final class TokenBucketVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            int[] rateLimiter(int capacity, int refillPerTick, int[][] requests) {
                int tokens = capacity;
                int lastTick = requests.length > 0 ? requests[0][0] : 0;
                int[] result = new int[requests.length];
                for (int i = 0; i < requests.length; i++) {
                    int tick = requests[i][0], amount = requests[i][1];
                    tokens = Math.min(capacity, tokens + (tick - lastTick) * refillPerTick);
                    lastTick = tick;
                    if (amount <= tokens) { tokens -= amount; result[i] = 1; }
                    else result[i] = 0;
                }
                return result;
            }""";

    private static Scene render(List<List<String>> rows, int tokens, int capacity, int lastTick,
                                String note) {
        List<List<String>> copy = new ArrayList<>(rows);
        Scene.Table table = new Scene.Table(List.of("tick", "amount", "refill", "tokens", "decision"),
                copy, java.util.Set.of(), note);
        Scene.Table state = new Scene.Table(List.of("переменная", "значение"),
                List.of(List.of("tokens", String.valueOf(tokens)),
                        List.of("capacity", String.valueOf(capacity)),
                        List.of("lastTick", String.valueOf(lastTick))),
                java.util.Set.of(), "");
        return new Scene.Composite(List.of(table, state), "");
    }

    @Override
    public String id() {
        return "token-bucket";
    }

    @Override
    public String title() {
        return "Token Bucket Rate Limiter";
    }

    @Override
    public String category() {
        return "Distributed";
    }

    @Override
    public int level() {
        return 3;
    }

    @Override
    public String summary() {
        return "Ведро пополняется на refill токенов за тик, но не выше capacity. Запрос либо "
                + "забирает токены (разрешён), либо получает отказ — так ограничивается средний темп и burst.";
    }

    @Override
    public String inputHint() {
        return "capacity, refill; tick,amount; tick,amount — например: 10, 2; 0,5; 1,4; 2,7; 3,1; 4,3";
    }

    @Override
    public String defaultInput() {
        return "10, 2; 0,5; 1,4; 2,7; 3,1; 4,3";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(q) для q запросов; ленивое пополнение не требует фонового потока.";
    }

    @Override
    public String caveat() {
        return "Локальная модель одного ведра. В распределённой среде нужен общий счётчик (Redis + Lua) "
                + "или локальные ведра с согласованным лимитом на узел.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        String[] parts = Inputs.parts(input, 2);
        int[] config = Inputs.ints(parts[0]);
        if (config.length != 2) {
            throw new VisualizerInputException("Нужны capacity и refill: например 10, 2");
        }
        int capacity = config[0];
        int refill = config[1];
        if (capacity <= 0 || refill < 0) {
            throw new VisualizerInputException("capacity > 0 и refill ≥ 0");
        }
        List<int[]> requests = new ArrayList<>();
        for (int i = 1; i < parts.length; i++) {
            int[] request = Inputs.ints(parts[i]);
            if (request.length != 2) {
                throw new VisualizerInputException("Запрос должен быть парой tick,amount: " + parts[i]);
            }
            requests.add(request);
        }
        if (requests.isEmpty()) {
            throw new VisualizerInputException("Нужен хотя бы один запрос");
        }
        int tokens = capacity;
        int lastTick = requests.get(0)[0];
        List<String> results = new ArrayList<>();
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        List<List<String>> rows = new ArrayList<>();
        trace.line(2).var("capacity", capacity).var("refill", refill)
                .add(render(rows, tokens, capacity, lastTick, "старт: ведро полное"),
                        "Инициализация", "Ведро заполнено до " + capacity + " токенов.");
        for (int[] request : requests) {
            int tick = request[0];
            int amount = request[1];
            int refilled = Math.max(0, tick - lastTick) * refill;
            tokens = Math.min(capacity, tokens + refilled);
            lastTick = tick;
            boolean allowed = amount <= tokens;
            if (allowed) {
                tokens -= amount;
            }
            results.add(allowed ? "1" : "0");
            rows.add(List.of(String.valueOf(tick), String.valueOf(amount),
                    String.valueOf(refilled), String.valueOf(tokens), allowed ? "allow" : "deny"));
            trace.line(7).var("tick", tick).var("amount", amount)
                    .var("refill", "+" + refilled).var("tokens", tokens)
                    .var("решение", allowed ? "allow" : "deny")
                    .add(render(rows, tokens, capacity, lastTick,
                                    "tick " + tick + ": " + (allowed ? "разрешён" : "отказ")),
                            "Запрос",
                            "Пополнение +" + refilled + " → токенов " + (tokens + (allowed ? amount : 0))
                                    + ". Запрос " + amount + " → " + (allowed ? "разрешён, остаток " + tokens
                                    : "отказ, недостаточно токенов."));
        }
        trace.line(11).var("результат", results.toString())
                .add(render(rows, tokens, capacity, lastTick, "готово"),
                        "Ответ", "Результаты по запросам: " + results + " (1 — разрешён, 0 — отказ).");
        return trace.build();
    }
}
