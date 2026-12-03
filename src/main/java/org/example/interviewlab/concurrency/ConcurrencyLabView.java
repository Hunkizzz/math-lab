package org.example.interviewlab.concurrency;

import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.example.interviewlab.algorithms.VisualizerPane;
import org.example.interviewlab.ui.Ui;

/**
 * Concurrency lab: race condition, deadlock and visibility, all driven by the shared step engine.
 */
public final class ConcurrencyLabView {

    private final org.example.interviewlab.AppContext context;

    public ConcurrencyLabView(org.example.interviewlab.AppContext context) {
        this.context = context;
    }

    public Node build() {
        VBox page = Ui.page();
        Label title = Ui.label("Concurrency Lab", "h1");
        Label subtitle = Ui.label("Пошаговые модели гонок, deadlock и видимости. Управляйте выполнением "
                + "вручную или включите автопроигрывание: каждое состояние — реальная трассировка "
                + "учебной модели, а не заранее записанная анимация.", "muted");
        subtitle.setWrapText(true);
        subtitle.setMaxWidth(1000);

        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getTabs().addAll(
                new Tab("Race condition", pane("concurrency-race",
                        "Два потока выполняют read-modify-write над общим счётчиком.")),
                new Tab("Deadlock", pane("concurrency-deadlock",
                        "Два монитора, два потока и противоположный порядок захвата.")),
                new Tab("Visibility", pane("concurrency-visibility",
                        "Кэширование флага читателем и роль volatile.")));
        VBox.setVgrow(tabs, Priority.ALWAYS);
        tabs.setPrefHeight(640);

        Label limitation = Ui.label("Ограничение: это учебная модель JMM, а не сама спецификация. "
                + "Реальный JIT и железо могут давать другие допустимые чередования; проверяйте "
                + "гарантии по JLS/JMM и инструментам (jstack, JCStress).", "warn-text", "small");
        limitation.setWrapText(true);

        page.getChildren().addAll(title, subtitle, tabs, limitation);
        return page;
    }

    private Node pane(String visualizerId, String note) {
        BorderPane box = new BorderPane();
        Label hint = Ui.label(note, "muted", "small");
        hint.setWrapText(true);
        box.setTop(hint);
        VisualizerPane pane = new VisualizerPane(visualizerId, context);
        box.setCenter(pane);
        BorderPane.setMargin(hint, new javafx.geometry.Insets(8, 8, 8, 8));
        pane.start();
        return box;
    }
}
