package org.example.interviewlab.learning;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.concurrent.Task;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import org.example.interviewlab.AppContext;
import org.example.interviewlab.algorithms.VisualizerPane;
import org.example.interviewlab.content.Problem;
import org.example.interviewlab.content.Topic;
import org.example.interviewlab.i18n.I18n;
import org.example.interviewlab.navigation.Navigator;
import org.example.interviewlab.runner.RunResult;
import org.example.interviewlab.ui.*;

import java.util.List;

/**
 * Task workspace: statement, staged hints, step-by-step visualisation, code editor with real
 * test execution, and the full solution debrief.
 *
 * <p>Modes only change what is revealed and how the result is scored — the task, the tests and
 * the runner are identical, so practice transfers to the interview.</p>
 */
public final class ProblemWorkspace {

    private final Problem problem;
    private final AppContext context;
    private final Navigator navigator;
    private Mode mode = Mode.GUIDED;
    private int hintsRevealed;
    private String codeText;
    private VBox resultsBox = new VBox(6);
    private Label runStatus = new Label();
    private Label scoreLabel = new Label();
    private TextArea editor;
    private TabPane tabs;
    private boolean applyingMode;
    private Tab statementTab;
    private Tab hintsTab;
    private Tab visualizationTab;
    private Tab codeTab;
    private Tab solutionTab;
    private Label timerLabel = new Label();
    private Timeline timer;
    private int remainingSeconds = 45 * 60;
    private boolean interviewFinished;
    private Button runButton;
    private ProgressIndicator busy = new ProgressIndicator();
    private Label headerChip = new Label();
    private VisualizerHost visualizerHost;
    public ProblemWorkspace(Problem problem, AppContext context, Navigator navigator) {
        this.problem = problem;
        this.context = context;
        this.navigator = navigator;
        this.codeText = template(problem);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static String formatTime(int seconds) {
        int minutes = Math.max(0, seconds) / 60;
        int rest = Math.max(0, seconds) % 60;
        return String.format("%02d:%02d", minutes, rest);
    }

    // ------------------------------------------------------------------ header

    public static String template(Problem problem) {
        Problem.Signature signature = problem.signature();
        if (!problem.executable()) {
            return "// Для этой задачи нет исполняемого шаблона.\n// Используйте вкладку «Разбор» "
                    + "и сформулируйте решение текстом.";
        }
        StringBuilder builder = new StringBuilder();
        builder.append("import java.util.*;\n\nclass Solution {\n    public ")
                .append(signature.returns()).append(' ').append(signature.method()).append('(');
        for (int i = 0; i < signature.params().size(); i++) {
            if (i > 0) {
                builder.append(", ");
            }
            builder.append(signature.params().get(i)).append(' ').append(argName(signature.params().get(i), i));
        }
        builder.append(") {\n        // ваш код\n");
        builder.append(defaultReturn(signature));
        builder.append("    }\n}");
        return builder.toString();
    }

    private static String defaultReturn(Problem.Signature signature) {
        return switch (signature.returns()) {
            case "void" -> "        ";
            case "int" -> "        return 0;";
            case "long" -> "        return 0L;";
            case "double" -> "        return 0.0;";
            case "boolean" -> "        return false;";
            case "String" -> "        return \"\";";
            case "int[]" -> "        return new int[]{};";
            case "int[][]" -> "        return new int[][]{};";
            case "String[]" -> "        return new String[]{};";
            case "char[]" -> "        return new char[]{};";
            case "List<Integer>" -> "        return new ArrayList<>();";
            case "ListNode", "TreeNode" -> "        return null;";
            default -> "        return null;";
        };
    }

    private static String argName(String type, int index) {
        String base = switch (type) {
            case "int[]" -> "nums";
            case "int[][]" -> "grid";
            case "String" -> "s";
            case "String[]" -> "words";
            case "char[]" -> "chars";
            case "ListNode" -> "head";
            case "TreeNode" -> "root";
            case "int" -> "k";
            case "long" -> "n";
            case "boolean" -> "flag";
            default -> "arg";
        };
        return index == 0 ? base : base + index;
    }

    public Node build() {
        VBox page = Ui.page();
        page.setMaxWidth(900);
        page.getChildren().add(header());
        page.getChildren().add(sandboxBanner());

        tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        statementTab = new Tab("Условие", Ui.scroll(statementContent()));
        hintsTab = new Tab("Подсказки", Ui.scroll(hintsContent()));
        codeTab = new Tab("Код и тесты", Ui.scroll(codeContent()));
        solutionTab = new Tab("Разбор", Ui.scroll(solutionContent()));

        tabs.getTabs().addAll(statementTab, hintsTab);
        if (problem.hasVisualizer()) {
            visualizationTab = new Tab("Визуализация", new VisualizerHost());
            tabs.getTabs().add(visualizationTab);
        }
        tabs.getTabs().addAll(codeTab, solutionTab);
        tabs.getTabs().addListener((javafx.collections.ListChangeListener<Tab>) change -> applyMode());
        page.getChildren().add(tabs);
        VBox.setVgrow(tabs, Priority.ALWAYS);
        applyMode();
        return page;
    }

    private Node sandboxBanner() {
        boolean active = context.runner().sandboxActive();
        Label text = Ui.label(active
                        ? "Тесты выполняются в Docker sandbox: сеть выключена, read-only ФС, 256 МБ, 1 CPU."
                        : "Тесты выполняются в процессе без Docker: изоляции нет, только таймаут и лимит памяти.",
                active ? "ok-text" : "warn-text", "small");
        text.setWrapText(true);
        HBox.setHgrow(text, Priority.ALWAYS);
        Button open = Ui.ghost(I18n.tr("sandbox.open") + " →", () -> navigator.navigate("sandbox"));
        HBox banner = new HBox(8, text, open);
        banner.setAlignment(Pos.CENTER_LEFT);
        banner.getStyleClass().add("sandbox-banner");
        banner.setPadding(new javafx.geometry.Insets(6, 10, 6, 10));
        return banner;
    }

    // ------------------------------------------------------------------ tabs

    private Node header() {
        HBox top = new HBox(10,
                Ui.levelBadge(problem.level()),
                Ui.label(problem.title(), "h1"),
                Cards.difficultyChip(problem.difficulty()));
        top.setAlignment(Pos.CENTER_LEFT);

        FlowPane tags = new FlowPane(6, 6);
        tags.getChildren().add(Ui.chip(problem.category(), "accent"));
        for (String tag : problem.tags()) {
            tags.getChildren().add(Ui.chip(tag));
        }
        boolean solved = context.progress().state().problems.containsKey(problem.id())
                && context.progress().state().problems.get(problem.id()).solved;
        if (solved) {
            tags.getChildren().add(Ui.chip("решено", "ok"));
        }

        ToggleGroup group = new ToggleGroup();
        HBox modes = new HBox(6);
        for (Mode candidate : Mode.values()) {
            ToggleButton button = new ToggleButton(candidate.label);
            button.getStyleClass().add("toggle-button");
            button.setToggleGroup(group);
            button.setSelected(candidate == mode);
            button.setTooltip(new javafx.scene.control.Tooltip(candidate.hint));
            button.setOnAction(event -> {
                button.setSelected(true);
                switchMode(candidate);
            });
            modes.getChildren().add(button);
        }
        modes.setAlignment(Pos.CENTER_LEFT);

        timerLabel.getStyleClass().add("mono");
        timerLabel.getStyleClass().add("muted");
        headerChip.getStyleClass().add("chip");

        HBox controls = new HBox(10, modes, Ui.hSpacer(), timerLabel, headerChip,
                Ui.ghost("← К каталогу", () -> navigator.navigate("algorithms")));
        controls.setAlignment(Pos.CENTER_LEFT);

        return new VBox(8, top, tags, controls);
    }

    private void switchMode(Mode newMode) {
        if (newMode == mode) {
            return;
        }
        mode = newMode;
        if (editor != null) {
            codeText = editor.getText();
        }
        stopTimer();
        if (mode == Mode.INTERVIEW) {
            remainingSeconds = 45 * 60;
            interviewFinished = false;
            startTimer();
        }
        applyMode();
    }

    private void applyMode() {
        if (tabs == null || applyingMode) {
            return;
        }
        applyingMode = true;
        try {
            boolean practiceLocked = mode == Mode.PRACTICE && !isSolved();
            if (solutionTab != null) {
                boolean show = mode == Mode.GUIDED || (mode == Mode.PRACTICE && !practiceLocked);
                if (show && !tabs.getTabs().contains(solutionTab)) {
                    tabs.getTabs().add(solutionTab);
                } else if (!show) {
                    tabs.getTabs().remove(solutionTab);
                }
            }
            if (hintsTab != null && tabs.getTabs().indexOf(hintsTab) != 1) {
                tabs.getTabs().remove(hintsTab);
                tabs.getTabs().add(1, hintsTab);
            }
            hintsTab.setDisable(mode == Mode.INTERVIEW);
            timerLabel.setText(mode == Mode.INTERVIEW && !interviewFinished
                    ? "⏱ " + formatTime(remainingSeconds) : "");
            headerChip.setText(mode == Mode.INTERVIEW ? "режим интервью" : mode.hint);
            if (runButton != null) {
                runButton.setDisable(interviewFinished);
            }
        } finally {
            applyingMode = false;
        }
    }

    private boolean isSolved() {
        var progress = context.progress().state().problems.get(problem.id());
        return progress != null && progress.solved;
    }

    private Node statementContent() {
        VBox content = new VBox(14);
        content.getStyleClass().add("page");
        HBox statementHeader = new HBox(8, Ui.label("Условие", "h2"), Ui.hSpacer(),
                Ui.copyButton(() -> problem.title() + "\n\n" + problem.statement().description()
                        + "\n\nВход: " + problem.statement().input()
                        + "\nВыход: " + problem.statement().output()));
        statementHeader.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        content.getChildren().addAll(statementHeader, new MarkdownView(problem.statement().description()));

        content.getChildren().add(Ui.card(
                Ui.label("Вход", "h3"), Ui.label(problem.statement().input(), "small"),
                Ui.label("Выход", "h3"), Ui.label(problem.statement().output(), "small")));

        if (!problem.statement().constraints().isEmpty()) {
            VBox constraints = Ui.card();
            constraints.getChildren().add(Ui.label("Ограничения", "h3"));
            for (String constraint : problem.statement().constraints()) {
                constraints.getChildren().add(Ui.label("• " + constraint, "small"));
            }
            content.getChildren().add(constraints);
        }

        if (!problem.statement().examples().isEmpty()) {
            VBox examples = Ui.card();
            examples.getChildren().add(Ui.label("Примеры", "h3"));
            for (Problem.Example example : problem.statement().examples()) {
                VBox box = new VBox(3,
                        Ui.label("Вход: " + example.input(), "mono", "small"),
                        Ui.label("Выход: " + example.output(), "mono", "small"));
                if (example.explanation() != null && !example.explanation().isBlank()) {
                    Label explanation = Ui.label(example.explanation(), "muted", "small");
                    explanation.setWrapText(true);
                    box.getChildren().add(explanation);
                }
                box.getStyleClass().add("card-flat");
                examples.getChildren().add(box);
            }
            content.getChildren().add(examples);
        }

        if (!problem.statement().edgeCases().isEmpty()) {
            VBox edge = Ui.card();
            edge.getChildren().add(Ui.label("Edge cases, о которых спросят", "h3"));
            for (String edgeCase : problem.statement().edgeCases()) {
                Label label = Ui.label("• " + edgeCase, "small");
                label.setWrapText(true);
                edge.getChildren().add(label);
            }
            content.getChildren().add(edge);
        }

        List<Topic> prerequisites = context.content().prerequisitesOf(problem);
        if (!prerequisites.isEmpty()) {
            VBox theory = Ui.card();
            theory.getChildren().add(Ui.label("Что нужно знать", "h3"));
            for (Topic topic : prerequisites) {
                Button open = Ui.button(topic.title());
                open.setOnAction(event -> navigator.navigate(Navigator.topic(topic.id())));
                theory.getChildren().add(open);
            }
            content.getChildren().add(theory);
        }
        return content;
    }

    // ------------------------------------------------------------------ execution

    private Node hintsContent() {
        VBox content = new VBox(12);
        content.getStyleClass().add("page");
        Label warning = Ui.label("Каждая открытая подсказка снижает награду за задачу, но никогда не "
                + "блокирует обучение. Сначала попробуйте сформулировать подход сами.", "muted", "small");
        warning.setWrapText(true);
        content.getChildren().add(warning);
        if (mode == Mode.INTERVIEW) {
            content.getChildren().add(Cards.emptyState("Подсказки отключены",
                    "В режиме интервью доступ к подсказкам закрыт. Это ближе к реальному собеседованию.",
                    List.of()));
            return content;
        }
        List<Problem.Hint> hints = problem.hints();
        for (int i = 0; i < hints.size(); i++) {
            Problem.Hint hint = hints.get(i);
            if (i < hintsRevealed) {
                VBox box = Ui.card();
                box.getChildren().addAll(
                        Ui.label("Подсказка " + (i + 1) + " · " + hint.title(), "card-title"),
                        new MarkdownView(hint.text()));
                content.getChildren().add(box);
            } else if (i == hintsRevealed) {
                VBox box = Ui.card();
                box.getChildren().addAll(
                        Ui.label("Подсказка " + (i + 1) + " · " + hint.title(), "card-title"),
                        Ui.label("Скрыта", "muted", "small"),
                        Ui.button("Показать подсказку " + (i + 1), () -> {
                            hintsRevealed++;
                            context.progress().state().problem(problem.id()).hintsUsed =
                                    Math.max(context.progress().state().problem(problem.id()).hintsUsed,
                                            hintsRevealed);
                            context.progress().store().save();
                            // Rebuild only the hints tab; navigator.refresh() recreated the whole
                            // workspace and reset the selected tab back to "Условие".
                            hintsTab.setContent(Ui.scroll(hintsContent()));
                            tabs.getSelectionModel().select(hintsTab);
                        }));
                content.getChildren().add(box);
            } else {
                content.getChildren().add(Ui.label("Подсказка " + (i + 1) + " · " + hint.title()
                        + " — откроется после предыдущей", "muted", "small"));
            }
        }
        return content;
    }

    private Node codeContent() {
        VBox content = new VBox(10);
        content.getStyleClass().add("page");

        boolean sandboxed = context.runner().sandboxActive();
        Label note = Ui.label("Выполнение: " + context.runner().executionModeLabel() + "."
                        + (sandboxed
                        ? " Код изолирован контейнером: сеть выключена, файловая система read-only."
                        : " ⚠ Docker не найден — используется процесс без полноценной песочницы; "
                        + "не запускайте чужой код. Установите Docker, чтобы включить sandbox."),
                sandboxed ? "muted" : "warn-text", "small");
        note.setWrapText(true);

        editor = new TextArea(codeText);
        editor.getStyleClass().add("mono");
        editor.setPrefRowCount(18);
        editor.setPrefColumnCount(80);
        VBox.setVgrow(editor, Priority.ALWAYS);

        runButton = Ui.primary("▶ Запустить тесты", this::runTests);
        Button resetButton = Ui.button("Сбросить код", () -> {
            codeText = template(problem);
            editor.setText(codeText);
        });
        Button insert = Ui.button("Вставить эталонное решение", () -> {
            if (mode == Mode.INTERVIEW) {
                Dialogs.warn("Недоступно", "В режиме интервью эталонное решение скрыто.");
                return;
            }
            editor.setText(problem.solution().code());
            codeText = editor.getText();
        });
        Button markDone = Ui.button("Отметить как разобранную", this::markGuidedDone);

        busy.setVisible(false);
        busy.setPrefSize(18, 18);

        HBox actions = new HBox(8, runButton, resetButton, insert, markDone, busy);
        actions.setAlignment(Pos.CENTER_LEFT);

        runStatus.getStyleClass().add("muted");
        runStatus.getStyleClass().add("small");
        scoreLabel.getStyleClass().add("card-title");

        Button finish = Ui.button("Завершить интервью", this::finishInterview);
        HBox finishRow = new HBox(8, finish);
        finishRow.setVisible(mode == Mode.INTERVIEW);

        content.getChildren().addAll(note, editor, actions, runStatus, scoreLabel, resultsBox, finishRow);
        return content;
    }

    private Node solutionContent() {
        VBox content = new VBox(14);
        content.getStyleClass().add("page");

        VBox approach = Ui.card();
        approach.getChildren().addAll(Ui.label("Подход", "h2"),
                new MarkdownView(problem.solution().approach()));
        content.getChildren().add(approach);

        VBox code = Ui.card();
        code.getChildren().addAll(Ui.label("Эталонное решение", "h2"),
                CodeView.scrolled(problem.solution().code()));
        content.getChildren().add(code);

        if (!problem.solution().lineNotes().isEmpty()) {
            VBox notes = Ui.card();
            notes.getChildren().add(Ui.label("Ключевые строки", "h2"));
            for (Problem.LineNote lineNote : problem.solution().lineNotes()) {
                notes.getChildren().add(Ui.label("строка " + lineNote.line() + ": " + lineNote.note(),
                        "small"));
            }
            content.getChildren().add(notes);
        }

        VBox complexity = Ui.card();
        complexity.getChildren().addAll(
                Ui.label("Сложность", "h2"),
                Ui.label("Время: " + problem.solution().timeComplexity(), "small"),
                Ui.label("Память: " + problem.solution().spaceComplexity(), "small"),
                Ui.label("Корректность: " + problem.solution().correctness(), "small"));
        content.getChildren().add(complexity);

        if (!problem.solution().mistakes().isEmpty()) {
            VBox mistakes = Ui.card();
            mistakes.getChildren().add(Ui.label("Типичные ошибки", "h2"));
            for (String mistake : problem.solution().mistakes()) {
                Label label = Ui.label("• " + mistake, "small");
                label.setWrapText(true);
                mistakes.getChildren().add(label);
            }
            content.getChildren().add(mistakes);
        }

        if (!problem.solution().alternatives().isEmpty()) {
            VBox alternatives = Ui.card();
            alternatives.getChildren().add(Ui.label("Альтернативные подходы", "h2"));
            for (Problem.Alternative alternative : problem.solution().alternatives()) {
                VBox box = new VBox(2,
                        Ui.label(alternative.name(), "card-title"),
                        Ui.label(alternative.idea(), "small"),
                        Ui.label(alternative.complexity(), "muted", "small"));
                box.getStyleClass().add("card-flat");
                alternatives.getChildren().add(box);
            }
            content.getChildren().add(alternatives);
        }

        if (!problem.solution().interviewQuestions().isEmpty()) {
            VBox questions = Ui.card();
            questions.getChildren().add(Ui.label("Вопросы уровня Senior", "h2"));
            for (String question : problem.solution().interviewQuestions()) {
                Label label = Ui.label("• " + question, "small");
                label.setWrapText(true);
                questions.getChildren().add(label);
            }
            content.getChildren().add(questions);
        }

        if (!problem.solution().followUps().isEmpty()) {
            VBox followUps = Ui.card();
            followUps.getChildren().add(Ui.label("Follow-up задачи", "h3"));
            for (String followUp : problem.solution().followUps()) {
                followUps.getChildren().add(Ui.label("→ " + followUp, "small"));
            }
            content.getChildren().add(followUps);
        }

        if (!isBlank(problem.criteria().correctness())) {
            VBox criteria = Ui.card();
            criteria.getChildren().addAll(Ui.label("Критерии оценки", "h2"),
                    Ui.label("Корректность: " + problem.criteria().correctness(), "small"),
                    Ui.label("Эффективность: " + problem.criteria().efficiency(), "small"),
                    Ui.label("Самостоятельность: " + problem.criteria().independence(), "small"),
                    Ui.label("Объяснение: " + problem.criteria().explanation(), "small"));
            content.getChildren().add(criteria);
        }
        return content;
    }

    private void runTests() {
        if (editor == null) {
            return;
        }
        if (!problem.executable()) {
            Dialogs.info("Тесты недоступны", "Для этой задачи не задана исполняемая спецификация тестов.");
            return;
        }
        if (!context.runner().available()) {
            Dialogs.error("Нужен JDK",
                    "Компилятор Java недоступен. Запустите приложение на JDK 21, а не на JRE.");
            return;
        }
        codeText = editor.getText();
        runButton.setDisable(true);
        busy.setVisible(true);
        runStatus.setText("Компиляция и выполнение в изолированном процессе…");
        scoreLabel.setText("");
        long startedAt = System.currentTimeMillis();

        Task<RunResult> task = new Task<>() {
            @Override
            protected RunResult call() {
                return context.runner().run(problem, codeText);
            }
        };
        task.setOnSucceeded(event -> {
            busy.setVisible(false);
            runButton.setDisable(false);
            RunResult result = task.getValue();
            showResult(result, System.currentTimeMillis() - startedAt);
        });
        task.setOnFailed(event -> {
            busy.setVisible(false);
            runButton.setDisable(false);
            Throwable error = task.getException();
            runStatus.setText("Ошибка запуска: " + (error == null ? "неизвестно" : error.getMessage()));
        });
        Thread thread = new Thread(task, "problem-run-" + problem.id());
        thread.setDaemon(true);
        thread.start();
    }

    private void showResult(RunResult result, long elapsedMs) {
        resultsBox.getChildren().clear();
        if (result.compileError() != null) {
            runStatus.setText("Компиляция не удалась");
            Label error = Ui.label(result.compileError(), "error-text", "mono", "small");
            error.setWrapText(true);
            resultsBox.getChildren().add(error);
            record(false, 0, result, elapsedMs);
            return;
        }
        if (result.runtimeError() != null) {
            runStatus.setText(result.timedOut() ? "Превышен лимит времени (20 с)" : "Ошибка выполнения");
            Label error = Ui.label(result.runtimeError(), "error-text", "mono", "small");
            error.setWrapText(true);
            resultsBox.getChildren().add(error);
            record(false, 0, result, elapsedMs);
            return;
        }

        boolean allPassed = result.allPassed();
        runStatus.setText((allPassed ? "Все тесты пройдены" : "Есть падения") + " · "
                + result.passedCount() + "/" + result.totalCount() + " · " + result.durationMs() + " мс");

        int score = computeScore(result);
        scoreLabel.setText("Оценка: " + score + "/100"
                + (hintsRevealed > 0 ? " (подсказок: " + hintsRevealed + ")" : ""));

        for (RunResult.TestOutcome outcome : result.outcomes()) {
            HBox row = new HBox(8);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getChildren().add(Ui.chip(outcome.passed() ? "✓ passed" : "✗ failed",
                    outcome.passed() ? "ok" : "danger"));
            row.getChildren().add(Ui.label(outcome.name(), "small"));
            if (!outcome.passed()) {
                if (outcome.visible()) {
                    row.getChildren().add(Ui.label("expected " + outcome.expected()
                            + " · actual " + outcome.actual(), "mono", "small"));
                } else {
                    row.getChildren().add(Ui.label("скрытый тест", "muted", "small"));
                }
            }
            if (outcome.error() != null) {
                row.getChildren().add(Ui.label(outcome.error(), "error-text", "small"));
            }
            resultsBox.getChildren().add(row);
        }
        if (result.totalCount() == 0) {
            resultsBox.getChildren().add(Ui.label("Тесты не вернули результатов.", "muted", "small"));
        }
        record(allPassed, score, result, elapsedMs);
        if (allPassed) {
            applyMode();
        }
    }

    private int computeScore(RunResult result) {
        if (result.totalCount() == 0) {
            return 0;
        }
        int base = (int) Math.round(100.0 * result.passedCount() / result.totalCount());
        return Math.max(0, base - hintsRevealed * 5);
    }

    private void record(boolean success, int score, RunResult result, long elapsedMs) {
        String modeName = mode.name();
        context.progress().recordProblemAttempt(problem, modeName, success, score, elapsedMs,
                result.passedCount(), result.totalCount(), hintsRevealed);
        navigator.context().progress().store().save();
        if (success) {
            int due = context.progress().reviewDueCount();
            runStatus.setText(runStatus.getText() + " · задача сохранена в прогрессе");
            if (mode == Mode.GUIDED) {
                runStatus.setText(runStatus.getText());
            }
        }
    }

    private void markGuidedDone() {
        context.progress().recordProblemAttempt(problem, "GUIDED", true, 60, 0,
                problem.tests().size(), problem.tests().size(), hintsRevealed);
        context.progress().store().save();
        headerChip.setText("отмечено как разобранное");
        applyMode();
        Dialogs.info("Сохранено", "Задача отмечена как разобранная. Прогресс и XP обновлены.");
    }

    private void finishInterview() {
        if (interviewFinished) {
            return;
        }
        interviewFinished = true;
        stopTimer();
        int passedTests = 0;
        int total = Math.max(1, problem.tests().size());
        int score = Math.min(100, (int) Math.round(100.0 * passedTests / total));
        context.progress().recordProblemAttempt(problem, "INTERVIEW", false, score, 0,
                passedTests, total, hintsRevealed);
        context.progress().store().save();
        Dialogs.info("Интервью завершено",
                "Время вышло или вы завершили сессию.\n\nОценка за задачу: " + score
                        + "/100 (учитываются только пройденные тесты и время).\n"
                        + "Разбор откроется в режиме Practice/Guided.");
        applyMode();
    }

    // ------------------------------------------------------------------ template

    private void startTimer() {
        stopTimer();
        timer = new Timeline(new KeyFrame(Duration.seconds(1), event -> {
            remainingSeconds--;
            timerLabel.setText("⏱ " + formatTime(remainingSeconds));
            if (remainingSeconds <= 0) {
                stopTimer();
                finishInterview();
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

    public enum Mode {
        GUIDED("Guided", "С подсказками и разбором"),
        PRACTICE("Practice", "Самостоятельно, с проверкой тестов"),
        INTERVIEW("Interview", "Таймер, подсказки отключены");

        final String label;
        final String hint;

        Mode(String label, String hint) {
            this.label = label;
            this.hint = hint;
        }
    }

    /**
     * Lazily created visualiser tab content, so opening a task stays fast.
     */
    private final class VisualizerHost extends VBox {
        private boolean initialised;

        private VisualizerHost() {
            setSpacing(8);
            getStyleClass().add("page");
            Label note = Ui.label("Пошаговая модель этой задачи. Вход можно менять — трассировка "
                    + "пересчитывается на реальном выполнении алгоритма.", "muted", "small");
            note.setWrapText(true);
            getChildren().add(note);
            visualizerHost = this;
        }

        @Override
        protected void layoutChildren() {
            super.layoutChildren();
            if (!initialised) {
                initialised = true;
                VisualizerPane pane = new VisualizerPane(problem.visualizerId(), context);
                getChildren().add(pane);
                VBox.setVgrow(pane, Priority.ALWAYS);
                javafx.application.Platform.runLater(pane::start);
            }
        }
    }
}
