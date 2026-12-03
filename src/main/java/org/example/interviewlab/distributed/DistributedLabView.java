package org.example.interviewlab.distributed;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.example.interviewlab.ui.Cards;
import org.example.interviewlab.ui.Ui;

import java.util.ArrayList;
import java.util.List;

/**
 * Distributed systems lab: replication freshness, quorum arithmetic and a partition trade-off.
 * These are conceptual models with explicit simplifications.
 */
public final class DistributedLabView {

    private final int replicas = 3;
    private final List<String> followers = new ArrayList<>(List.of("v0", "v0"));
    private final List<Boolean> followerUpdated = new ArrayList<>(List.of(true, true));
    private final Label writeStatus = new Label();
    private final VBox replicaBox = new VBox(6);
    private final Label partitionStatus = new Label();
    private final VBox partitionBox = new VBox(6);
    private String leaderValue = "v0";
    private boolean partition;
    private boolean apMode = true;

    public Node build() {
        VBox page = Ui.page();
        Label title = Ui.label("Distributed Systems Lab", "h1");
        Label subtitle = Ui.label("Репликация, кворум и поведение при сетевом разделении. "
                + "Модели концептуальные: они показывают компромиссы, а не конкретную реализацию.", "muted");
        subtitle.setWrapText(true);
        subtitle.setMaxWidth(1000);

        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getTabs().addAll(new Tab("Репликация", replication()),
                new Tab("Кворум", quorum()),
                new Tab("Разделение (CAP)", partitionTab()));
        VBox.setVgrow(tabs, Priority.ALWAYS);
        tabs.setPrefHeight(560);
        page.getChildren().addAll(title, subtitle, tabs,
                Ui.label("Ограничение: нет сети, часов, реальных узлов и консенсуса. Модель "
                        + "иллюстрирует терминологию и компромиссы; для проверки гипотез используйте "
                        + "распределённую БД или симулятор вроде Jepsen.", "muted", "small"));
        renderReplication();
        return Ui.scroll(page);
    }

    private Node replication() {
        VBox content = new VBox(12);
        Label mode = Ui.label("Асинхронная репликация: follower может отставать, чтение с него — stale.",
                "muted", "small");
        HBox actions = new HBox(8,
                Ui.primary("Записать новую версию", () -> {
                    leaderValue = "v" + (Integer.parseInt(leaderValue.substring(1)) + 1);
                    followerUpdated.replaceAll(value -> false);
                    writeStatus.setText("Лидер записал " + leaderValue + "; followers ещё не получили "
                            + "реплику (async).");
                    renderReplication();
                }),
                Ui.button("Реплицировать на followers", () -> {
                    for (int i = 0; i < followers.size(); i++) {
                        followers.set(i, leaderValue);
                        followerUpdated.set(i, true);
                    }
                    writeStatus.setText("Followers догнали лидера: " + leaderValue
                            + ". В sync-режиме это произошло бы до подтверждения клиенту.");
                    renderReplication();
                }));
        actions.setAlignment(Pos.CENTER_LEFT);
        content.getChildren().addAll(mode, actions, writeStatus, replicaBox);
        return new javafx.scene.control.ScrollPane(content);
    }

    private void renderReplication() {
        replicaBox.getChildren().clear();
        replicaBox.getChildren().add(replicaRow("leader", leaderValue, true));
        for (int i = 0; i < followers.size(); i++) {
            boolean fresh = followerUpdated.get(i);
            replicaBox.getChildren().add(replicaRow("follower-" + (i + 1), followers.get(i), fresh));
        }
        replicaBox.getChildren().add(Ui.label("Чтение с follower-1: " + followers.get(0)
                + (followerUpdated.get(0) ? " (актуально)" : " (stale read)"), "small"));
    }

    private Node replicaRow(String name, String value, boolean fresh) {
        HBox row = new HBox(10, Ui.label(name, "card-title"), Ui.chip(value, fresh ? "ok" : "warn"),
                Ui.label(fresh ? "актуален" : "отстаёт", "muted", "small"));
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("card-flat");
        return row;
    }

    private Node quorum() {
        VBox content = new VBox(14);
        Spinner<Integer> n = new Spinner<>(1, 7, 3);
        Spinner<Integer> w = new Spinner<>(1, 7, 2);
        Spinner<Integer> r = new Spinner<>(1, 7, 2);
        Label verdict = new Label();
        Label overlap = new Label();
        verdict.getStyleClass().add("card-title");

        Runnable evaluate = () -> {
            int nodes = n.getValue();
            int writes = Math.min(w.getValue(), nodes);
            int reads = Math.min(r.getValue(), nodes);
            boolean strong = writes + reads > nodes;
            verdict.setText(strong ? "W + R > N → read видит последнюю подтверждённую запись"
                    : "W + R ≤ N → возможен stale read: наборы чтения и записи не пересекаются");
            verdict.setStyle("-fx-text-fill: " + (strong ? "#4ad08a" : "#f0b429") + ";");
            overlap.setText("N = " + nodes + ", W = " + writes + ", R = " + reads
                    + " · W + R = " + (writes + reads)
                    + (strong ? " > " : " ≤ ") + "N = " + nodes);
        };
        n.valueProperty().addListener((observable, old, value) -> evaluate.run());
        w.valueProperty().addListener((observable, old, value) -> evaluate.run());
        r.valueProperty().addListener((observable, old, value) -> evaluate.run());
        evaluate.run();

        VBox card = Ui.card(
                Ui.label("Кворумная арифметика", "h2"),
                new HBox(10, Ui.label("N (реплики)", "small"), n),
                new HBox(10, Ui.label("W (подтверждение записи)", "small"), w),
                new HBox(10, Ui.label("R (опрашиваемых при чтении)", "small"), r),
                verdict, overlap,
                Cards.emptyState("Важно",
                        "W + R > N даёт пересечение множеств и сильную согласованность при условии, "
                                + "что узлы не откатывают подтверждённые записи. Это не отменяет CAP: "
                                + "при разделении придётся выбрать поведение.",
                        List.of()));
        content.getChildren().add(card);
        return new javafx.scene.control.ScrollPane(content);
    }

    private Node partitionTab() {
        VBox content = new VBox(12);
        ToggleButton split = new ToggleButton("Сеть разделена");
        split.getStyleClass().add("toggle-button");
        split.setOnAction(event -> {
            partition = split.isSelected();
            partitionStatus.setText(partition
                    ? "Раздел: меньшинство реплик изолировано. Что выберете — CP или AP?"
                    : "Сеть восстановлена: нужно согласовать расхождения.");
            renderPartition();
        });
        HBox modes = new HBox(8,
                Ui.button("CP: отклонять записи в меньшинстве", () -> {
                    if (!partition) {
                        partitionStatus.setText("Разделения нет — оба режима эквивалентны.");
                    } else {
                        apMode = false;
                        partitionStatus.setText("CP: клиент меньшинства получает ошибку "
                                + "(Unavailable), данные остаются согласованными. Доступность снижена.");
                    }
                    renderPartition();
                }),
                Ui.button("AP: принимать записи, согласовать позже", () -> {
                    if (!partition) {
                        partitionStatus.setText("Разделения нет — оба режима эквивалентны.");
                    } else {
                        apMode = true;
                        partitionStatus.setText("AP: меньшинство принимает записи, возникает расхождение. "
                                + "После восстановления нужен конфликт-резолвинг (LWW/vector clock/CRDT).");
                    }
                    renderPartition();
                }));
        modes.setAlignment(Pos.CENTER_LEFT);
        partitionStatus.getStyleClass().add("card-title");
        partitionStatus.setWrapText(true);
        content.getChildren().addAll(new HBox(10, split), modes, partitionStatus, partitionBox);
        renderPartition();
        return new javafx.scene.control.ScrollPane(content);
    }

    private void renderPartition() {
        partitionBox.getChildren().clear();
        if (!partition) {
            partitionBox.getChildren().add(Ui.label("Кластер консистентен: leader + 2 followers.", "small"));
            return;
        }
        String minorityValue = apMode ? leaderValue + "-conflict" : leaderValue;
        partitionBox.getChildren().addAll(
                Ui.label("Majority: " + leaderValue + " (продолжает обслуживать)", "ok-text", "small"),
                Ui.label("Minority: " + minorityValue
                        + (apMode ? " (принял запись)" : " (записи отклонены)"), "warn-text", "small"),
                Ui.label(apMode
                        ? "После heal: две версии одного ключа → нужен merge и стратегия разрешения конфликтов."
                        : "После heal: расхождений нет, но клиенты меньшинства были недоступны.", "small"));
    }
}
