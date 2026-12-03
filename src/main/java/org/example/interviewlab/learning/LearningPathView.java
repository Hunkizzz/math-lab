package org.example.interviewlab.learning;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.example.interviewlab.AppContext;
import org.example.interviewlab.content.LearningStage;
import org.example.interviewlab.content.Topic;
import org.example.interviewlab.navigation.Navigator;
import org.example.interviewlab.ui.Cards;
import org.example.interviewlab.ui.Ui;

import java.util.*;

/**
 * Learning map.
 *
 * <p>If curated stages exist they are shown as a timeline; otherwise the map is derived from the
 * topics' declared levels. Nothing is locked: stages are recommendations, not gates.</p>
 */
public final class LearningPathView {

    private final AppContext context;
    private final Navigator navigator;

    public LearningPathView(AppContext context, Navigator navigator) {
        this.context = context;
        this.navigator = navigator;
    }

    public Node build() {
        VBox page = Ui.page();
        page.getChildren().addAll(
                Ui.label(org.example.interviewlab.i18n.I18n.tr("section.path"), "h1"),
                Ui.label("Карта подготовки: этапы, зависимости тем и контрольные задания. "
                        + "Все материалы доступны сразу — порядок рекомендованный, а не обязательный.", "muted"),
                progressCard());

        List<LearningStage> stages = context.content().stages();
        if (!stages.isEmpty()) {
            for (LearningStage stage : stages) {
                page.getChildren().add(stageCard(stage));
            }
        } else {
            page.getChildren().add(derivedMap());
        }
        return Ui.scroll(page);
    }

    private Node progressCard() {
        var progress = context.progress();
        Label overall = Ui.label("Общий прогресс: " + progress.overallPercent() + "%", "card-title");
        var bar = Ui.progress(progress.overallPercent() / 100.0);
        bar.getStyleClass().add("success");
        return Ui.card(overall, bar, Ui.label(
                "Изучено тем: " + progress.state().completedTopics.size()
                        + " · Решено задач: " + progress.solvedProblemCount(), "muted", "small"));
    }

    private Node derivedMap() {
        Map<Integer, List<Topic>> byLevel = new LinkedHashMap<>();
        for (Topic topic : context.content().topics()) {
            int level = topic.levels().isEmpty() ? 5 : topic.levels().get(0);
            byLevel.computeIfAbsent(level, key -> new ArrayList<>()).add(topic);
        }
        VBox map = new VBox(14);
        map.getChildren().add(Ui.label("Этапы по уровням", "h2"));
        byLevel.keySet().stream().sorted().forEach(level -> {
            List<Topic> topics = byLevel.get(level);
            topics.sort(Comparator.comparing(Topic::title));
            long done = topics.stream()
                    .filter(topic -> context.progress().state().completedTopics.contains(topic.id()))
                    .count();

            VBox stageBox = Ui.card();
            HBox header = new HBox(10,
                    Ui.levelBadge(level),
                    Ui.label("Level " + level + " · " + org.example.interviewlab.content.Level.of(level).title(),
                            "h2"),
                    Ui.hSpacer(),
                    Ui.label(done + " / " + topics.size(), "muted", "small"));
            header.setAlignment(Pos.CENTER_LEFT);
            stageBox.getChildren().add(header);
            stageBox.getChildren().add(Ui.label(
                    org.example.interviewlab.content.Level.of(level).description(), "muted", "small"));
            var bar = Ui.progress(topics.isEmpty() ? 0 : done / (double) topics.size());
            stageBox.getChildren().add(bar);

            for (Topic topic : topics) {
                HBox row = new HBox(8);
                row.setAlignment(Pos.CENTER_LEFT);
                boolean completed = context.progress().state().completedTopics.contains(topic.id());
                row.getChildren().addAll(
                        Ui.label(completed ? "✓" : "○", completed ? "ok-text" : "muted"),
                        Ui.label(topic.title(), "small"),
                        Ui.hSpacer(),
                        Ui.label(topic.section(), "muted", "small"));
                row.setStyle("-fx-cursor: hand;");
                row.setOnMouseClicked(event -> navigator.navigate(Navigator.topic(topic.id())));
                stageBox.getChildren().add(row);
            }
            map.getChildren().add(stageBox);
        });
        return map;
    }

    private Node stageCard(LearningStage stage) {
        VBox card = Ui.card();
        HBox header = new HBox(10,
                Ui.levelBadge(stage.level()),
                Ui.label(stage.title(), "h2"),
                Ui.hSpacer());
        header.setAlignment(Pos.CENTER_LEFT);
        card.getChildren().addAll(header, Ui.label(stage.goal(), "muted"));

        VBox topics = new VBox(6);
        for (String topicId : stage.topicIds()) {
            context.content().topic(topicId).ifPresent(topic -> {
                boolean completed = context.progress().state().completedTopics.contains(topic.id());
                HBox row = new HBox(8,
                        Ui.label(completed ? "✓" : "○", completed ? "ok-text" : "muted"),
                        Ui.label(topic.title(), "small"));
                row.setAlignment(Pos.CENTER_LEFT);
                row.setStyle("-fx-cursor: hand;");
                row.setOnMouseClicked(event -> navigator.navigate(Navigator.topic(topic.id())));
                topics.getChildren().add(row);
            });
        }
        card.getChildren().add(topics);

        if (!stage.checkpointProblemIds().isEmpty()) {
            card.getChildren().add(Ui.label("Контрольные задания", "h3"));
            for (String problemId : stage.checkpointProblemIds()) {
                context.content().problem(problemId).ifPresent(problem ->
                        card.getChildren().add(Cards.problemCard(problem, context, navigator)));
            }
        }
        return card;
    }
}
