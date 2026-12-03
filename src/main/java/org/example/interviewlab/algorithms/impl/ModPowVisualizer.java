package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Inputs;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;

import java.util.ArrayList;
import java.util.List;

/**
 * Binary exponentiation modulo m.
 */
public final class ModPowVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            int modPow(int base, int exp, int mod) {
                long result = 1 % mod;
                long b = base % mod;
                int e = exp;
                while (e > 0) {
                    if ((e & 1) == 1) result = (result * b) % mod;
                    b = (b * b) % mod;
                    e >>= 1;
                }
                return (int) result;
            }""";

    private static Scene table(List<String[]> rows, long result, long base, int exp, String note) {
        List<List<String>> data = new ArrayList<>();
        for (String[] row : rows) {
            data.add(List.of(row));
        }
        Scene.Table table = new Scene.Table(List.of("bit", "e", "bit", "base", "result"), data,
                java.util.Set.of(), note);
        Scene.Table current = new Scene.Table(List.of("переменная", "значение"),
                List.of(List.of("result", String.valueOf(result)),
                        List.of("base", String.valueOf(base)),
                        List.of("e", String.valueOf(exp))), java.util.Set.of(), "");
        return new Scene.Composite(List.of(table, current), "");
    }

    @Override
    public String id() {
        return "modpow";
    }

    @Override
    public String title() {
        return "Fast Exponentiation (mod)";
    }

    @Override
    public String category() {
        return "Mathematics";
    }

    @Override
    public int level() {
        return 3;
    }

    @Override
    public String summary() {
        return "Показатель раскладывается по битам: результат домножается на текущую степень основания, "
                + "а основание возводится в квадрат. O(log exp) умножений.";
    }

    @Override
    public String inputHint() {
        return "base, exponent, modulus — например: 3, 13, 7";
    }

    @Override
    public String defaultInput() {
        return "3, 13, 7";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(log exp) умножений по модулю, O(1) памяти.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        int[] values = Inputs.ints(input);
        if (values.length != 3) {
            throw new VisualizerInputException("Нужны три числа: base, exponent, modulus");
        }
        int base = values[0];
        int exp = values[1];
        int mod = values[2];
        if (exp < 0) {
            throw new VisualizerInputException("Показатель должен быть неотрицательным");
        }
        if (mod < 1) {
            throw new VisualizerInputException("Модуль должен быть положительным");
        }
        long result = 1 % mod;
        long b = Math.floorMod(base, mod);
        int e = exp;
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        List<String[]> rows = new ArrayList<>();
        trace.line(2).var("base", b).var("exp", e).var("mod", mod).var("result", result)
                .add(table(rows, result, b, e, "старт"),
                        "Инициализация",
                        "result = 1, base = " + b + ", exp = " + e + ". Работаем по модулю " + mod + ".");
        int bit = 0;
        while (e > 0) {
            boolean one = (e & 1) == 1;
            if (one) {
                result = (result * b) % mod;
            }
            rows.add(new String[]{String.valueOf(bit), String.valueOf(e),
                    one ? "1" : "0", String.valueOf(b), String.valueOf(result)});
            trace.line(5).var("bit", one ? 1 : 0).var("result", result).var("exp", e)
                    .counter("итераций", bit + 1)
                    .add(table(rows, result, b, e,
                                    "бит " + (one ? 1 : 0) + (one ? " → умножаем result на " + b : "")),
                            "Шаг по биту",
                            "e = " + e + ", младший бит " + (one ? "1: result = result·base = " + result
                                    : "0: result не меняется") + ".");
            b = (b * b) % mod;
            e >>= 1;
            trace.line(7).var("base", b).var("exp", e)
                    .add(table(rows, result, b, e, "base² = " + b + ", e >>= 1 → " + e),
                            "Квадрат и сдвиг",
                            "Основание возведено в квадрат: " + b + ". Показатель сдвинут: " + e + ".");
            bit++;
        }
        trace.line(9).var("результат", result)
                .add(table(rows, result, b, 0, "ответ " + result),
                        "Ответ", base + "^" + exp + " mod " + mod + " = " + result + ".");
        return trace.build();
    }
}
