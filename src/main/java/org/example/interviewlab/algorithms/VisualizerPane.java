package org.example.interviewlab.algorithms;

import javafx.concurrent.Task;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.layout.*;
import org.example.interviewlab.AppContext;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.ui.CodeView;
import org.example.interviewlab.ui.Ui;
import org.example.interviewlab.visualization.Playback;
import org.example.interviewlab.visualization.Scene;
import org.example.interviewlab.visualization.SceneView;

import java.util.Map;

/**
 * Interactive step-through surface shared by the algorithm lab and problem workspaces.
 *
 * <p>Trace construction runs on a background thread; only the recorded, immutable steps are
 * rendered on the JavaFX thread.</p>
 */
public final class VisualizerPane extends BorderPane {

    private final String visualizerId;
    private final AppContext context;
    private final SceneView sceneView = new SceneView();
    private final TextField inputField = new TextField();
    private final Label feedback = new Label();
    private final Label stepLabel = new Label("Шаг —");
    private final Label explanation = new Label();
    private final Label countersLabel = new Label();
    private final VBox variablesBox = new VBox(3);
    private final VBox stackBox = new VBox(3);
    private final Slider stepSlider = new Slider();
    private final Slider speedSlider = new Slider(120, 1600, 620);
    private final Button prevButton = Ui.small("← Назад", this::previous);
    private final Button nextButton = Ui.small("Вперёд →", this::next);
    private final Button playButton = Ui.small("▶ Авто", this::togglePlay);
    private final Button resetButton = Ui.small("⟲ Сброс", this::reset);
    private final Button runButton = Ui.primary("▶ Выполнить", this::run);
    private final CodeView codeView;
    private Visualizer visualizer;
    private Playback playback;
    private boolean updatingSlider;
    private volatile boolean ready;

    public VisualizerPane(String visualizerId, AppContext context) {
        this.visualizerId = visualizerId;
        this.context = context;
        Visualizer prototype = Visualizers.create(visualizerId);
        this.codeView = new CodeView(prototype.code());

        inputField.setText(prototype.defaultInput());
        inputField.setPromptText(prototype.inputHint());
        inputField.setId("visualizer-input");
        inputField.setMinWidth(80);
        HBox.setHgrow(inputField, Priority.ALWAYS);
        inputField.setOnAction(event -> run());

        Label hint = Ui.label(prototype.inputHint(), "muted", "small");
        hint.setWrapText(true);

        runButton.setId("visualizer-run");
        runButton.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        // Keep the primary action on the left: on narrow/HiDPI windows the right edge can be
        // clipped by the window manager, and a run button that is off-screen looks broken.
        HBox inputRow = new HBox(8, runButton, Ui.label("Вход:", "small"), inputField,
                Ui.label("Enter — выполнить", "muted", "small"));
        inputRow.setAlignment(Pos.CENTER_LEFT);
        inputRow.setFillHeight(true);

        feedback.setWrapText(true);
        feedback.setMinHeight(0);
        feedback.getStyleClass().add("small");
        feedback.setStyle("-fx-text-fill: -c-danger;");
        VBox top = new VBox(6, inputRow, hint, feedback);
        top.setPadding(new javafx.geometry.Insets(0, 0, 8, 0));
        setTop(top);

        VBox codePanel = new VBox(6, Ui.label("Эталонный код", "h3"), codeView);
        VBox detailsBox = new VBox(12, codePanel, variablesSection(), stackSection(), countersSection());
        javafx.scene.control.TitledPane details = new javafx.scene.control.TitledPane(
                "Код, переменные и стек вызовов", detailsBox);
        details.setExpanded(false);
        details.setAnimated(false);
        details.setMaxWidth(Double.MAX_VALUE);

        setCenter(sceneView);

        explanation.setWrapText(true);
        explanation.getStyleClass().add("viz-note");
        stepSlider.setMin(0);
        stepSlider.setMax(1);
        stepSlider.setBlockIncrement(1);
        stepSlider.setMajorTickUnit(1);
        stepSlider.valueProperty().addListener((observable, old, value) -> {
            if (updatingSlider || visualizer == null) {
                return;
            }
            visualizer.seek(value.intValue());
            renderScene();
        });
        HBox.setHgrow(stepSlider, Priority.ALWAYS);
        speedSlider.setPrefWidth(120);
        speedSlider.valueProperty().addListener((observable, old, value) -> {
            if (playback != null) {
                playback.setIntervalMillis((int) value.doubleValue());
            }
        });

        HBox controls = new HBox(8, Ui.small("▶ Выполнить", this::run),
                resetButton, prevButton, nextButton, playButton, stepLabel);
        controls.setAlignment(Pos.CENTER_LEFT);
        HBox sliderRow = new HBox(8, Ui.label("Шаг", "small"), stepSlider,
                Ui.label("Скорость", "small"), speedSlider);
        sliderRow.setAlignment(Pos.CENTER_LEFT);
        VBox bottom = new VBox(6, sliderRow, controls, explanation);
        bottom.setPadding(new javafx.geometry.Insets(8, 0, 0, 0));
        top.getChildren().addAll(bottom, details);
        sceneView.setMinHeight(220);
        sceneView.setPrefHeight(330);

        setDisableControls(true);
    }

    private VBox variablesSection() {
        VBox box = new VBox(4, Ui.label("Переменные", "h3"), variablesBox);
        return box;
    }

    private VBox stackSection() {
        VBox box = new VBox(4, Ui.label("Стек вызовов", "h3"), stackBox);
        return box;
    }

    private VBox countersSection() {
        return new VBox(4, Ui.label("Счётчики", "h3"), countersLabel);
    }

    private void setDisableControls(boolean disabled) {
        prevButton.setDisable(disabled);
        nextButton.setDisable(disabled);
        playButton.setDisable(disabled);
        resetButton.setDisable(disabled);
        stepSlider.setDisable(disabled);
    }

    public void start() {
        run();
    }

    private void run() {
        ready = false;
        feedback.setText("");
        runButton.setDisable(true);
        setDisableControls(true);
        if (playback != null) {
            playback.stop();
        }
        String input = inputField.getText();
        Task<Visualizer> task = new Task<>() {
            @Override
            protected Visualizer call() {
                Visualizer created = Visualizers.create(visualizerId);
                created.initialize(input);
                return created;
            }
        };
        task.setOnSucceeded(event -> {
            visualizer = task.getValue();
            playback = new Playback(visualizer, this::renderScene);
            playback.setIntervalMillis((int) speedSlider.getValue());
            stepSlider.setMax(Math.max(1, visualizer.totalSteps() - 1));
            runButton.setDisable(false);
            setDisableControls(false);
            context.progress().recordVisualizerRun(visualizerId);
            renderScene();
            ready = true;
            feedback.setStyle("-fx-text-fill: -c-ok;");
            feedback.setText("Готово: " + visualizer.totalSteps() + " шагов. "
                    + "Меняйте вход и нажимайте «Выполнить» — трассировка пересчитается.");
        });
        task.setOnFailed(event -> {
            Throwable error = task.getException();
            feedback.setStyle("-fx-text-fill: -c-danger;");
            feedback.setText("Не удалось выполнить: "
                    + (error == null ? "неизвестная ошибка" : error.getMessage()));
            runButton.setDisable(false);
            sceneView.clear();
        });
        Thread thread = new Thread(task, "visualizer-" + visualizerId);
        thread.setDaemon(true);
        thread.start();
    }

    /**
     * True when the current trace is built and controls are usable (also used by UI tests).
     */
    public boolean isReady() {
        return ready;
    }

    public String stepDescription() {
        return stepLabel.getText();
    }

    private void previous() {
        if (visualizer == null) {
            return;
        }
        if (playback != null) {
            playback.pause();
        }
        visualizer.previousStep();
        renderScene();
    }

    private void next() {
        if (visualizer == null) {
            return;
        }
        if (playback != null) {
            playback.pause();
        }
        visualizer.nextStep();
        renderScene();
    }

    private void togglePlay() {
        if (visualizer == null || playback == null) {
            return;
        }
        playback.toggle();
        playButton.setText(playback.isRunning() ? "⏸ Пауза" : "▶ Авто");
    }

    private void reset() {
        if (visualizer == null) {
            return;
        }
        if (playback != null) {
            playback.pause();
            playButton.setText("▶ Авто");
        }
        visualizer.reset();
        renderScene();
    }

    private void renderScene() {
        if (visualizer == null) {
            return;
        }
        Step<Scene> step = visualizer.currentStep();
        stepLabel.setId("visualizer-step");
        sceneView.show(step.state());
        stepLabel.setText("Шаг " + (visualizer.currentIndex() + 1) + " из " + visualizer.totalSteps()
                + " · " + step.title());
        explanation.setText(step.explanation());
        codeView.highlight(step.codeLine());

        updatingSlider = true;
        stepSlider.setValue(visualizer.currentIndex());
        updatingSlider = false;

        prevButton.setDisable(!visualizer.hasPreviousStep());
        nextButton.setDisable(!visualizer.hasNextStep());
        if (playback != null && !playback.isRunning() && !visualizer.hasNextStep()) {
            playButton.setText("▶ Авто");
        }

        variablesBox.getChildren().clear();
        GridPane vars = new GridPane();
        vars.setHgap(14);
        vars.setVgap(3);
        int row = 0;
        for (Map.Entry<String, String> variable : step.variables().entrySet()) {
            Label name = Ui.label(variable.getKey(), "muted", "small");
            Label value = Ui.label(variable.getValue(), "mono", "small");
            value.setWrapText(true);
            vars.add(name, 0, row);
            vars.add(value, 1, row);
            row++;
        }
        if (row == 0) {
            vars.add(Ui.label("—", "muted", "small"), 0, 0);
        }
        variablesBox.getChildren().add(vars);

        stackBox.getChildren().clear();
        if (step.callStack().isEmpty()) {
            stackBox.getChildren().add(Ui.label("—", "muted", "small"));
        } else {
            for (String frame : step.callStack()) {
                stackBox.getChildren().add(Ui.chip(frame));
            }
        }

        countersLabel.getStyleClass().add("small");
        if (step.counters().isEmpty()) {
            countersLabel.setText("—");
        } else {
            StringBuilder builder = new StringBuilder();
            step.counters().forEach((name, value) -> builder.append(name).append(": ").append(value).append("   "));
            countersLabel.setText(builder.toString().strip());
        }
    }

    /**
     * Programmatic input change, used by problem workspaces that derive an example.
     */
    public void setInput(String input) {
        inputField.setText(input);
        run();
    }
}
