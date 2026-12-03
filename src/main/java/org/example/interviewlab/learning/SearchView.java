package org.example.interviewlab.learning;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.example.interviewlab.AppContext;
import org.example.interviewlab.content.ContentRepository;
import org.example.interviewlab.navigation.Navigator;
import org.example.interviewlab.ui.Cards;
import org.example.interviewlab.ui.Ui;

import java.util.List;

/**
 * Search results across topics, problems, design tasks and incidents.
 */
public final class SearchView {

    private final String query;
    private final AppContext context;
    private final Navigator navigator;

    public SearchView(String query, AppContext context, Navigator navigator) {
        this.query = query;
        this.context = context;
        this.navigator = navigator;
    }

    private static String kindTitle(String kind) {
        return switch (kind) {
            case "topic" -> "Темы";
            case "problem" -> "Задачи";
            case "design" -> "System Design";
            case "incident" -> "Инциденты";
            default -> kind;
        };
    }

    private static String routeFor(ContentRepository.SearchHit hit) {
        return switch (hit.kind()) {
            case "topic" -> Navigator.topic(hit.id());
            case "problem" -> Navigator.problem(hit.id());
            case "design" -> "design/" + hit.id();
            case "incident" -> "incidents/" + hit.id();
            default -> "dashboard";
        };
    }

    public Node build() {
        VBox page = Ui.page();
        page.getChildren().add(Ui.label("Поиск: " + query, "h1"));

        List<ContentRepository.SearchHit> hits = context.content().search(query);
        page.getChildren().add(Ui.label("Найдено: " + hits.size(), "muted", "small"));

        if (hits.isEmpty()) {
            page.getChildren().add(Cards.emptyState("Ничего не найдено",
                    "Попробуйте другой запрос: например, «happens-before», «HashMap» или «Kafka».",
                    List.of(Ui.button("Открыть каталог задач", () -> navigator.navigate("algorithms")))));
            return Ui.scroll(page);
        }

        VBox results = new VBox(8);
        String lastKind = "";
        for (ContentRepository.SearchHit hit : hits) {
            if (!hit.kind().equals(lastKind)) {
                lastKind = hit.kind();
                results.getChildren().add(Ui.label(kindTitle(lastKind), "h3"));
            }
            HBox row = new HBox(10,
                    Ui.label(hit.title(), "card-title"),
                    Ui.hSpacer(),
                    Ui.label(hit.subtitle(), "muted", "small"));
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("card-flat");
            row.setStyle("-fx-cursor: hand;");
            row.setOnMouseClicked(event -> navigator.navigate(routeFor(hit)));
            results.getChildren().add(row);
        }
        page.getChildren().add(results);
        return Ui.scroll(page);
    }
}
