package org.example.interviewlab.interviews;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextArea;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import org.example.interviewlab.AppContext;
import org.example.interviewlab.content.Problem;
import org.example.interviewlab.learning.ProblemWorkspace;
import org.example.interviewlab.navigation.Navigator;
import org.example.interviewlab.progress.InterviewRecord;
import org.example.interviewlab.runner.RunResult;
import org.example.interviewlab.ui.MarkdownView;
import org.example.interviewlab.ui.Ui;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Mock interview: setup, timed session with theory/design/coding rounds, and a scored debrief.
 */
public final class InterviewsView {

    private final AppContext context;
    private final Navigator navigator;
    private final InterviewService service;
    private final BorderPane root = new BorderPane();
    private final Map<String, InterviewService.Answer> answers = new LinkedHashMap<>();
    private final Map<String, String> texts = new LinkedHashMap<>();
    private final Map<String, int[]> testResults = new LinkedHashMap<>();
    private final Map<String, Boolean> revealed = new LinkedHashMap<>();
    private InterviewService.Session session;
    private int index;
    private long startedAt;
    private int remainingSeconds;
    private Timeline timer;
    private Label timerLabel = new Label();
    private TextArea answerArea;
    private TextArea codeArea;
    private ProgressIndicator busy = new ProgressIndicator();
    private Label codeStatus = new Label();
    private InterviewService.Result result;

    public InterviewsView(AppContext context, Navigator navigator) {
        this.context = context;
        this.navigator = navigator;
        this.service = new InterviewService(context.content());
    }

    private static String format(int seconds) {
        int safe = Math.max(0, seconds);
        return String.format("%02d:%02d", safe / 60, safe % 60);
    }

    // ------------------------------------------------------------------ setup

    private static String firstLine(String text) {
        String first = text == null ? "" : text.lines().findFirst().orElse("");
        return first.length() > 120 ? first.substring(0, 120) + "…" : first;
    }

    private static String verdict(int score) {
        if (score >= 85) {
            return "Уровень уверенного Senior: решение и объяснение согласованы.";
        }
        if (score >= 70) {
            return "Senior-уровень близко: есть пробелы в отдельных компетенциях.";
        }
        if (score >= 50) {
            return "Strong Middle: база есть, глубина и аргументация требуют работы.";
        }
        return "Нужна систематическая подготовка: начните с Foundation и Review Queue.";
    }

    // ------------------------------------------------------------------ session

    public Node build() {
        showSetup();
        return root;
    }

    private void showSetup() {
        stopTimer();
        BorderPane pane = new BorderPane();
        Label title = Ui.label(org.example.interviewlab.i18n.I18n.tr("section.interviews"), "h1");
        Label subtitle = Ui.label("Смешанное интервью уровня Senior: теория, проектирование и живой код "
                + "с прогоном тестов. Оценка объяснимая: видно, какие компетенции просели и что повторить.", "muted");
        subtitle.setWrapText(true);
        subtitle.setMaxWidth(900);

        ComboBox<InterviewService.Mode> mode = new ComboBox<>();
        mode.getItems().setAll(InterviewService.Mode.values());
        mode.getSelectionModel().select(InterviewService.Mode.MIXED);
        ComboBox<Integer> level = new ComboBox<>();
        level.getItems().setAll(2, 3, 4, 5);
        level.getSelectionModel().select(Integer.valueOf(3));
        ComboBox<Integer> duration = new ComboBox<>();
        duration.getItems().setAll(30, 45, 60);
        duration.getSelectionModel().select(Integer.valueOf(45));

        VBox card = Ui.card(
                Ui.label("Параметры интервью", "h2"),
                new HBox(10, Ui.label("Режим", "small"), mode),
                new HBox(10, Ui.label("Уровень", "small"), level),
                new HBox(10, Ui.label("Длительность, мин", "small"), duration),
                Ui.primary("Начать интервью", () -> start(mode.getValue(), level.getValue(), duration.getValue())));

        VBox rules = Ui.card(
                Ui.label("Что будет", "h2"),
                new MarkdownView("""
                        - 5 теоретических вопросов уровня Senior с оценкой по ключевым понятиям.
                        - Один блок System Design: требования, оценки, отказы и компромиссы.
                        - Одна алгоритмическая задача с реальным запуском тестов в изолированном процессе.
                        - Таймер, отсутствие подсказок, разбор сильных и слабых мест в конце.
                        """));

        VBox center = new VBox(14, title, subtitle, card, rules);
        center.setPadding(new Insets(20));
        center.setMaxWidth(880);
        pane.setCenter(center);
        root.setCenter(pane);
        root.setTop(null);
        root.setBottom(null);
    }

    private void start(InterviewService.Mode mode, int level, int minutes) {
        session = service.build(mode, level, minutes);
        answers.clear();
        texts.clear();
        testResults.clear();
        revealed.clear();
        index = 0;
        startedAt = System.currentTimeMillis();
        remainingSeconds = minutes * 60;
        startTimer();
        renderSession();
    }

    private void startTimer() {
        stopTimer();
        timer = new Timeline(new KeyFrame(Duration.seconds(1), event -> {
            remainingSeconds--;
            timerLabel.setText("⏱ " + format(remainingSeconds));
            if (remainingSeconds <= 0) {
                finish();
            }
        }));
        timer.setCycleCount(Timeline.INDEFINITE);
        timer.play();
    }

    private void stopTimer() {
        if (timer != null) {
            timer.stop();
            timer = null;
        }
    }

    private void renderSession() {
        if (session.items().isEmpty()) {
            showSetup();
            return;
        }
        InterviewService.Item item = session.items().get(index);

        Label title = Ui.label(session.mode(), "page-title");
        timerLabel.getStyleClass().setAll("mono", "card-title");
        timerLabel.setText("⏱ " + format(remainingSeconds));
        HBox header = new HBox(12, title, Ui.hSpacer(), timerLabel,
                Ui.label((index + 1) + " / " + session.items().size(), "muted", "small"),
                Ui.ghost("Прервать", this::showSetup));
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(12, 18, 8, 18));
        root.setTop(header);

        VBox center = new VBox(12);
        center.setPadding(new Insets(8, 18, 8, 8));

        HBox meta = new HBox(8, Ui.chip(item.kind().name(), "accent"),
                Ui.chip(item.category()), Ui.label("Уровень " + session.level(), "muted", "small"));
        meta.setAlignment(Pos.CENTER_LEFT);

        VBox question = new VBox(8, meta, new MarkdownView(item.prompt()));
        question.getStyleClass().add("card");

        VBox answerBox = new VBox(8);
        if (item.kind() == InterviewService.Kind.CODE) {
            answerBox.getChildren().add(codeEditor(item));
        } else {
            answerArea = new TextArea(texts.getOrDefault(item.id(), ""));
            answerArea.setWrapText(true);
            answerArea.setPrefRowCount(11);
            answerArea.getStyleClass().add("mono");
            answerBox.getChildren().addAll(Ui.label("Ваш ответ", "h3"), answerArea);
        }

        boolean shown = Boolean.TRUE.equals(revealed.get(item.id()));
        VBox referenceBox = new VBox(6);
        if (shown) {
            HBox referenceHeader = new HBox(8, Ui.label("Эталонный ответ", "h3"), Ui.hSpacer(),
                    Ui.copyButton(item::reference));
            referenceHeader.setAlignment(Pos.CENTER_LEFT);
            referenceBox.getChildren().addAll(referenceHeader,
                    new MarkdownView(item.reference()));
            referenceBox.getStyleClass().add("card");
        }

        HBox actions = new HBox(8,
                Ui.button("← Назад", () -> move(-1)),
                Ui.button("Далее →", () -> move(1)),
                Ui.hSpacer(),
                shown ? new Label() : Ui.ghost("Показать эталон", () -> {
                    saveCurrentText();
                    revealed.put(item.id(), true);
                    renderSession();
                }),
                Ui.primary("Завершить интервью", this::finish));
        actions.setAlignment(Pos.CENTER_LEFT);

        center.getChildren().addAll(question, answerBox, referenceBox, actions);
        root.setCenter(new javafx.scene.control.ScrollPane(center));

        VBox sidebar = new VBox(6);
        sidebar.setPadding(new Insets(8, 12, 8, 18));
        sidebar.setPrefWidth(250);
        sidebar.getChildren().add(Ui.label("Вопросы", "h3"));
        for (int i = 0; i < session.items().size(); i++) {
            InterviewService.Item entry = session.items().get(i);
            InterviewService.Answer answer = answers.get(entry.id());
            String text = entry.kind().name() + " · " + entry.category();
            HBox row = new HBox(6, Ui.label((i + 1) + ".", "muted", "small"),
                    Ui.label(text, "small"));
            row.setAlignment(Pos.CENTER_LEFT);
            boolean answered = answer != null && (entry.kind() == InterviewService.Kind.CODE
                    ? answer.testsTotal() > 0
                    : answer.text() != null && !answer.text().isBlank());
            if (answered) {
                row.getChildren().add(Ui.chip("✓", "ok"));
            }
            row.setStyle("-fx-cursor: hand;");
            final int target = i;
            row.setOnMouseClicked(event -> {
                saveCurrentText();
                index = target;
                renderSession();
            });
            sidebar.getChildren().add(row);
        }
        root.setLeft(new javafx.scene.control.ScrollPane(sidebar));
    }

    private Node codeEditor(InterviewService.Item item) {
        Problem problem = item.problem();
        VBox box = new VBox(8);
        if (problem == null) {
            box.getChildren().add(Ui.label("Задача недоступна.", "muted"));
            return box;
        }
        Label statement = Ui.label(problem.statement().description(), "muted", "small");
        statement.setWrapText(true);
        codeArea = new TextArea(texts.getOrDefault(item.id(), ProblemWorkspace.template(problem)));
        codeArea.getStyleClass().add("mono");
        codeArea.setPrefRowCount(16);

        busy.setVisible(false);
        busy.setPrefSize(18, 18);
        codeStatus.getStyleClass().add("muted");
        int[] previous = testResults.get(item.id());
        if (previous != null) {
            codeStatus.setText("Тесты: " + previous[0] + "/" + previous[1]);
        }
        var run = Ui.primary("▶ Проверить тесты", () -> runCode(item));
        HBox actions = new HBox(8, run, busy, codeStatus);
        actions.setAlignment(Pos.CENTER_LEFT);
        Label executionNote = Ui.label("Выполнение: " + context.runner().executionModeLabel() + ".",
                context.runner().sandboxActive() ? "muted" : "warn-text", "small");
        executionNote.setWrapText(true);
        box.getChildren().addAll(statement, codeArea, actions, executionNote);
        return box;
    }

    private void runCode(InterviewService.Item item) {
        if (codeArea == null || item.problem() == null) {
            return;
        }
        String source = codeArea.getText();
        texts.put(item.id(), source);
        codeStatus.setText("Компиляция и запуск…");
        busy.setVisible(true);
        Task<RunResult> task = new Task<>() {
            @Override
            protected RunResult call() {
                return context.runner().run(item.problem(), source);
            }
        };
        task.setOnSucceeded(event -> {
            busy.setVisible(false);
            RunResult outcome = task.getValue();
            int passed = outcome.passedCount();
            int total = Math.max(1, outcome.totalCount());
            testResults.put(item.id(), new int[]{passed, total});
            answers.put(item.id(), new InterviewService.Answer(source, passed, total));
            if (outcome.compileError() != null) {
                codeStatus.setText("Ошибка компиляции: " + firstLine(outcome.compileError()));
            } else if (outcome.runtimeError() != null) {
                codeStatus.setText("Ошибка выполнения: " + firstLine(outcome.runtimeError()));
            } else {
                codeStatus.setText("Тесты: " + passed + "/" + total
                        + (outcome.allPassed() ? " ✓" : ""));
            }
        });
        task.setOnFailed(event -> {
            busy.setVisible(false);
            codeStatus.setText("Ошибка запуска");
        });
        Thread thread = new Thread(task, "interview-code");
        thread.setDaemon(true);
        thread.start();
    }

    private void move(int delta) {
        saveCurrentText();
        int next = Math.max(0, Math.min(session.items().size() - 1, index + delta));
        if (next == index) {
            return;
        }
        index = next;
        renderSession();
    }

    // ------------------------------------------------------------------ result

    private void saveCurrentText() {
        if (session == null || session.items().isEmpty()) {
            return;
        }
        InterviewService.Item item = session.items().get(index);
        if (item.kind() == InterviewService.Kind.CODE) {
            if (codeArea != null) {
                texts.put(item.id(), codeArea.getText());
                int[] tests = testResults.get(item.id());
                answers.put(item.id(), new InterviewService.Answer(codeArea.getText(),
                        tests == null ? 0 : tests[0], tests == null ? 0 : tests[1]));
            }
        } else if (answerArea != null) {
            texts.put(item.id(), answerArea.getText());
            answers.put(item.id(), new InterviewService.Answer(answerArea.getText(), 0, 0));
        }
    }

    private void finish() {
        if (session == null) {
            return;
        }
        saveCurrentText();
        stopTimer();
        result = service.evaluate(session, answers);

        InterviewRecord record = new InterviewRecord();
        record.id = session.mode() + "-" + System.currentTimeMillis();
        record.mode = session.mode();
        record.date = LocalDate.now().toString();
        record.score = result.score();
        record.durationMinutes = session.durationMinutes();
        record.questions = session.items().size();
        record.competencies.putAll(result.competencies());
        record.strengths.addAll(result.strengths());
        record.weaknesses.addAll(result.weaknesses());
        record.missedTopics.addAll(result.missedTopics());
        record.notes.addAll(result.notes());
        context.progress().recordInterview(record);

        showResult();
    }

    private void showResult() {
        VBox content = new VBox(14);
        content.setPadding(new Insets(20));
        Label title = Ui.label(result.score() + " / 100", "h1");
        Label verdict = Ui.label(verdict(result.score()), "card-title");
        Label summary = Ui.label("Интервью завершено: " + session.mode()
                        + " · вопросов " + session.items().size()
                        + " · израсходовано " + Math.max(0, session.durationMinutes() * 60 - remainingSeconds) / 60 + " мин",
                "muted");
        content.getChildren().addAll(title, verdict, summary);

        VBox competencies = Ui.card(Ui.label("Компетенции", "h2"));
        for (Map.Entry<String, Integer> entry : result.competencies().entrySet()) {
            HBox row = new HBox(10, Ui.label(entry.getKey(), "small"));
            row.setAlignment(Pos.CENTER_LEFT);
            var bar = Ui.progress(entry.getValue() / 100.0);
            bar.setPrefWidth(320);
            row.getChildren().addAll(bar, Ui.label(entry.getValue() + "/100", "muted", "small"));
            competencies.getChildren().add(row);
        }
        content.getChildren().add(competencies);

        VBox notes = Ui.card(Ui.label("Разбор", "h2"));
        result.notes().forEach(note -> {
            Label label = Ui.label("• " + note, "small");
            label.setWrapText(true);
            notes.getChildren().add(label);
        });
        if (!result.strengths().isEmpty()) {
            notes.getChildren().add(Ui.label("Сильные стороны: " + String.join(", ", result.strengths()), "ok-text", "small"));
        }
        if (!result.weaknesses().isEmpty()) {
            notes.getChildren().add(Ui.label("Слабые места: " + String.join(", ", result.weaknesses()), "error-text", "small"));
        }
        content.getChildren().add(notes);

        VBox plan = Ui.card(Ui.label("План дальнейшей подготовки", "h2"));
        var review = context.progress().dueReviews();
        plan.getChildren().add(Ui.label("К повторению: " + review.size() + " · слабых тем: "
                + result.weaknesses().size(), "small"));
        HBox actions = new HBox(8,
                Ui.primary("Новое интервью", this::showSetup),
                Ui.button("Открыть Review Queue", () -> navigator.navigate("review")),
                Ui.button("К задачам", () -> navigator.navigate("algorithms")),
                Ui.button("К темам", () -> navigator.navigate("path")));
        plan.getChildren().add(actions);
        content.getChildren().add(plan);

        root.setTop(null);
        root.setLeft(null);
        root.setCenter(new javafx.scene.control.ScrollPane(content));
    }
}
