package org.example.interviewlab.progress;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.example.interviewlab.AppContext;
import org.example.interviewlab.content.ContentValidator;
import org.example.interviewlab.content.Problem;
import org.example.interviewlab.navigation.Navigator;
import org.example.interviewlab.navigation.Section;
import org.example.interviewlab.ui.Cards;
import org.example.interviewlab.ui.Dialogs;
import org.example.interviewlab.ui.Ui;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Analytics: XP, per-section mastery, achievements, interview history, storage and catalogue checks.
 */
public final class ProgressView {

    private final AppContext context;
    private final Navigator navigator;

    public ProgressView(AppContext context, Navigator navigator) {
        this.context = context;
        this.navigator = navigator;
    }

    public Node build() {
        VBox page = Ui.page();
        page.getChildren().addAll(header(), stats(), sections(), problemsByLevel(),
                achievements(), interviews(), storage());
        return Ui.scroll(page);
    }

    private Node header() {
        var gamification = context.progress().gamification();
        Label title = Ui.label(org.example.interviewlab.i18n.I18n.tr("section.progress"), "h1");
        Label subtitle = Ui.label("Локальная статистика подготовки. Всё хранится на диске и не "
                + "отправляется наружу.", "muted");
        var bar = Ui.progress(gamification.levelProgress());
        bar.getStyleClass().add("success");
        HBox meta = new HBox(8,
                Ui.chip("Уровень " + gamification.level() + " · " + gamification.levelTitle(), "accent"),
                Ui.chip(gamification.xp() + " XP"),
                Ui.chip("Серия: " + context.progress().state().streak + " дн.", "ok"),
                Ui.chip("Сегодня: " + context.progress().state().todayXp() + " XP"));
        meta.setAlignment(Pos.CENTER_LEFT);
        return new VBox(8, title, subtitle, meta, bar);
    }

    private Node stats() {
        var progress = context.progress();
        HBox row = new HBox(12,
                Cards.statCard(String.valueOf(progress.overallPercent()) + "%", "Общий прогресс",
                        "темы + задачи", "#4cc2ff"),
                Cards.statCard(String.valueOf(progress.state().completedTopics.size()), "Тем изучено",
                        "из " + context.content().topics().size(), "#4ad08a"),
                Cards.statCard(String.valueOf(progress.solvedProblemCount()), "Задач решено",
                        "из " + context.content().problems().size(), "#b18cff"),
                Cards.statCard(String.valueOf(progress.reviewDueCount()), "К повторению",
                        "Review Queue", "#f0b429"));
        row.getChildren().forEach(node -> HBox.setHgrow(node, javafx.scene.layout.Priority.ALWAYS));
        return row;
    }

    private Node sections() {
        VBox card = Ui.card();
        card.getChildren().add(Ui.label("Освоение по направлениям", "h2"));
        Map<String, Integer> progress = context.progress().sectionProgress();
        GridPane grid = new GridPane();
        grid.setHgap(24);
        grid.setVgap(8);
        int index = 0;
        for (Map.Entry<String, Integer> entry : progress.entrySet()) {
            Section section = Section.byId(entry.getKey());
            List<org.example.interviewlab.content.Topic> topics = context.content().topicsBySection(entry.getKey());
            long done = topics.stream().filter(topic ->
                    context.progress().state().completedTopics.contains(topic.id())).count();
            Label name = Ui.label(section.title(), "small");
            name.setMinWidth(190);
            var bar = Ui.progress(entry.getValue() / 100.0);
            bar.setPrefWidth(200);
            Label value = Ui.label(done + "/" + topics.size(), "muted", "small");
            value.setMinWidth(50);
            HBox row = new HBox(10, name, bar, value);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setStyle("-fx-cursor: hand;");
            row.setOnMouseClicked(event -> navigator.navigate(section.id()));
            grid.add(row, index % 2, index / 2);
            index++;
        }
        card.getChildren().add(grid);
        return card;
    }

    private Node problemsByLevel() {
        VBox card = Ui.card();
        card.getChildren().add(Ui.label("Задачи по уровням", "h2"));
        for (int level = 1; level <= 5; level++) {
            List<Problem> problems = context.content().problemsByLevel(level);
            if (problems.isEmpty()) {
                continue;
            }
            long solved = problems.stream()
                    .filter(problem -> {
                        ProblemProgress progress = context.progress().state().problems.get(problem.id());
                        return progress != null && progress.solved;
                    }).count();
            HBox row = new HBox(10,
                    Ui.levelBadge(level),
                    Ui.label("Level " + level, "small"),
                    Ui.hSpacer(),
                    Ui.label(solved + " / " + problems.size(), "muted", "small"));
            row.setAlignment(Pos.CENTER_LEFT);
            card.getChildren().add(row);
        }
        return card;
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
            Label chip = Ui.chip(achievement.icon() + " " + achievement.title(), has ? "accent" : "");
            chip.setOpacity(has ? 1 : 0.4);
            chip.setTooltip(new javafx.scene.control.Tooltip(achievement.description()));
            flow.getChildren().add(chip);
        }
        card.getChildren().add(flow);
        return card;
    }

    private Node interviews() {
        VBox card = Ui.card();
        card.getChildren().add(new HBox(8, Ui.label("История интервью", "h2"), Ui.hSpacer(),
                Ui.ghost("Пройти новое →", () -> navigator.navigate("interviews"))));
        List<InterviewRecord> records = context.progress().state().interviews.stream()
                .sorted(Comparator.comparing((InterviewRecord record) -> record.date).reversed())
                .toList();
        if (records.isEmpty()) {
            card.getChildren().add(Ui.label("Интервью ещё не проходили.", "muted", "small"));
            return card;
        }
        for (InterviewRecord record : records) {
            HBox row = new HBox(10,
                    Ui.chip(record.score + "/100", record.score >= 70 ? "ok" : "warn"),
                    Ui.label(record.mode, "small"),
                    Ui.hSpacer(),
                    Ui.label(record.date, "muted", "small"));
            row.setAlignment(Pos.CENTER_LEFT);
            card.getChildren().add(row);
            if (!record.weaknesses.isEmpty()) {
                Label weak = Ui.label("Слабые места: " + String.join(", ", record.weaknesses), "muted", "small");
                weak.setWrapText(true);
                card.getChildren().add(weak);
            }
        }
        return card;
    }

    private Node storage() {
        VBox card = Ui.card();
        Label path = Ui.label(context.progress().store().file().toAbsolutePath().toString(), "mono", "small");
        path.setWrapText(true);
        Button validate = Ui.button("Проверить каталог контента", () -> {
            ContentValidator validator = new ContentValidator(context.content());
            List<String> errors = validator.validate();
            if (errors.isEmpty()) {
                Dialogs.info("Каталог корректен",
                        "Все темы, задачи и ссылки прошли структурную проверку.\n"
                                + "Тем: " + context.content().topics().size()
                                + ", задач: " + context.content().problems().size());
            } else {
                Dialogs.longText("Ошибки каталога", "Найдено ошибок: " + errors.size(),
                        String.join("\n", errors));
            }
        });
        Button reset = Ui.button("Сбросить прогресс", () -> {
            if (Dialogs.confirm("Сбросить прогресс?",
                    "Будут удалены XP, достижения, история задач и интервью. Каталог контента не изменится.")) {
                context.progress().store().replace(new ProgressState());
                navigator.refresh();
            }
        });
        Button export = Ui.button("Экспорт прогресса…", this::exportProgress);
        Button importButton = Ui.button("Импорт прогресса…", this::importProgress);
        HBox actions = new HBox(8, validate, export, importButton, reset);
        card.getChildren().addAll(Ui.label("Данные и диагностика", "h2"),
                Ui.label("Файл прогресса:", "muted", "small"), path, actions,
                Ui.label("Прогресс сохраняется атомарно: временный файл + переименование. "
                                + "Экспорт — копия JSON, импорт заменяет текущее состояние после подтверждения.",
                        "muted", "small"));
        return card;
    }

    private void exportProgress() {
        javafx.stage.FileChooser chooser = new javafx.stage.FileChooser();
        chooser.setTitle("Экспорт прогресса");
        chooser.setInitialFileName("java-interview-lab-progress.json");
        chooser.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter("JSON", "*.json"));
        java.io.File target = chooser.showSaveDialog(window());
        if (target == null) {
            return;
        }
        try {
            context.progress().store().save();
            java.nio.file.Files.copy(context.progress().store().file(), target.toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            Dialogs.info("Экспорт завершён", "Прогресс сохранён в:\n" + target.getAbsolutePath());
        } catch (Exception e) {
            Dialogs.error("Не удалось экспортировать прогресс", e.getMessage());
        }
    }

    private void importProgress() {
        javafx.stage.FileChooser chooser = new javafx.stage.FileChooser();
        chooser.setTitle("Импорт прогресса");
        chooser.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter("JSON", "*.json"));
        java.io.File source = chooser.showOpenDialog(window());
        if (source == null) {
            return;
        }
        try {
            var mapper = org.example.interviewlab.content.ContentRepository.mapper();
            ProgressState imported = mapper.readValue(source, ProgressState.class);
            if (imported == null) {
                Dialogs.error("Импорт не удался", "Файл не содержит состояния прогресса.");
                return;
            }
            if (!Dialogs.confirm("Заменить прогресс?",
                    "Текущие XP (" + context.progress().gamification().xp() + "), достижения и история "
                            + "будут заменены данными из файла. Это действие необратимо.")) {
                return;
            }
            context.progress().store().replace(imported);
            navigator.refresh();
            Dialogs.info("Импорт завершён", "Загружено XP: " + imported.xp
                    + ", тем: " + imported.completedTopics.size() + ".");
        } catch (Exception e) {
            Dialogs.error("Не удалось импортировать прогресс",
                    "Ожидался JSON, экспортированный этой платформой.\n" + e.getMessage());
        }
    }

    private javafx.stage.Window window() {
        return javafx.stage.Window.getWindows().stream()
                .filter(javafx.stage.Window::isShowing)
                .filter(window -> window instanceof javafx.stage.Stage)
                .findFirst().orElse(null);
    }
}
