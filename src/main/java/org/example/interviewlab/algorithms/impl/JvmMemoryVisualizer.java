package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Inputs;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;

import java.util.ArrayList;
import java.util.List;

/**
 * Conceptual memory visualisation for short Java snippets: stack references, heap objects,
 * string pool, boxing cache and pass-by-value.
 *
 * <p>Values such as {@code ==} results are computed by the actual Java runtime in this class, so
 * the labels are not invented; the drawing itself is a teaching abstraction of the JVM memory
 * areas.</p>
 */
public final class JvmMemoryVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            // aliasing
            int[] a = {1, 2};
            int[] b = a;        // та же ссылка
            b[0] = 9;           // изменились оба
            
            // string pool
            String s1 = "java";
            String s2 = "java";      // тот же объект из пула
            String s3 = new String("java"); // новый объект в heap
            
            // boxing (Integer cache −128..127)
            Integer x = 127, y = 127;
            Integer p = 128, q = 128;
            """;

    private static Scene memory(List<List<String>> stack, List<List<String>> heap, String note) {
        List<List<String>> stackRows = new ArrayList<>(stack);
        Scene.Table stackTable = new Scene.Table(List.of("переменная", "значение / ссылка"), stackRows,
                java.util.Set.of(), "Stack (фреймы методов)");
        Scene.Table heapTable = new Scene.Table(List.of("id", "тип", "содержимое"), heap,
                java.util.Set.of(), "Heap");
        return new Scene.Composite(List.of(stackTable, heapTable,
                new Scene.Text(note, "концептуальная схема памяти")), "");
    }

    @Override
    public String id() {
        return "jvm-memory";
    }

    @Override
    public String title() {
        return "Java Memory Lab";
    }

    @Override
    public String category() {
        return "JVM";
    }

    @Override
    public int level() {
        return 3;
    }

    @Override
    public String summary() {
        return "Стек хранит переменные и ссылки, heap — объекты, string pool — литералы. "
                + "Разберите aliasing, пул строк, кэш Integer и pass-by-value по шагам.";
    }

    @Override
    public String inputHint() {
        return "пример: aliasing | string-pool | boxing | pass-by-value";
    }

    @Override
    public String defaultInput() {
        return "aliasing";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "Не алгоритм, а модель памяти. Стоимость — аллокации, копирование ссылок и boxing.";
    }

    @Override
    public String caveat() {
        return "Схема концептуальная: реальные адреса, TLAB, сжатые ссылки (compressed oops) и "
                + "расположение объектов в конкретной JVM не показываются. Значения == и equals "
                + "вычислены реальным runtime.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        String scenario = Inputs.word(input).toLowerCase();
        return switch (scenario) {
            case "string-pool", "pool", "strings" -> stringPool();
            case "boxing", "integer-cache" -> boxing();
            case "pass-by-value", "passbyvalue", "parameter" -> passByValue();
            default -> aliasing();
        };
    }

    private List<Step<Scene>> aliasing() {
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        int[] a = {1, 2};
        int[] b = a;
        trace.line(2).vars(java.util.Map.of("a", "#1 int[]{1,2}"))
                .add(memory(List.of(List.of("a", "#1")),
                                List.of(List.of("#1", "int[]", "[1, 2]")), "создан массив"),
                        "Создание объекта",
                        "new int[]{1,2} создал объект #1 в heap; переменная a в стеке хранит ссылку #1.");
        trace.line(3).vars(java.util.Map.of("a", "#1", "b", "#1"))
                .add(memory(List.of(List.of("a", "#1"), List.of("b", "#1")),
                                List.of(List.of("#1", "int[]", "[1, 2]")), "b = a — копируется ссылка"),
                        "Копирование ссылки",
                        "b = a копирует ссылку, а не массив. Оба имени указывают на один объект #1.");
        b[0] = 9;
        trace.line(4).vars(java.util.Map.of("a[0]", 9, "b[0]", 9))
                .add(memory(List.of(List.of("a", "#1"), List.of("b", "#1")),
                                List.of(List.of("#1", "int[]", "[9, 2]")), "b[0] = 9"),
                        "Мутация через alias",
                        "Запись через b изменила объект #1: a[0] тоже стал 9. Это aliasing — "
                                + "две ссылки на один объект.");
        trace.add(memory(List.of(List.of("a", "#1"), List.of("b", "#1")),
                        List.of(List.of("#1", "int[]", "[9, 2]")),
                        "a[0] = " + a[0] + ", b[0] = " + b[0]),
                "Итог", "Массив не копировался: a и b — один и тот же объект.");
        return trace.build();
    }

    private List<Step<Scene>> stringPool() {
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        String s1 = "java";
        String s2 = "java";
        String s3 = new String("java");
        boolean sameLiterals = s1 == s2;
        boolean literalVsNew = s1 == s3;
        boolean equalsResult = s1.equals(s3);

        trace.line(6).add(memory(List.of(List.of("s1", "pool:java")),
                        List.of(List.of("pool:java", "String", "\"java\"")), "литерал"),
                "Литерал в пуле",
                "Литерал \"java\" интернируется: JVM хранит один экземпляр в string pool.");
        trace.line(7).vars(java.util.Map.of("s1 == s2", sameLiterals))
                .add(memory(List.of(List.of("s1", "pool:java"), List.of("s2", "pool:java")),
                                List.of(List.of("pool:java", "String", "\"java\"")),
                                "s1 и s2 указывают на один объект"),
                        "Второй литерал",
                        "s2 получает ту же ссылку из пула. s1 == s2 → " + sameLiterals
                                + " (проверено runtime).");
        trace.line(8).vars(java.util.Map.of("s1 == s3", literalVsNew, "s1.equals(s3)", equalsResult))
                .add(memory(List.of(List.of("s1", "pool:java"), List.of("s2", "pool:java"),
                                        List.of("s3", "#H1")),
                                List.of(List.of("pool:java", "String", "\"java\""),
                                        List.of("#H1", "String", "\"java\"")),
                                "new String создал отдельный объект"),
                        "new String",
                        "new String(\"java\") создаёт новый объект в heap. s1 == s3 → " + literalVsNew
                                + ", s1.equals(s3) → " + equalsResult
                                + ". Для сравнения содержимого всегда используйте equals.");
        return trace.build();
    }

    private List<Step<Scene>> boxing() {
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        Integer small1 = 127;
        Integer small2 = 127;
        Integer large1 = 128;
        Integer large2 = 128;
        boolean smallSame = small1 == small2;
        boolean largeSame = large1 == large2;

        trace.line(11).vars(java.util.Map.of("a", 127, "b", 127, "a == b", smallSame))
                .add(memory(List.of(List.of("a", "#cache:127"), List.of("b", "#cache:127")),
                                List.of(List.of("#cache:127", "Integer", "127")),
                                "значения в кэше Integer"),
                        "Значения в кэше",
                        "Integer.valueOf(127) возвращает объект из кэша −128..127, поэтому a == b → "
                                + smallSame + ".");
        trace.line(12).vars(java.util.Map.of("c", 128, "d", 128, "c == d", largeSame))
                .add(memory(List.of(List.of("c", "#H1"), List.of("d", "#H2")),
                                List.of(List.of("#H1", "Integer", "128"),
                                        List.of("#H2", "Integer", "128")),
                                "128 вне кэша — два разных объекта"),
                        "Вне кэша",
                        "Для 128 создаются два разных объекта, c == d → " + largeSame
                                + ". Сравнение через == для обёрток почти всегда ошибка; используйте equals.");
        return trace.build();
    }

    private List<Step<Scene>> passByValue() {
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        int x = 42;
        int[] arr = {42};
        trace.line(15).vars(java.util.Map.of("x", x, "arr[0]", arr[0]))
                .add(memory(List.of(List.of("main.x", "42"), List.of("main.arr", "#1")),
                                List.of(List.of("#1", "int[]", "[42]")), "до вызова"),
                        "До вызова", "В main есть примитив x=42 и ссылка arr→#1.");
        int parameterX = x;
        parameterX = 99;
        trace.line(16).vars(java.util.Map.of("reassign(x) внутри", 99, "main.x", x))
                .add(memory(List.of(List.of("main.x", "42"), List.of("reassign.x", "99"),
                                        List.of("main.arr", "#1")),
                                List.of(List.of("#1", "int[]", "[42]")),
                                "Java передаёт значение: 42 скопировано"),
                        "Примитив копируется",
                        "В метод пришла копия значения. Изменение параметра x = 99 не влияет на main.x = " + x + ".");
        arr[0] = 99;
        trace.line(17).vars(java.util.Map.of("arr[0]", arr[0], "main.arr", "#1"))
                .add(memory(List.of(List.of("main.x", "42"), List.of("main.arr", "#1")),
                                List.of(List.of("#1", "int[]", "[99]")),
                                "mutate(arr) изменил объект"),
                        "Ссылка копируется",
                        "Ссылка тоже передаётся по значению, но копия указывает на тот же объект #1. "
                                + "Поэтому mutate изменил arr[0] → " + arr[0] + ".");
        trace.add(memory(List.of(List.of("main.x", "42"), List.of("main.arr", "#1")),
                        List.of(List.of("#1", "int[]", "[99]")),
                        "x = " + x + ", arr[0] = " + arr[0]),
                "Итог", "Java всегда передаёт по значению: примитивы копируются, ссылки копируются, "
                        + "но указывают на общий объект.");
        return trace.build();
    }
}
