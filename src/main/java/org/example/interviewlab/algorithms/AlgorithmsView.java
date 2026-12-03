package org.example.interviewlab.algorithms;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.example.interviewlab.AppContext;
import org.example.interviewlab.content.Difficulty;
import org.example.interviewlab.content.Problem;
import org.example.interviewlab.navigation.Navigator;
import org.example.interviewlab.ui.Cards;
import org.example.interviewlab.ui.Ui;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Algorithm lab entry point: visualiser catalogue plus a filterable problem catalogue.
 */
public final class AlgorithmsView {

    private final AppContext context;
    private final Navigator navigator;

    public AlgorithmsView(AppContext context, Navigator navigator) {
        this.context = context;
        this.navigator = navigator;
    }

    public Node build() {
        VBox page = Ui.page();
        Node tabs = tabs();
        VBox.setVgrow(tabs, javafx.scene.layout.Priority.ALWAYS);
        page.getChildren().addAll(header(), tabs);
        return page;
    }

    private Node header() {
        Label title = Ui.label("Алгоритмическая лаборатория", "h1");
        Label subtitle = Ui.label("Пошаговое выполнение реальных алгоритмов: каждое состояние — это "
                + "фактические значения переменных в приведённом коде. Можно идти назад, менять вход и "
                + "сравнивать стратегии.", "muted");
        subtitle.setWrapText(true);
        subtitle.setMaxWidth(940);
        HBox stats = new HBox(8,
                Ui.chip("Визуализаторов: " + Visualizers.catalog().size(), "accent"),
                Ui.chip("Задач: " + context.content().problems().size()),
                Ui.chip("Решено: " + context.progress().solvedProblemCount(), "ok"));
        stats.setAlignment(Pos.CENTER_LEFT);
        return new VBox(6, title, subtitle, stats);
    }

    private Node tabs() {
        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        Tab lab = new Tab("Лаборатория", Ui.scroll(labCatalog()));
        Tab problems = new Tab("Каталог задач", Ui.scroll(problemCatalog()));
        tabs.getTabs().addAll(lab, problems);
        return tabs;
    }

    private Node labCatalog() {
        VBox content = new VBox(16);
        Map<String, List<Visualizer>> grouped = Visualizers.byCategory();
        for (Map.Entry<String, List<Visualizer>> entry : grouped.entrySet()) {
            VBox section = new VBox(8);
            section.getChildren().add(Ui.label(entry.getKey(), "h2"));
            FlowPane flow = new FlowPane(10, 10);
            for (Visualizer visualizer : entry.getValue()) {
                flow.getChildren().add(visualizerCard(visualizer));
            }
            section.getChildren().add(flow);
            content.getChildren().add(section);
        }
        return content;
    }

    private Node visualizerCard(Visualizer visualizer) {
        VBox card = Ui.card();
        HBox top = new HBox(8, Ui.levelBadge(visualizer.level()), Ui.label(visualizer.title(), "card-title"));
        top.setAlignment(Pos.CENTER_LEFT);
        Label summary = Ui.label(visualizer.summary(), "muted", "small");
        summary.setWrapText(true);
        summary.setMaxWidth(300);
        card.getChildren().addAll(top, summary, Ui.chip(visualizer.complexity()));
        card.setPrefWidth(320);
        card.setMinHeight(150);
        card.setStyle("-fx-cursor: hand;");
        card.setOnMouseClicked(event -> navigator.navigate(Navigator.visualizer(visualizer.id())));
        return card;
    }

    private Node problemCatalog() {
        VBox content = new VBox(12);
        TextField search = new TextField();
        search.setPromptText("Поиск по названию, категории, тегу");

        ComboBox<String> levelBox = new ComboBox<>();
        levelBox.getItems().add("Все уровни");
        levelBox.getItems().addAll("1", "2", "3", "4", "5");
        levelBox.getSelectionModel().selectFirst();

        ComboBox<String> categoryBox = new ComboBox<>();
        categoryBox.getItems().add("Все категории");
        categoryBox.getItems().addAll(context.content().categories());
        categoryBox.getSelectionModel().selectFirst();

        ComboBox<String> difficultyBox = new ComboBox<>();
        difficultyBox.getItems().add("Любая сложность");
        for (Difficulty difficulty : Difficulty.values()) {
            difficultyBox.getItems().add(difficulty.russian());
        }
        difficultyBox.getSelectionModel().selectFirst();

        HBox filters = new HBox(8, search, levelBox, categoryBox, difficultyBox);
        filters.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(search, javafx.scene.layout.Priority.ALWAYS);

        VBox results = new VBox(8);
        Label count = Ui.label("", "muted", "small");

        Runnable apply = () -> {
            String query = search.getText() == null ? "" : search.getText().strip().toLowerCase(Locale.ROOT);
            String levelText = levelBox.getValue();
            String category = categoryBox.getValue();
            String difficulty = difficultyBox.getValue();
            List<Problem> filtered = context.content().problemsByCategory().stream()
                    .filter(problem -> levelText == null || levelText.startsWith("Все")
                            || String.valueOf(problem.level()).equals(levelText))
                    .filter(problem -> category == null || category.startsWith("Все")
                            || problem.category().equals(category))
                    .filter(problem -> difficulty == null || difficulty.startsWith("Любая")
                            || problem.difficulty().russian().equals(difficulty))
                    .filter(problem -> query.isEmpty()
                            || (problem.title() + " " + problem.category() + " " + String.join(" ", problem.tags()))
                            .toLowerCase(Locale.ROOT).contains(query))
                    .toList();
            results.getChildren().clear();
            count.setText("Найдено задач: " + filtered.size());
            if (filtered.isEmpty()) {
                results.getChildren().add(Cards.emptyState("Ничего не найдено",
                        "Измените фильтры или строку поиска.", List.of(Ui.button("Сбросить", () -> {
                            search.clear();
                            levelBox.getSelectionModel().selectFirst();
                            categoryBox.getSelectionModel().selectFirst();
                            difficultyBox.getSelectionModel().selectFirst();
                        }))));
            } else {
                for (Problem problem : filtered) {
                    results.getChildren().add(Cards.problemCard(problem, context, navigator));
                }
            }
        };

        search.textProperty().addListener((observable, old, value) -> apply.run());
        levelBox.valueProperty().addListener((observable, old, value) -> apply.run());
        categoryBox.valueProperty().addListener((observable, old, value) -> apply.run());
        difficultyBox.valueProperty().addListener((observable, old, value) -> apply.run());
        apply.run();

        content.getChildren().addAll(filters, count, results);
        return content;
    }
}
