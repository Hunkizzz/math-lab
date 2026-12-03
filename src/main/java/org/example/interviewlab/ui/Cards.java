package org.example.interviewlab.ui;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.example.interviewlab.AppContext;
import org.example.interviewlab.content.Difficulty;
import org.example.interviewlab.content.Problem;
import org.example.interviewlab.content.Topic;
import org.example.interviewlab.navigation.Navigator;
import org.example.interviewlab.progress.ProblemProgress;

import java.util.List;

/**
 * Reusable cards used by the dashboard, catalogues and section pages.
 */
public final class Cards {

    private Cards() {
    }

    public static Label difficultyChip(Difficulty difficulty) {
        String variant = switch (difficulty) {
            case EASY -> "ok";
            case MEDIUM -> "accent";
            case HARD -> "warn";
            case EXPERT -> "danger";
        };
        return Ui.chip(difficulty.russian(), variant);
    }

    public static VBox problemCard(Problem problem, AppContext context, Navigator navigator) {
        HBox top = new HBox(8);
        top.setAlignment(Pos.CENTER_LEFT);
        Label title = Ui.label(problem.title(), "card-title");
        top.getChildren().addAll(
                Ui.levelBadge(problem.level()),
                title,
                Ui.hSpacer(),
                difficultyChip(problem.difficulty()));

        HBox meta = new HBox(6);
        meta.setAlignment(Pos.CENTER_LEFT);
        meta.getChildren().add(Ui.label(problem.category(), "muted", "small"));
        for (String tag : problem.tags().stream().limit(3).toList()) {
            meta.getChildren().add(Ui.chip(tag));
        }

        ProblemProgress progress = context.progress().state().problems.get(problem.id());
        Label state = new Label();
        if (progress != null && progress.solved) {
            state.setText("решение зачтено");
            state.getStyleClass().addAll("chip", "ok");
        } else if (progress != null && progress.attempts > 0) {
            state.setText("попыток: " + progress.attempts);
            state.getStyleClass().addAll("chip", "warn");
        } else {
            state.setText(problem.hasVisualizer() ? "есть визуализация" : "новая");
            state.getStyleClass().addAll("chip");
        }

        VBox card = Ui.card(top, meta, state);
        card.setMaxWidth(Double.MAX_VALUE);
        card.setOnMouseClicked(event -> navigator.navigate(Navigator.problem(problem.id())));
        card.setStyle("-fx-cursor: hand;");
        return card;
    }

    public static VBox topicCard(Topic topic, AppContext context, Navigator navigator) {
        HBox top = new HBox(8);
        top.setAlignment(Pos.CENTER_LEFT);
        Label title = Ui.label(topic.title(), "card-title");
        top.getChildren().addAll(title, Ui.hSpacer());
        for (int level : topic.levels()) {
            top.getChildren().add(Ui.levelBadge(level));
        }
        boolean completed = context.progress().state().completedTopics.contains(topic.id());
        if (completed) {
            top.getChildren().add(Ui.chip("изучено", "ok"));
        }

        Label summary = Ui.label(topic.summary(), "muted", "small");
        summary.setWrapText(true);
        summary.setMaxWidth(720);

        FlowPane tags = new FlowPane(5, 4);
        topic.tags().stream().limit(5).forEach(tag -> tags.getChildren().add(Ui.chip(tag)));

        VBox card = Ui.card(top, summary, tags);
        card.setMaxWidth(Double.MAX_VALUE);
        card.setOnMouseClicked(event -> navigator.navigate(Navigator.topic(topic.id())));
        card.setStyle("-fx-cursor: hand;");
        return card;
    }

    public static HBox row(Node... nodes) {
        HBox box = new HBox(10, nodes);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    public static VBox statCard(String value, String label, String hint, String variant) {
        Label valueLabel = Ui.label(value, "stat-value");
        Label labelLabel = Ui.label(label, "stat-label");
        Label hintLabel = Ui.label(hint, "muted", "small");
        hintLabel.setWrapText(true);
        VBox card = Ui.card(valueLabel, labelLabel, hintLabel);
        card.setMinWidth(130);
        card.setMaxWidth(Double.MAX_VALUE);
        if (variant != null) {
            valueLabel.setStyle("-fx-text-fill: " + variant + ";");
        }
        return card;
    }

    public static VBox emptyState(String title, String text, List<Node> actions) {
        VBox box = new VBox(6);
        box.getStyleClass().add("card");
        box.getChildren().addAll(Ui.label(title, "card-title"), Ui.label(text, "muted", "small"));
        if (actions != null && !actions.isEmpty()) {
            HBox actionsBox = new HBox(8);
            actionsBox.getChildren().addAll(actions);
            box.getChildren().add(actionsBox);
        }
        return box;
    }
}
