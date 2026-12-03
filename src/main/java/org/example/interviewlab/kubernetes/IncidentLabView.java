package org.example.interviewlab.kubernetes;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.example.interviewlab.AppContext;
import org.example.interviewlab.content.IncidentScenario;
import org.example.interviewlab.navigation.Navigator;
import org.example.interviewlab.ui.Ui;

import java.util.ArrayList;
import java.util.List;

/**
 * One production incident: evidence inspection, hypotheses, remediation and debrief.
 */
public final class IncidentLabView {

    private final IncidentScenario scenario;
    private final AppContext context;
    private final Navigator navigator;
    private final VBox feedback = new VBox(6);
    private final VBox resolution = new VBox(6);
    private final List<String> attempted = new ArrayList<>();
    private boolean solved;
    private int correctAttempt = -1;

    public IncidentLabView(IncidentScenario scenario, AppContext context, Navigator navigator) {
        this.scenario = scenario;
        this.context = context;
        this.navigator = navigator;
    }

    public Node build() {
        VBox page = Ui.page();
        page.getChildren().addAll(header(), evidenceCard(), actionsCard(), resolution, feedback);
        return Ui.scroll(page);
    }

    private Node header() {
        HBox top = new HBox(10,
                Ui.chip(scenario.severity(), "danger"),
                Ui.label(scenario.title(), "h1"),
                Ui.chip(scenario.service(), "accent"));
        top.setAlignment(Pos.CENTER_LEFT);
        Label summary = Ui.label(scenario.summary(), "muted");
        summary.setWrapText(true);
        summary.setMaxWidth(980);
        HBox nav = new HBox(8, Ui.ghost("← Все инциденты", () -> navigator.navigate("k8s-lab")));
        return new VBox(8, top, summary, nav);
    }

    private Node evidenceCard() {
        VBox card = Ui.card();
        card.getChildren().add(Ui.label("Доказательства", "h2"));
        for (IncidentScenario.Evidence item : scenario.evidence()) {
            Label content = new Label(item.content());
            content.getStyleClass().add("mono");
            content.getStyleClass().add("small");
            content.setWrapText(true);
            VBox body = new VBox(4, Ui.chip(item.kind(), "accent"), content);
            TitledPane pane = new TitledPane(item.label(), body);
            pane.setExpanded(false);
            card.getChildren().add(pane);
        }
        return card;
    }

    private Node actionsCard() {
        VBox card = Ui.card();
        card.getChildren().add(Ui.label("Действия дежурного", "h2"));
        for (IncidentScenario.Action action : scenario.actions()) {
            Label result = new Label();
            result.setWrapText(true);
            result.getStyleClass().add("small");
            var button = Ui.button(action.label());
            button.setMaxWidth(Double.MAX_VALUE);
            button.setAlignment(Pos.CENTER_LEFT);
            button.setOnAction(event -> {
                if (solved) {
                    return;
                }
                attempted.add(action.id());
                if (action.correct()) {
                    solved = true;
                    correctAttempt = attempted.size();
                    result.setText("✓ " + action.result());
                    result.getStyleClass().add("ok-text");
                    button.setDisable(true);
                    showResolution();
                } else {
                    result.setText("✗ " + action.result());
                    result.getStyleClass().add("error-text");
                    if (attempted.size() >= 3) {
                        revealRootCause("После трёх попыток показываем первопричину — это часть обучения.");
                    }
                }
                feedback.getChildren().add(statusCard());
            });
            card.getChildren().add(new VBox(4, button, result));
        }
        return card;
    }

    private Node statusCard() {
        VBox card = Ui.card();
        if (solved) {
            int score = correctAttempt == 1 ? 100 : correctAttempt == 2 ? 80 : 60;
            card.getChildren().addAll(
                    Ui.label("Инцидент разобран", "h2"),
                    Ui.label("Оценка: " + score + "/100 (попыток: " + correctAttempt + ")", "card-title"),
                    Ui.label("Root cause: " + scenario.rootCause(), "small"));
            context.progress().incrementCounter("incident:solved", 1);
        } else {
            card.getChildren().add(Ui.label("Пока не решено", "card-title"));
        }
        return card;
    }

    private void showResolution() {
        resolution.getChildren().clear();
        VBox card = Ui.card();
        card.getChildren().addAll(
                Ui.label("Разбор", "h2"),
                Ui.label("Root cause: " + scenario.rootCause(), "card-title"),
                Ui.label("Порядок восстановления:", "h3"));
        for (String step : scenario.resolutionSteps()) {
            Label label = Ui.label("• " + step, "small");
            label.setWrapText(true);
            card.getChildren().add(label);
        }
        card.getChildren().add(new org.example.interviewlab.ui.MarkdownView(scenario.explanation()));
        resolution.getChildren().add(card);
    }

    private void revealRootCause(String note) {
        if (solved) {
            return;
        }
        VBox card = Ui.card();
        card.getChildren().addAll(
                Ui.label("Первопричина", "h2"),
                Ui.label(scenario.rootCause(), "card-title"),
                Ui.label(note, "muted", "small"));
        resolution.getChildren().setAll(card);
    }
}
