package org.example.interviewlab.progress;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.example.interviewlab.AppContext;
import org.example.interviewlab.content.Problem;
import org.example.interviewlab.content.Topic;
import org.example.interviewlab.navigation.Navigator;
import org.example.interviewlab.ui.Cards;
import org.example.interviewlab.ui.Ui;

import java.util.List;

/**
 * Spaced-repetition queue with explicit, explainable grading.
 */
public final class ReviewView {

    private final AppContext context;
    private final Navigator navigator;

    public ReviewView(AppContext context, Navigator navigator) {
        this.context = context;
        this.navigator = navigator;
    }

    public Node build() {
        VBox page = Ui.page();
        page.getChildren().addAll(header(), queue(), upcoming(), explanation());
        return Ui.scroll(page);
    }

    private Node header() {
        int due = context.progress().reviewDueCount();
        Label title = Ui.label(org.example.interviewlab.i18n.I18n.tr("section.review"), "h1");
        Label subtitle = Ui.label("Интервальное повторение: слабые и давно не решанные задачи возвращаются. "
                + "Оценка «Помню» увеличивает интервал, «Забыл» — сбрасывает его.", "muted");
        subtitle.setWrapText(true);
        subtitle.setMaxWidth(900);
        HBox chips = new HBox(8,
                Ui.chip("К повторению: " + due, due > 0 ? "warn" : "ok"),
                Ui.chip("Всего в очереди: " + context.progress().state().review.size()));
        chips.setAlignment(Pos.CENTER_LEFT);
        return new VBox(8, title, subtitle, chips);
    }

    private Node queue() {
        List<ReviewState> due = context.progress().dueReviews();
        VBox card = Ui.card();
        card.getChildren().add(Ui.label("Сейчас к повторению", "h2"));
        if (due.isEmpty()) {
            card.getChildren().add(Cards.emptyState("Очередь пуста",
                    "Решите задачу с ошибками или вернитесь к теме позже — она появится здесь по расписанию.",
                    List.of(Ui.button("К задачам", () -> navigator.navigate("algorithms")),
                            Ui.button("К темам", () -> navigator.navigate("path")))));
            return card;
        }
        for (ReviewState item : due) {
            card.getChildren().add(itemCard(item));
        }
        return card;
    }

    private Node itemCard(ReviewState item) {
        String title = context.content().problem(item.itemId)
                .map(Problem::title)
                .or(() -> context.content().topic(item.itemId).map(Topic::title))
                .orElse(item.itemId);
        Label name = Ui.label(title, "card-title");
        Label meta = Ui.label(context.progress().review().describe(item)
                + " · интервал " + item.intervalDays + " дн.", "muted", "small");

        var open = Ui.ghost("Открыть →", () -> {
            if (context.content().problem(item.itemId).isPresent()) {
                navigator.navigate(Navigator.problem(item.itemId));
            } else {
                navigator.navigate(Navigator.topic(item.itemId));
            }
        });
        HBox actions = new HBox(8,
                Ui.button("Помню", () -> grade(item, 5)),
                Ui.button("Трудно", () -> grade(item, 3)),
                Ui.button("Забыл", () -> grade(item, 1)),
                open);
        actions.setAlignment(Pos.CENTER_LEFT);

        VBox box = new VBox(4, name, meta, actions);
        box.getStyleClass().add("card-flat");
        return box;
    }

    private void grade(ReviewState item, int quality) {
        context.progress().review().completeReview(item.itemId, quality);
        context.progress().store().save();
        navigator.refresh();
    }

    private Node upcoming() {
        long now = System.currentTimeMillis();
        long horizon = now + 7L * 24 * 60 * 60 * 1000;
        List<ReviewState> upcoming = context.progress().state().review.values().stream()
                .filter(item -> item.dueEpochMs > now && item.dueEpochMs <= horizon)
                .sorted(java.util.Comparator.comparingLong(item -> item.dueEpochMs))
                .limit(10)
                .toList();
        VBox card = Ui.card();
        card.getChildren().add(Ui.label("В ближайшие 7 дней", "h2"));
        if (upcoming.isEmpty()) {
            card.getChildren().add(Ui.label("Плановых повторений пока нет — очередь формируется "
                    + "после решения задач.", "muted", "small"));
            return card;
        }
        java.time.format.DateTimeFormatter formatter =
                java.time.format.DateTimeFormatter.ofPattern("dd.MM HH:mm");
        for (ReviewState item : upcoming) {
            String title = context.content().problem(item.itemId)
                    .map(Problem::title)
                    .or(() -> context.content().topic(item.itemId).map(Topic::title))
                    .orElse(item.itemId);
            String when = java.time.Instant.ofEpochMilli(item.dueEpochMs)
                    .atZone(java.time.ZoneId.systemDefault()).format(formatter);
            HBox row = new HBox(8, Ui.label(title, "small"), Ui.hSpacer(),
                    Ui.chip(when, "accent"));
            row.setAlignment(Pos.CENTER_LEFT);
            card.getChildren().add(row);
        }
        return card;
    }

    private Node explanation() {
        VBox card = Ui.card();
        card.getChildren().addAll(
                Ui.label("Как работает расписание", "h2"),
                new org.example.interviewlab.ui.MarkdownView("""
                        - Успех: интервал растёт (1 → 3 → ~8 → ... дней, максимум 120).
                        - «Трудно» (качество 3) даёт минимальный рост, «Забыл» сбрасывает интервал и увеличивает lapses.
                        - Неудачная попытка в задаче ставит повтор через 10 минут — ошибка не наказывает, а планирует возврат.
                        - Это упрощённая модель SM-2: цель — не имитировать память точно, а не давать материалу исчезнуть.
                        """));
        return card;
    }
}
