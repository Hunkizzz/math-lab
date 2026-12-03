package org.example.interviewlab.math.ui;

import javafx.concurrent.Task;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.example.interviewlab.math.engine.BuiltInMathEngine;
import org.example.interviewlab.math.engine.ExternalMathEngine;
import org.example.interviewlab.ui.Ui;

/**
 * Optional external CAS engines: detection only, never installed automatically.
 */
public final class EnginesPanel {

    public Node build() {
        BuiltInMathEngine builtIn = new BuiltInMathEngine();
        VBox builtInCard = MathWidgets.card("Встроенный движок",
                "Доступен всегда, работает офлайн. Точная арифметика, матрицы, производные, "
                        + "Тейлор, численные методы и графики.");
        builtInCard.getChildren().addAll(
                Ui.chip(builtIn.getName(), "ok"),
                Ui.label("Символьные операции: " + builtIn.getCapabilities().symbolic()
                        + " · численные: " + builtIn.getCapabilities().numeric()
                        + " · матрицы: " + builtIn.getCapabilities().matrices(), "small"));

        TextField octavePath = MathWidgets.field("путь к octave", "octave");
        Label octaveStatus = MathWidgets.status();
        VBox octaveCard = MathWidgets.card("GNU Octave (опционально)",
                "Численные вычисления и матрицы. Проверка запускается в фоне; без Octave "
                        + "приложение продолжает работать на встроенном движке.");
        octaveCard.getChildren().addAll(new HBox(8, Ui.label("executable", "small"), octavePath),
                MathWidgets.buttons(Ui.button("Проверить", () -> check(
                        ExternalMathEngine.octave(octavePath.getText().strip()), octaveStatus))),
                octaveStatus);

        TextField sagePath = MathWidgets.field("путь к sage", "sage");
        Label sageStatus = MathWidgets.status();
        VBox sageCard = MathWidgets.card("SageMath (опционально)",
                "Символьная алгебра, теория чисел, комбинаторика. Требует отдельной установки; "
                        + "автоматическая установка не выполняется.");
        sageCard.getChildren().addAll(new HBox(8, Ui.label("executable", "small"), sagePath),
                MathWidgets.buttons(Ui.button("Проверить", () -> check(
                        ExternalMathEngine.sage(sagePath.getText().strip()), sageStatus))),
                sageStatus);

        Label limitation = Ui.label("Внешние движки не входят в поставку. Если они не установлены, "
                        + "CAS, матрицы, анализ и графики остаются доступными во встроенном режиме. "
                        + "Сравнение результатов движков выполняется только для поддерживаемых операций.",
                "warn-text", "small");
        limitation.setWrapText(true);
        return MathWidgets.scroll(MathWidgets.page("Computer Algebra Engines",
                "Встроенный движок и опциональные внешние процессы с таймаутами и честным статусом.",
                builtInCard, octaveCard, sageCard, limitation));
    }

    private void check(ExternalMathEngine engine, Label status) {
        status.setText("Проверка " + engine.getName() + "…");
        Task<Boolean> task = new Task<>() {
            @Override
            protected Boolean call() {
                return engine.isAvailable();
            }
        };
        task.setOnSucceeded(event -> {
            if (task.getValue()) {
                status.setText(engine.getName() + " доступен: " + engine.version());
            } else {
                status.setText(engine.getName() + " не найден. Встроенный движок остаётся активным. "
                        + "Укажите корректный путь или установите движок вручную.");
            }
        });
        task.setOnFailed(event -> status.setText("Ошибка проверки: " + task.getException()));
        Thread thread = new Thread(task, "math-engine-check");
        thread.setDaemon(true);
        thread.start();
    }
}
