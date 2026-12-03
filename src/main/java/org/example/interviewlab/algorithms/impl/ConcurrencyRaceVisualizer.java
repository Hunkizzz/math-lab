package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Inputs;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;

import java.util.ArrayList;
import java.util.List;

/**
 * Interleaving simulator for a lost update.
 *
 * <p>Each thread's read-modify-write is modelled explicitly: registers are separate from shared
 * memory. This is an educational model of the Java Memory Model, not the JMM itself.</p>
 */
public final class ConcurrencyRaceVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            class Counter {
                int count = 0;
            
                void increment() {
                    int local = count;   // read
                    local = local + 1;   // modify
                    count = local;       // write
                }
            }
            
            // два потока вызывают increment() без синхронизации""";

    private static Scene state(int shared, String threadA, String threadB, int localA, int localB,
                               String note) {
        List<String> headers = List.of("поток", "состояние", "локальная копия");
        List<List<String>> rows = new ArrayList<>();
        rows.add(List.of("A", threadA, localA < 0 ? "—" : String.valueOf(localA)));
        rows.add(List.of("B", threadB, localB < 0 ? "—" : String.valueOf(localB)));
        Scene.Table threads = new Scene.Table(headers, rows, java.util.Set.of(), note);
        Scene.Table sharedTable = new Scene.Table(List.of("переменная", "значение"),
                List.of(List.of("count", String.valueOf(shared))), java.util.Set.of(),
                "общая память (heap)");
        return new Scene.Composite(List.of(threads, sharedTable), "");
    }

    @Override
    public String id() {
        return "concurrency-race";
    }

    @Override
    public String title() {
        return "Race Condition: потерянное обновление";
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
        return "Два потока выполняют count++ как read-modify-write. При чередовании оба читают "
                + "старое значение, и одно обновление теряется — итог 1 вместо 2.";
    }

    @Override
    public String inputHint() {
        return "сценарий: race — покажет чередование; sync — покажет synchronized-версию";
    }

    @Override
    public String defaultInput() {
        return "race";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "Потерянное обновление — логическая ошибка, не сложность. Синхронизация добавляет "
                + "сериализацию и contention.";
    }

    @Override
    public String caveat() {
        return "Учебная модель чередования инструкций. Реальный JMM разрешает более широкий набор "
                + "переупорядочиваний; показанный результат воспроизводим, но не является единственно возможным.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        boolean sync = "sync".equalsIgnoreCase(Inputs.word(input));
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        int shared = 0;
        int localA = 0;
        int localB = 0;

        trace.line(5).var("shared", shared).var("режим", sync ? "synchronized" : "без синхронизации")
                .add(state(shared, "A: idle", "B: idle", -1, -1, "старт"),
                        "Инициализация",
                        "count = 0. Два потока готовы выполнить increment().");

        if (sync) {
            trace.line(5).add(state(shared, "A: acquired lock", "B: BLOCKED", -1, -1,
                            "монитор занят потоком A"),
                    "Синхронизация",
                    "synchronized сериализует вход: B ждёт, пока A не отпустит монитор.");
            localA = shared;
            trace.add(state(shared, "A: read count", "B: BLOCKED", localA, -1,
                            "A прочитал " + shared),
                    "A читает", "A читает count = " + shared + " под монитором.");
            localA++;
            trace.add(state(shared, "A: increment", "B: BLOCKED", localA, -1,
                            "A вычислил " + localA),
                    "A инкрементирует", "Локальная копия стала " + localA + ".");
            shared = localA;
            trace.add(state(shared, "A: write count", "B: BLOCKED", localA, -1,
                            "count = " + shared),
                    "A пишет", "count = " + shared + ". Только теперь B войдёт в монитор.");
            trace.add(state(shared, "A: released lock", "B: acquired lock", -1, -1,
                            "монитор перешёл к B"),
                    "Передача монитора", "A отпускает lock, B получает его и видит актуальное значение.");
            localB = shared;
            trace.add(state(shared, "A: idle", "B: read count", -1, localB,
                            "B прочитал " + shared),
                    "B читает", "B читает count = " + shared + ".");
            localB++;
            trace.add(state(shared, "A: idle", "B: increment", -1, localB,
                            "B вычислил " + localB),
                    "B инкрементирует", "Локальная копия B = " + localB + ".");
            shared = localB;
            trace.add(state(shared, "A: idle", "B: write count", -1, localB,
                            "count = " + shared),
                    "B пишет", "count = " + shared + " — оба инкремента сохранены.");
        } else {
            localA = shared;
            trace.add(state(shared, "A: read count", "B: idle", localA, -1, "A прочитал " + shared),
                    "A читает", "A читает count = " + shared + " в свой регистр.");
            localB = shared;
            trace.add(state(shared, "A: read count", "B: read count", localA, localB,
                            "оба прочитали " + shared),
                    "B читает", "B тоже читает count = " + shared
                            + ". Оба видят одно и то же старое значение.");
            localA++;
            trace.add(state(shared, "A: increment", "B: read count", localA, localB,
                            "A вычислил " + localA),
                    "A инкрементирует", "Регистр A = " + localA + ".");
            localB++;
            trace.add(state(shared, "A: increment", "B: increment", localA, localB,
                            "B вычислил " + localB),
                    "B инкрементирует", "Регистр B = " + localB + ".");
            shared = localA;
            trace.add(state(shared, "A: write count", "B: increment", localA, localB,
                            "count = " + shared),
                    "A пишет", "A записывает " + shared + " в общую память.");
            shared = localB;
            trace.add(state(shared, "A: done", "B: write count", localA, localB,
                            "count = " + shared),
                    "B пишет", "B записывает " + shared + " и перезаписывает результат A.");
        }

        trace.add(state(shared, "A: done", "B: done", -1, -1,
                        "итог: count = " + shared),
                "Итог",
                sync ? "Синхронизация дала корректные 2." : "Ожидалось 2, получено " + shared
                        + ": одно обновление потеряно. Причина — read-modify-write не атомарен.");
        return trace.build();
    }
}
