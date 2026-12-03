package org.example.interviewlab.math.ui;

import javafx.scene.Node;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import org.example.interviewlab.AppContext;
import org.example.interviewlab.algorithms.Visualizer;
import org.example.interviewlab.algorithms.Visualizers;
import org.example.interviewlab.content.Problem;
import org.example.interviewlab.navigation.Navigator;
import org.example.interviewlab.ui.Cards;
import org.example.interviewlab.ui.Ui;

import java.util.List;

/**
 * Existing step-by-step visualizers, topics and practice problems for mathematics.
 */
public final class ResourcesPanel {

    private final AppContext context;
    private final Navigator navigator;

    public ResourcesPanel(AppContext context, Navigator navigator) {
        this.context = context;
        this.navigator = navigator;
    }

    public Node build() {
        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getTabs().addAll(new Tab("Визуализаторы", visualizers()),
                new Tab("Темы", topics()), new Tab("Задачи", problems()));
        return MathWidgets.scroll(MathWidgets.page("Mathematics Resources",
                "Существующие пошаговые алгоритмы, теория и практика раздела Mathematics.",
                tabs));
    }

    private Node visualizers() {
        List<Visualizer> visualizers = Visualizers.catalog().stream()
                .filter(visualizer -> "Mathematics".equals(visualizer.category()))
                .toList();
        VBox box = new VBox(8, Ui.label("Интерактивные методы: " + visualizers.size(), "h2"));
        FlowPane cards = new FlowPane(10, 10);
        for (Visualizer visualizer : visualizers) {
            VBox card = Ui.card();
            card.setPrefWidth(300);
            card.setMinHeight(130);
            card.getChildren().addAll(
                    Ui.label(visualizer.title(), "card-title"),
                    Ui.label(visualizer.summary(), "muted", "small"),
                    Ui.chip(visualizer.complexity()));
            card.setStyle("-fx-cursor: hand;");
            card.setOnMouseClicked(event -> navigator.navigate(Navigator.visualizer(visualizer.id())));
            cards.getChildren().add(card);
        }
        box.getChildren().add(cards);
        return box;
    }

    private Node topics() {
        VBox box = new VBox(10, Ui.label("Темы раздела", "h2"));
        context.content().topicsBySection("mathematics").forEach(topic ->
                box.getChildren().add(Cards.topicCard(topic, context, navigator)));
        if (box.getChildren().size() == 1) {
            box.getChildren().add(Ui.label("Темы не загружены.", "muted"));
        }
        return box;
    }

    private Node problems() {
        VBox box = new VBox(10, Ui.label("Практика", "h2"));
        List<Problem> problems = context.content().problems().stream()
                .filter(problem -> "Mathematics".equalsIgnoreCase(problem.category()))
                .toList();
        for (Problem problem : problems) {
            box.getChildren().add(Cards.problemCard(problem, context, navigator));
        }
        if (problems.isEmpty()) {
            box.getChildren().add(Ui.label("Задачи не загружены.", "muted"));
        }
        return box;
    }
}
