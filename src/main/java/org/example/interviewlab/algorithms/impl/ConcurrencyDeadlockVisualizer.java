package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Inputs;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;

import java.util.ArrayList;
import java.util.List;

/**
 * Deadlock simulation: two threads acquire two monitors in opposite order.
 */
public final class ConcurrencyDeadlockVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            // Поток 1                          // Поток 2
            synchronized (lockA) {              synchronized (lockB) {
                // ...                            // ...
                synchronized (lockB) {          synchronized (lockA) {
                    // ждёт lockB                 // ждёт lockA
                }                               }
            }                                   }""";

    private static Scene scene(String thread1, String thread2, String ownerA, String ownerB,
                               String waiting1, String waiting2, List<String> log, String note) {
        List<List<String>> threads = new ArrayList<>();
        threads.add(List.of("T1", thread1, waiting1.isBlank() ? "—" : waiting1));
        threads.add(List.of("T2", thread2, waiting2.isBlank() ? "—" : waiting2));
        Scene.Table threadTable = new Scene.Table(List.of("поток", "состояние", "ждёт"), threads,
                java.util.Set.of(), note);

        List<List<String>> locks = new ArrayList<>();
        locks.add(List.of("lockA", ownerA.isBlank() ? "свободен" : ownerA));
        locks.add(List.of("lockB", ownerB.isBlank() ? "свободен" : ownerB));
        Scene.Table lockTable = new Scene.Table(List.of("монитор", "владелец"), locks,
                java.util.Set.of(), "мониторы");

        List<List<String>> journal = new ArrayList<>();
        for (String entry : log) {
            journal.add(List.of(entry));
        }
        if (journal.isEmpty()) {
            journal.add(List.of("—"));
        }
        Scene.Table logTable = new Scene.Table(List.of("журнал"), journal, java.util.Set.of(), "");
        return new Scene.Composite(List.of(threadTable, lockTable, logTable), "");
    }

    @Override
    public String id() {
        return "concurrency-deadlock";
    }

    @Override
    public String title() {
        return "Deadlock: циклическое ожидание";
    }

    @Override
    public String category() {
        return "Concurrency";
    }

    @Override
    public int level() {
        return 3;
    }

    @Override
    public String summary() {
        return "Два потока захватывают два монитора в противоположном порядке. Каждый держит один "
                + "и ждёт второй — образуется цикл ожидания, и оба висят навсегда.";
    }

    @Override
    public String inputHint() {
        return "режим: deadlock (плохой порядок) или ordered (единый порядок захвата)";
    }

    @Override
    public String defaultInput() {
        return "deadlock";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "Deadlock не про сложность, а про протокол блокировок. Лучшее лечение — единый порядок "
                + "захвата и tryLock с таймаутом.";
    }

    @Override
    public String caveat() {
        return "Модель иллюстрирует необходимые условия Coffman. Реальный deadlock зависит от "
                + "планировщика; jstack покажет BLOCKED и искомые мониторы.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        boolean ordered = "ordered".equalsIgnoreCase(Inputs.word(input));
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        List<String> log = new ArrayList<>();
        String ownerA = "";
        String ownerB = "";
        String thread1 = "RUNNABLE";
        String thread2 = "RUNNABLE";
        String waiting1 = "";
        String waiting2 = "";

        trace.add(scene(thread1, thread2, ownerA, ownerB, waiting1, waiting2, log,
                        "старт: оба потока готовы"),
                "Инициализация",
                "Есть два монитора lockA и lockB. " + (ordered
                        ? "Потоки захватывают их в одинаковом порядке (A, затем B)."
                        : "Поток 1 берёт A→B, поток 2 — B→A."));

        if (ordered) {
            ownerA = "T1";
            log.add("T1 захватил lockA");
            trace.add(scene(thread1, thread2, ownerA, ownerB, waiting1, waiting2, log,
                            "T1 держит lockA"),
                    "T1: lockA", "T1 входит в lockA. T2 ждёт lockA, но пока просто не начинает.");
            thread2 = "BLOCKED";
            waiting2 = "lockA";
            log.add("T2 пытается захватить lockA → BLOCKED");
            trace.add(scene(thread1, thread2, ownerA, ownerB, waiting1, waiting2, log,
                            "T2 ждёт lockA"),
                    "T2: lockA занят", "T2 блокируется на lockA — ждёт, пока T1 отпустит.");
            ownerB = "T1";
            log.add("T1 захватил lockB (вложенно)");
            trace.add(scene(thread1, thread2, ownerA, ownerB, waiting1, waiting2, log,
                            "T1 держит A и B"),
                    "T1: lockB", "T1 берёт lockB вторым — порядок одинаковый, цикла нет.");
            log.add("T1 отпустил A и B");
            ownerA = "";
            ownerB = "";
            thread1 = "TERMINATED";
            thread2 = "RUNNABLE";
            waiting2 = "";
            trace.add(scene(thread1, thread2, ownerA, ownerB, waiting1, waiting2, log,
                            "мониторы освобождены"),
                    "Освобождение", "T1 завершился. T2 продолжает и захватывает A, затем B — deadlock невозможен.");
            return trace.build();
        }

        ownerA = "T1";
        log.add("T1 захватил lockA");
        trace.add(scene(thread1, thread2, ownerA, ownerB, waiting1, waiting2, log,
                        "T1 держит lockA"),
                "T1: lockA", "Поток 1 захватил lockA и готовится взять lockB.");
        ownerB = "T2";
        log.add("T2 захватил lockB");
        trace.add(scene(thread1, thread2, ownerA, ownerB, waiting1, waiting2, log,
                        "T2 держит lockB"),
                "T2: lockB", "Поток 2 захватил lockB и готовится взять lockA.");
        thread1 = "BLOCKED";
        waiting1 = "lockB (у T2)";
        log.add("T1 пытается захватить lockB → BLOCKED");
        trace.add(scene(thread1, thread2, ownerA, ownerB, waiting1, waiting2, log,
                        "T1 ждёт lockB"),
                "T1 блокируется", "T1 держит A и ждёт B, который держит T2.");
        thread2 = "BLOCKED";
        waiting2 = "lockA (у T1)";
        log.add("T2 пытается захватить lockA → BLOCKED");
        trace.add(scene(thread1, thread2, ownerA, ownerB, waiting1, waiting2, log,
                        "T2 ждёт lockA"),
                "T2 блокируется", "T2 держит B и ждёт A, который держит T1.");
        trace.var("deadlock", "обнаружен")
                .add(scene(thread1, thread2, ownerA, ownerB, waiting1, waiting2, log,
                                "цикл ожидания: T1 → B → T2 → A → T1"),
                        "Deadlock",
                        "Граф ожидания содержит цикл. Оба потока BLOCKED навсегда; jstack покажет "
                                + "«Found one Java-level deadlock». Лечение: единый порядок захвата, "
                                + "tryLock с таймаутом или уменьшение числа блокировок.");
        return trace.build();
    }
}
