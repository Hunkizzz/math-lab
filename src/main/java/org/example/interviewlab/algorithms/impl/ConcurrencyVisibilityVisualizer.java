package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Inputs;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;

import java.util.List;

/**
 * Visibility model: a cached flag without volatile vs a volatile read.
 */
public final class ConcurrencyVisibilityVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            class Worker {
                int data = 0;
                boolean ready = false;      // без volatile
                // volatile boolean ready;  // с volatile
            
                void writer() {
                    data = 42;
                    ready = true;
                }
            
                void reader() {
                    while (!ready) { }      // может закэшировать false
                    System.out.println(data);
                }
            }""";

    private static Scene scene(boolean ready, int data, boolean readerSaw, String note) {
        Scene.Table shared = new Scene.Table(List.of("переменная", "значение", "volatile"),
                List.of(List.of("ready", String.valueOf(ready), "зависит от сценария"),
                        List.of("data", String.valueOf(data), "—")),
                java.util.Set.of(), "общая память");
        Scene.Table threads = new Scene.Table(List.of("поток", "состояние", "видит"),
                List.of(List.of("writer", "завершил", "—"),
                        List.of("reader", readerSaw ? "вышел из цикла" : "крутится в while(!ready)",
                                readerSaw ? "data = " + data : "ready = false (кэш)")),
                java.util.Set.of(), note);
        return new Scene.Composite(List.of(threads, shared), "");
    }

    @Override
    public String id() {
        return "concurrency-visibility";
    }

    @Override
    public String title() {
        return "Visibility: stale read и volatile";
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
        return "Без volatile поток-читатель может закэшировать flag и не увидеть обновление. "
                + "volatile даёт видимость и ordering, но не атомарность.";
    }

    @Override
    public String inputHint() {
        return "режим: plain (без volatile) или volatile";
    }

    @Override
    public String defaultInput() {
        return "plain";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(1), но без volatile поведение зависит от JIT и архитектуры — отсюда «не воспроизводится локально».";
    }

    @Override
    public String caveat() {
        return "Модель показывает допустимое по JMM поведение. На практике JIT может встроить чтение "
                + "в цикл и привести к бесконечному ожиданию; на другой машине код может «работать».";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        boolean isVolatile = "volatile".equalsIgnoreCase(Inputs.word(input));
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        trace.line(4).var("volatile", isVolatile).var("ready", false).var("data", 0)
                .add(scene(false, 0, false, "старт"),
                        "Инициализация",
                        "Поток-писатель и поток-читатель. ready = false, data = 0; "
                                + (isVolatile ? "ready объявлен volatile." : "ready НЕ volatile."));
        trace.line(7).var("data", 42)
                .add(scene(false, 42, false, "writer: data = 42"),
                        "Запись данных",
                        "Писатель записывает data = 42. Пока не опубликовано — читатель об этом не знает.");
        trace.line(8).var("ready", true)
                .add(scene(true, 42, false, "writer: ready = true"),
                        "Публикация флага",
                        isVolatile
                                ? "volatile-запись ready = true: всё, что записано до неё, станет видно "
                                + "потоку, который прочитает ready."
                                : "Обычная запись ready = true. JMM не гарантирует, что читатель увидит "
                                + "её promptly и что увидит data = 42.");
        if (isVolatile) {
            trace.line(13).var("cached ready", true).var("data", 42)
                    .add(scene(true, 42, true, "reader: volatile read видит true"),
                            "Чтение volatile",
                            "volatile-read устанавливает happens-before с записью: читатель видит ready = true "
                                    + "и data = 42. Печатается 42.");
            trace.add(scene(true, 42, true, "готово: 42"),
                    "Итог", "volatile обеспечил видимость и ordering, но не сделал операции атомарными.");
        } else {
            trace.line(13).var("cached ready", false)
                    .add(scene(false, 42, false, "reader: закэшированное false"),
                            "Stale read",
                            "Читатель может держать ready = false в регистре и крутиться бесконечно, "
                                    + "хотя писатель уже обновил значение. Это допустимое поведение по JMM.");
            trace.add(scene(false, 42, false, "возможный итог: цикл не завершается"),
                    "Итог",
                    "Проблема не в «отсутствии синхронизации вообще», а в отсутствии happens-before. "
                            + "volatile или synchronized его создают; AtomicBoolean тоже, но дороже по смыслу.");
        }
        return trace.build();
    }
}
