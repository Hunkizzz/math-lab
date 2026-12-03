package org.example.interviewlab.kubernetes;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.example.interviewlab.AppContext;
import org.example.interviewlab.content.IncidentScenario;
import org.example.interviewlab.navigation.Navigator;
import org.example.interviewlab.ui.Cards;
import org.example.interviewlab.ui.Ui;

import java.util.List;

/**
 * Kubernetes operations simulator and the incident catalogue.
 */
public final class KubernetesLabView {

    private final AppContext context;
    private final Navigator navigator;
    private final ClusterSim cluster = new ClusterSim();

    private final VBox nodesBox = new VBox(10);
    private final Label summary = new Label();
    private final TextArea events = new TextArea();

    public KubernetesLabView(AppContext context, Navigator navigator) {
        this.context = context;
        this.navigator = navigator;
    }

    private static int parse(String text, int fallback) {
        try {
            return Integer.parseInt(text.strip());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public Node build() {
        VBox page = Ui.page();
        Label title = Ui.label("Kubernetes & SRE Lab", "h1");
        Label subtitle = Ui.label("Учебная модель кластера: scheduling по requests, readiness, "
                + "CrashLoopBackOff, OOMKilled, потеря узла и rolling update. Это симулятор, "
                + "а не реальный control plane.", "muted");
        subtitle.setWrapText(true);
        subtitle.setMaxWidth(1000);

        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getTabs().addAll(new Tab("Кластер", clusterTab()), new Tab("Инциденты", incidentsTab()));
        VBox.setVgrow(tabs, Priority.ALWAYS);
        tabs.setPrefHeight(620);

        page.getChildren().addAll(title, subtitle, tabs);
        render();
        return Ui.scroll(page);
    }

    private Node clusterTab() {
        Spinner<Integer> replicas = new Spinner<>(0, 12, cluster.replicas());
        TextField cpu = new TextField(String.valueOf(cluster.cpuRequest()));
        cpu.setPrefWidth(70);
        TextField memory = new TextField(String.valueOf(cluster.memRequest()));
        memory.setPrefWidth(70);
        TextField limit = new TextField(String.valueOf(cluster.memLimit()));
        limit.setPrefWidth(70);

        HBox scaleRow = new HBox(8, Ui.label("replicas", "small"), replicas,
                Ui.primary("scale", () -> {
                    cluster.scale(replicas.getValue());
                    render();
                }),
                Ui.label("cpu request (m)", "small"), cpu,
                Ui.label("mem request (Mi)", "small"), memory,
                Ui.label("mem limit (Mi)", "small"), limit,
                Ui.button("apply resources", () -> {
                    cluster.setResources(parse(cpu.getText(), 500), parse(memory.getText(), 512),
                            parse(limit.getText(), 512));
                    render();
                }));
        scaleRow.setAlignment(Pos.CENTER_LEFT);

        HBox faultRow = new HBox(8,
                Ui.button("Сломать readiness", () -> {
                    cluster.breakReadiness(true);
                    render();
                }),
                Ui.button("Починить readiness", () -> {
                    cluster.breakReadiness(false);
                    render();
                }),
                Ui.button("Плохой образ", () -> {
                    cluster.setBadImage(true);
                    render();
                }),
                Ui.button("Rollout v2.0.0", () -> {
                    cluster.setBadImage(false);
                    render();
                }),
                Ui.button("Rollback", () -> {
                    cluster.rollback();
                    render();
                }),
                Ui.button("Потерять node-2", () -> {
                    cluster.loseNode(1);
                    render();
                }),
                Ui.button("Вернуть узлы", () -> {
                    cluster.restoreNodes();
                    render();
                }),
                Ui.button("Сброс", () -> {
                    cluster.reset();
                    render();
                }));
        faultRow.setAlignment(Pos.CENTER_LEFT);

        summary.getStyleClass().add("card-title");
        nodesBox.setFillWidth(true);
        events.setEditable(false);
        events.setPrefRowCount(10);
        events.getStyleClass().add("mono");

        VBox controls = new VBox(8, scaleRow, faultRow);
        controls.getStyleClass().add("card");

        VBox clusterCard = new VBox(8, Ui.label("Состояние кластера", "h3"), summary, nodesBox);
        clusterCard.getStyleClass().add("card");

        VBox eventsCard = new VBox(6, Ui.label("События", "h3"), events);
        eventsCard.getStyleClass().add("card");

        VBox content = new VBox(12, controls, clusterCard, eventsCard,
                Ui.label("Ограничения модели: нет control plane, kubelet, CNI/CSI, NetworkPolicy и HPA. "
                        + "Scheduling упрощён до first-fit по requests; probes и OOMKilled смоделированы "
                        + "по правилам, а не реальным kubelet.", "muted", "small"));
        content.setPadding(new javafx.geometry.Insets(10));
        return new javafx.scene.control.ScrollPane(content);
    }

    private void render() {
        summary.setText(cluster.summary());
        nodesBox.getChildren().clear();
        for (ClusterSim.NodeState node : cluster.nodes()) {
            FlowPane podChips = new FlowPane(6, 6);
            List<ClusterSim.Pod> pods = cluster.pods().stream()
                    .filter(pod -> node.name().equals(pod.node())).toList();
            for (ClusterSim.Pod pod : pods) {
                String style = pod.ready() ? "ok" : "danger";
                javafx.scene.control.Label chip = Ui.chip(pod.name().replace("checkout-api-", "")
                        + " · " + pod.shortStatus()
                        + (pod.restarts() > 0 ? " · restarts " + pod.restarts() : ""), style);
                chip.setTooltip(new javafx.scene.control.Tooltip(
                        "image " + pod.image() + "\nreq " + pod.cpuMilli() + "m/" + pod.memMb() + "Mi"
                                + (pod.reason().isBlank() ? "" : "\n" + pod.reason())));
                podChips.getChildren().add(chip);
            }
            List<ClusterSim.Pod> pending = cluster.pods().stream()
                    .filter(pod -> pod.node().isEmpty()).toList();
            HBox header = new HBox(8,
                    Ui.label(node.name(), "card-title"),
                    node.alive() ? Ui.chip("Ready", "ok") : Ui.chip("NotReady", "danger"),
                    Ui.label(node.cpuMilli() + "m / " + node.memMb() + "Mi", "muted", "small"));
            header.setAlignment(Pos.CENTER_LEFT);
            VBox box = new VBox(6, header, podChips);
            if (!pending.isEmpty() && node == cluster.nodes().get(0)) {
                FlowPane pendingChips = new FlowPane(6, 6);
                pending.forEach(pod -> pendingChips.getChildren()
                        .add(Ui.chip(pod.name() + " · Pending", "warn")));
                box.getChildren().add(new VBox(4, Ui.label("Pending (нет места)", "small"), pendingChips));
            }
            box.getStyleClass().add("card-flat");
            nodesBox.getChildren().add(box);
        }
        StringBuilder builder = new StringBuilder();
        List<String> all = cluster.events();
        int from = Math.max(0, all.size() - 25);
        for (int i = from; i < all.size(); i++) {
            builder.append(all.get(i)).append('\n');
        }
        events.setText(builder.toString());
    }

    private Node incidentsTab() {
        VBox content = new VBox(10);
        Label hint = Ui.label("Разберите инцидент: изучите доказательства, сформируйте гипотезу и "
                + "выберите действие. Оценка зависит от числа попыток.", "muted", "small");
        hint.setWrapText(true);
        content.getChildren().add(hint);
        for (IncidentScenario scenario : context.content().incidents()) {
            VBox card = Ui.card();
            HBox header = new HBox(8,
                    Ui.chip(scenario.severity(), "danger"),
                    Ui.label(scenario.title(), "card-title"),
                    Ui.hSpacer(),
                    Ui.chip(scenario.service()));
            header.setAlignment(Pos.CENTER_LEFT);
            Label summary = Ui.label(scenario.summary(), "muted", "small");
            summary.setWrapText(true);
            card.getChildren().addAll(header, summary,
                    Ui.primary("Открыть инцидент →",
                            () -> navigator.navigate("incidents/" + scenario.id())));
            content.getChildren().add(card);
        }
        if (context.content().incidents().isEmpty()) {
            content.getChildren().add(Cards.emptyState("Инциденты не загружены",
                    "Проверьте content/incidents.json.", List.of()));
        }
        return new javafx.scene.control.ScrollPane(content);
    }
}
