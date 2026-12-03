package org.example.interviewlab.dashboard;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.example.interviewlab.AppContext;
import org.example.interviewlab.content.Problem;
import org.example.interviewlab.content.Topic;
import org.example.interviewlab.navigation.Navigator;
import org.example.interviewlab.navigation.Section;
import org.example.interviewlab.progress.Achievement;
import org.example.interviewlab.progress.InterviewRecord;
import org.example.interviewlab.progress.ProblemProgress;
import org.example.interviewlab.progress.ReviewState;
import org.example.interviewlab.ui.Cards;
import org.example.interviewlab.ui.Ui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Start screen: level, progress, next action, weak spots, repetition and achievements.
 */
public final class DashboardView {

    private final AppContext context;
    private final Navigator navigator;

    public DashboardView(AppContext context, Navigator navigator) {
        this.context = context;
        this.navigator = navigator;
    }

    public Node build() {
        VBox page = Ui.page();
        page.getChildren().addAll(
                hero(),
                stats(),
                nextStep(),
                directions(),
                weakAndReview(),
                achievements(),
                interviews());
        return Ui.scroll(page);
    }

    private Node hero() {
        var progress = context.progress();
        var gamification = progress.gamification();
        int level = gamification.level();

        Label levelTitle = Ui.label("Уровень " + level + " — " + gamification.levelTitle(), "h1");
        Label levelHint = Ui.label(
                "XP " + gamification.xp() + " · до следующего уровня "
                        + Math.max(0, gamification.nextLevelFloor() - gamification.xp()) + " XP",
                "muted", "small");
        var bar = Ui.progress(gamification.levelProgress());
        bar.getStyleClass().add("success");

        Label streak = Ui.chip("Серия: " + progress.state().streak + " дн.", "accent");
        Label today = Ui.chip("Сегодня: " + progress.state().todayXp() + " XP");
        Label overall = Ui.chip("Общий прогресс: " + progress.overallPercent() + "%", "ok");
        HBox chips = new HBox(8, streak, today, overall);
        chips.setAlignment(Pos.CENTER_LEFT);

        VBox left = new VBox(6, levelTitle, levelHint, bar, chips);
        left.setPrefWidth(460);
        left.setMinWidth(0);

        Problem continueProblem = lastTouchedProblem();
        VBox continueCard = Ui.card();
        continueCard.setMinWidth(230);
        if (continueProblem != null) {
            continueCard.getChildren().addAll(
                    Ui.label("Продолжить", "stat-label"),
                    Ui.label(continueProblem.title(), "card-title"),
                    Ui.label(continueProblem.category() + " · " + continueProblem.difficulty().russian(),
                            "muted", "small"),
                    Ui.primary("Открыть задачу →",
                            () -> navigator.navigate(Navigator.problem(continueProblem.id()))));
        } else {
            continueCard.getChildren().addAll(
                    Ui.label("Начать подготовку", "stat-label"),
                    Ui.label("Первая задача", "card-title"),
                    Ui.label("Начните с задачи уровня Foundation — платформа подстроит рекомендации.",
                            "muted", "small"),
                    Ui.primary("К задачам →", () -> navigator.navigate("algorithms")));
        }

        HBox hero = new HBox(22, left, Ui.hSpacer(), continueCard);
        hero.setAlignment(Pos.CENTER_LEFT);
        hero.getStyleClass().add("hero");
        return hero;
    }

    private Problem lastTouchedProblem() {
        Map<String, ProblemProgress> problems = context.progress().state().problems;
        String lastId = problems.entrySet().stream()
                .max(Comparator.comparingLong(entry -> entry.getValue().lastAttemptEpochMs))
                .map(Map.Entry::getKey)
                .orElse(null);
        if (lastId != null) {
            return context.content().problem(lastId).orElse(null);
        }
        return context.progress().recommendedProblem().orElse(null);
    }

    private Node stats() {
        var progress = context.progress();
        HBox row = new HBox(12);
        row.getChildren().addAll(
                Cards.statCard(String.valueOf(progress.state().completedTopics.size()),
                        "Тем изучено", "из " + context.content().topics().size(), null),
                Cards.statCard(String.valueOf(progress.solvedProblemCount()),
                        "Задач решено", "из " + context.content().problems().size(), "#4ad08a"),
                Cards.statCard(String.valueOf(progress.state().interviews.size()),
                        "Интервью", "лучший: " + bestInterviewScore(), "#b18cff"),
                Cards.statCard(String.valueOf(progress.reviewDueCount()),
                        "К повторению", "Review Queue", "#f0b429"));
        for (Node node : row.getChildren()) {
            HBox.setHgrow(node, javafx.scene.layout.Priority.ALWAYS);
        }
        return row;
    }

    private String bestInterviewScore() {
        return context.progress().state().interviews.stream()
                .mapToInt(record -> record.score).max().stream()
                .mapToObj(value -> value + "/100").findFirst().orElse("—");
    }

    private Node nextStep() {
        VBox left = new VBox(10);
        left.getChildren().add(Ui.label("Следующий шаг", "h2"));

        Problem recommended = context.progress().recommendedProblem().orElse(null);
        if (recommended != null) {
            left.getChildren().add(Cards.problemCard(recommended, context, navigator));
        } else {
            left.getChildren().add(Cards.emptyState("Все задачи решены",
                    "Каталог пройден. Проверьте Review Queue или пройдите mock interview.",
                    List.of(Ui.button("К интервью →", () -> navigator.navigate("interviews")))));
        }

        List<Topic> nextTopics = context.progress().nextTopics().stream().limit(2).toList();
        if (!nextTopics.isEmpty()) {
            left.getChildren().add(Ui.label("Рекомендуемые темы", "h3"));
            for (Topic topic : nextTopics) {
                left.getChildren().add(Cards.topicCard(topic, context, navigator));
            }
        }
        HBox.setHgrow(left, javafx.scene.layout.Priority.ALWAYS);

        VBox right = new VBox(10);
        right.getChildren().add(Ui.label("Быстрые действия", "h2"));
        right.getChildren().addAll(
                actionButton("Алгоритмическая лаборатория", "Визуализаторы и задачи", "algorithms"),
                actionButton("SQL Playground", "Запросы, планы, транзакции", "databases"),
                actionButton("Mock Interview", "Таймер, оценка, разбор", "interviews"),
                actionButton("Review Queue", "Повторение слабых тем", "review"),
                actionButton("Learning Path", "Карта зависимостей", "path"));
        right.setPrefWidth(300);

        HBox row = new HBox(16, left, right);
        row.setAlignment(Pos.TOP_LEFT);
        return row;
    }

    private Node actionButton(String title, String subtitle, String route) {
        VBox card = new VBox(2, Ui.label(title, "card-title"), Ui.label(subtitle, "muted", "small"));
        card.getStyleClass().add("card-flat");
        card.setStyle("-fx-cursor: hand;");
        card.setOnMouseClicked(event -> navigator.navigate(route));
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private Node directions() {
        VBox card = Ui.card();
        card.getChildren().add(Ui.label("Прогресс по направлениям", "h2"));
        Map<String, Integer> progress = context.progress().sectionProgress();
        GridPane grid = new GridPane();
        grid.setHgap(26);
        grid.setVgap(8);
        int index = 0;
        for (Map.Entry<String, Integer> entry : progress.entrySet()) {
            String sectionId = entry.getKey();
            Section section = Section.byId(sectionId);
            int count = context.content().topicsBySection(sectionId).size();
            Label name = Ui.label(section.title(), "small");
            name.setMinWidth(140);
            var bar = Ui.progress(entry.getValue() / 100.0);
            bar.setPrefWidth(130);
            bar.setMinWidth(80);
            Label value = Ui.label(entry.getValue() + "%", "muted", "small");
            value.setMinWidth(40);
            Label meta = Ui.label(count + " тем", "muted", "small");
            HBox row = new HBox(10, name, bar, value, meta);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setStyle("-fx-cursor: hand;");
            row.setOnMouseClicked(event -> navigator.navigate(sectionId));
            grid.add(row, index % 2, index / 2);
            index++;
        }
        card.getChildren().add(grid);
        return card;
    }

    private Node weakAndReview() {
        VBox weak = new VBox(10);
        weak.getChildren().add(Ui.label("Слабые темы", "h2"));
        List<Problem> weakProblems = context.progress().weakProblems();
        if (weakProblems.isEmpty()) {
            weak.getChildren().add(Cards.emptyState("Явных слабых мест нет",
                    "Здесь появятся задачи, где были неудачные попытки. Ошибки — часть обучения: "
                            + "они формируют очередь повторения.",
                    List.of(Ui.button("Открыть Review Queue", () -> navigator.navigate("review")))));
        } else {
            for (Problem problem : weakProblems.stream().limit(4).toList()) {
                ProblemProgress progress = context.progress().state().problems.get(problem.id());
                HBox row = new HBox(8,
                        Ui.levelBadge(problem.level()),
                        Ui.label(problem.title(), "card-title"),
                        Ui.hSpacer(),
                        Ui.chip("попыток: " + (progress == null ? 0 : progress.attempts), "warn"));
                row.setAlignment(Pos.CENTER_LEFT);
                row.setStyle("-fx-cursor: hand;");
                row.setOnMouseClicked(event -> navigator.navigate(Navigator.problem(problem.id())));
                weak.getChildren().add(row);
            }
        }
        HBox.setHgrow(weak, javafx.scene.layout.Priority.ALWAYS);

        VBox review = new VBox(10);
        review.getChildren().add(Ui.label("К повторению", "h2"));
        List<ReviewState> due = context.progress().dueReviews();
        if (due.isEmpty()) {
            review.getChildren().add(Cards.emptyState("Очередь пуста",
                    "Повторение появится после решения задач и изучения тем.",
                    List.of(Ui.button("Учить темы", () -> navigator.navigate("path")))));
        } else {
            for (ReviewState item : due.stream().limit(4).toList()) {
                String title = context.content().problem(item.itemId)
                        .map(Problem::title)
                        .or(() -> context.content().topic(item.itemId).map(Topic::title))
                        .orElse(item.itemId);
                HBox row = new HBox(8, Ui.label(title, "small"), Ui.hSpacer(),
                        Ui.chip(item.intervalDays + " дн", "warn"));
                row.setAlignment(Pos.CENTER_LEFT);
                row.setStyle("-fx-cursor: hand;");
                row.setOnMouseClicked(event -> navigator.navigate("review"));
                review.getChildren().add(row);
            }
            review.getChildren().add(Ui.ghost("Вся очередь →", () -> navigator.navigate("review")));
        }
        review.setPrefWidth(300);

        return new HBox(16, weak, review);
    }

    private Node achievements() {
        VBox card = Ui.card();
        List<Achievement> all = context.progress().gamification().all();
        long unlocked = all.stream().filter(a -> context.progress().gamification().isUnlocked(a.code())).count();
        card.getChildren().add(new HBox(8, Ui.label("Достижения", "h2"), Ui.hSpacer(),
                Ui.label(unlocked + " / " + all.size(), "muted", "small")));

        FlowPane flow = new FlowPane(8, 8);
        for (Achievement achievement : all) {
            boolean has = context.progress().gamification().isUnlocked(achievement.code());
            Label chip = Ui.chip(achievement.icon() + "  " + achievement.title(), has ? "accent" : "");
            chip.setOpacity(has ? 1 : 0.45);
            chip.setTooltip(new javafx.scene.control.Tooltip(
                    achievement.description() + (has ? "\n\nПолучено" : "\n\nЕщё не получено")));
            flow.getChildren().add(chip);
        }
        card.getChildren().add(flow);
        return card;
    }

    private Node interviews() {
        VBox card = Ui.card();
        HBox header = new HBox(8, Ui.label("Тренировочные интервью", "h2"), Ui.hSpacer(),
                Ui.ghost("Все интервью →", () -> navigator.navigate("interviews")));
        header.setAlignment(Pos.CENTER_LEFT);
        card.getChildren().add(header);
        List<InterviewRecord> records = new ArrayList<>(context.progress().state().interviews);
        if (records.isEmpty()) {
            card.getChildren().add(Cards.emptyState("Интервью ещё не проходили",
                    "Mock interview покажет слабые места и даст объяснимую оценку по компетенциям.",
                    List.of(Ui.primary("Пройти интервью →", () -> navigator.navigate("interviews")))));
        } else {
            records.sort(Comparator.comparing((InterviewRecord record) -> record.date).reversed());
            for (InterviewRecord record : records.subList(0, Math.min(3, records.size()))) {
                HBox row = new HBox(10,
                        Ui.chip(record.score + "/100", record.score >= 70 ? "ok" : "warn"),
                        Ui.label(record.mode, "small"),
                        Ui.hSpacer(),
                        Ui.label(record.date, "muted", "small"));
                row.setAlignment(Pos.CENTER_LEFT);
                card.getChildren().add(row);
            }
        }
        return card;
    }
}
