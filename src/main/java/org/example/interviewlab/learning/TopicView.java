package org.example.interviewlab.learning;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.example.interviewlab.AppContext;
import org.example.interviewlab.content.Problem;
import org.example.interviewlab.content.Topic;
import org.example.interviewlab.navigation.Navigator;
import org.example.interviewlab.ui.Cards;
import org.example.interviewlab.ui.MarkdownView;
import org.example.interviewlab.ui.Ui;

import java.util.List;

/**
 * Full topic page: theory sections, interview questions, practice and related topics.
 */
public final class TopicView {

    private final Topic topic;
    private final AppContext context;
    private final Navigator navigator;

    public TopicView(Topic topic, AppContext context, Navigator navigator) {
        this.topic = topic;
        this.context = context;
        this.navigator = navigator;
    }

    public Node build() {
        VBox page = Ui.page();
        page.setMaxWidth(900);
        page.getChildren().add(header());
        page.getChildren().add(Ui.label(
                "Подчёркнутые термины кликабельны: откроется определение и ссылка на профильную тему.",
                "muted", "small"));

        for (Topic.Section section : topic.sections()) {
            VBox card = Ui.card();
            Label heading = Ui.label(section.heading(), "h2");
            MarkdownView body = new MarkdownView(section.body());
            HBox headingRow = new HBox(8, heading, Ui.hSpacer(),
                    Ui.copyButton(() -> section.heading() + "\n\n" + section.body()));
            headingRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            card.getChildren().addAll(headingRow, body);
            page.getChildren().add(card);
        }

        if (!topic.questions().isEmpty()) {
            page.getChildren().add(questions());
        }

        List<Problem> practice = practice();
        if (!practice.isEmpty()) {
            VBox practiceCard = new VBox(10);
            practiceCard.getChildren().add(Ui.label("Практика по теме", "h2"));
            for (Problem problem : practice) {
                practiceCard.getChildren().add(Cards.problemCard(problem, context, navigator));
            }
            page.getChildren().add(practiceCard);
        }

        if (!topic.related().isEmpty()) {
            page.getChildren().add(related());
        }
        return Ui.scroll(page);
    }

    private Node header() {
        boolean completed = context.progress().state().completedTopics.contains(topic.id());
        Label title = Ui.label(topic.title(), "h1");
        title.setWrapText(true);
        Label summary = Ui.label(topic.summary(), "muted");
        summary.setWrapText(true);
        summary.setMaxWidth(900);

        FlowPane chips = new FlowPane(6, 6);
        for (int level : topic.levels()) {
            chips.getChildren().add(Ui.levelBadge(level));
        }
        for (String tag : topic.tags()) {
            chips.getChildren().add(Ui.chip(tag));
        }
        if (completed) {
            chips.getChildren().add(Ui.chip("тема изучена", "ok"));
        }

        Button toggle = completed
                ? Ui.button("Отметить как неизученную", this::toggle)
                : Ui.primary("Отметить как изученную", this::toggle);

        HBox actions = new HBox(8, toggle);
        actions.setAlignment(Pos.CENTER_LEFT);

        VBox header = new VBox(8, title, summary, chips, actions);
        header.getStyleClass().add("hero");
        return header;
    }

    private void toggle() {
        context.progress().toggleTopicCompleted(topic.id());
        context.progress().store().save();
        navigator.refresh();
    }

    private Node questions() {
        VBox card = Ui.card();
        card.getChildren().add(Ui.label("Вопросы интервьюера", "h2"));
        for (Topic.Question question : topic.questions()) {
            VBox content = new VBox(6);
            Label answer = new Label(question.answer());
            answer.setWrapText(true);
            content.getChildren().addAll(
                    Ui.label("Уровень " + question.level(), "muted", "small"),
                    answer);
            TitledPane pane = new TitledPane(question.question(), content);
            pane.getStyleClass().add("card-flat");
            card.getChildren().add(pane);
        }
        return card;
    }

    private List<Problem> practice() {
        return topic.practiceProblemIds().stream()
                .map(id -> context.content().problem(id).orElse(null))
                .filter(java.util.Objects::nonNull)
                .toList();
    }

    private Node related() {
        VBox card = Ui.card();
        card.getChildren().add(Ui.label("Связанные темы", "h2"));
        FlowPane flow = new FlowPane(8, 8);
        for (String id : topic.related()) {
            context.content().topic(id).ifPresent(related -> {
                Button button = Ui.button(related.title());
                button.setOnAction(event -> navigator.navigate(Navigator.topic(id)));
                flow.getChildren().add(button);
            });
        }
        card.getChildren().add(flow);
        return card;
    }
}
