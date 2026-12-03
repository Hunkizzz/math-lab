package org.example.interviewlab.ui;

import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.ToggleButton;
import javafx.stage.Stage;
import org.example.interviewlab.AppContext;
import org.example.interviewlab.content.ContentRepository;
import org.example.interviewlab.navigation.ShellController;
import org.example.interviewlab.progress.ProgressService;
import org.example.interviewlab.progress.ProgressStore;
import org.example.interviewlab.runner.SolutionRunner;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.testfx.api.FxRobot;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Real TestFX click-through of the main workflows. The same class runs:
 * <ul>
 *   <li>in {@code ./gradlew test} on a normal display (Glass robot);</li>
 *   <li>in {@code ./gradlew headlessUiTest} with Monocle (headless JavaFX).</li>
 * </ul>
 */
class TestFxWorkflowTest {

    private static Stage stage;
    private static ShellController shell;

    @BeforeAll
    static void startApplication() throws Exception {
        Path home = Files.createTempDirectory("testfx-home");
        ensureToolkit();
        onFx(() -> {
            ContentRepository content = ContentRepository.loadDefault();
            ProgressService progress = new ProgressService(new ProgressStore(home), content);
            AppContext context = new AppContext(content, progress,
                    new SolutionRunner(home.resolve("runner")), home);
            shell = new ShellController(context);
            Parent root = shell.load();
            Scene scene = new Scene(root, 1200, 800);
            ThemeManager.apply(scene);
            stage = new Stage();
            stage.setScene(scene);
            stage.show();
        });
    }

    @AfterAll
    static void stopApplication() {
        try {
            if (stage != null) {
                onFx(stage::close);
            }
            Platform.exit();
        } catch (Exception ignored) {
            // toolkit may already be down
        }
    }

    @Test
    @Timeout(120)
    void clicksThroughVisualizerSandboxAndHintWorkflows() throws Exception {
        FxRobot robot = new FxRobot();

        // 1. Open Algorithms and a concrete visualizer (first visible card, because the
        // catalogue is scrolled inside its own ScrollPane).
        clickNav(robot, "Алгоритмы");
        robot.sleep(400);
        clickFirstVisible(robot, ".card-title");
        robot.sleep(800);
        Button run = (Button) robot.lookup("#visualizer-run").query();
        assertNotNull(run, "Кнопка «Выполнить» должна быть в визуализаторе");
        waitUntil(() -> !run.isDisabled(), 10, "Кнопка «Выполнить» не разблокировалась");
        robot.clickOn(run);
        waitUntil(() -> ((Label) robot.lookup("#visualizer-step").query()).getText().startsWith("Шаг"),
                15, "Трассировка не пересчиталась после клика");

        // 2. Sandbox: run the default program and check Russian output.
        clickNav(robot, "Песочница");
        robot.sleep(400);
        robot.clickOn("#sandbox-run");
        TextArea output = (TextArea) robot.lookup("#sandbox-output").query();
        waitUntil(() -> output.getText().contains("Привет"), 20,
                "Песочница не вывела русский текст: " + output.getText());

        // 3. Problem page: open the recommended task, then hints.
        clickNav(robot, "Главная");
        robot.sleep(400);
        Button openProblem = robot.lookup(".button").queryAll().stream()
                .filter(node -> node instanceof Button button
                        && button.getText() != null
                        && button.getText().startsWith("Открыть задачу"))
                .map(node -> (Button) node)
                .findFirst().orElseThrow(() -> new AssertionError("Нет кнопки открытия задачи"));
        robot.clickOn(openProblem);
        robot.sleep(600);
        TabPane tabs = (TabPane) robot.lookup(".tab-pane").query();
        assertNotNull(tabs, "В задаче должен быть TabPane");
        Tab hints = tabs.getTabs().stream()
                .filter(tab -> tab.getText().equals("Подсказки"))
                .findFirst().orElseThrow();
        robot.clickOn(robot.lookup(".tab-label").queryAll().stream()
                .filter(node -> node instanceof Label label && label.getText().equals("Подсказки"))
                .findFirst().orElseThrow());
        Button reveal = (Button) robot.lookup(".button").queryAll().stream()
                .filter(node -> node instanceof Button button
                        && button.getText().startsWith("Показать подсказку"))
                .findFirst().orElseThrow();
        robot.clickOn(reveal);
        robot.sleep(300);
        assertTrue(tabs.getSelectionModel().getSelectedItem() == hints,
                "После показа подсказки должна оставаться вкладка «Подсказки»");

        // 4. Language switch through the real ComboBox.
        ComboBox<?> language = (ComboBox<?>) robot.lookup("#language-select").query();
        assertNotNull(language, "Переключатель языка должен быть доступен");
        robot.clickOn(language);
        robot.sleep(200);
        robot.clickOn("English");
        robot.sleep(400);
        boolean englishBreadcrumb = robot.lookup(".breadcrumb-link").queryAll().stream()
                .filter(node -> node instanceof Label label)
                .map(node -> ((Label) node).getText())
                .anyMatch("Dashboard"::equals);
        assertTrue(englishBreadcrumb, "Breadcrumbs не переключились на английский");
    }

    private static void clickNav(FxRobot robot, String text) {
        ToggleButton button = robot.lookup(".nav-button").queryAll().stream()
                .filter(node -> node instanceof ToggleButton toggle && text.equals(toggle.getText()))
                .map(node -> (ToggleButton) node)
                .findFirst().orElseThrow(() -> new AssertionError("Нет раздела " + text));
        robot.clickOn(button);
    }

    private static void clickText(FxRobot robot, String selector, String text) {
        javafx.scene.Node node = robot.lookup(selector).queryAll().stream()
                .filter(candidate -> candidate instanceof Label label && text.equals(label.getText()))
                .filter(TestFxWorkflowTest::isVisible)
                .findFirst().orElseThrow(() -> new AssertionError("Нет видимого элемента " + text
                        + "; доступно: " + robot.lookup(selector).queryAll().stream()
                        .filter(candidate -> candidate instanceof Label)
                        .map(candidate -> ((Label) candidate).getText())
                        .toList()));
        robot.clickOn(node);
    }

    private static void clickFirstVisible(FxRobot robot, String selector) {
        javafx.scene.Node node = robot.lookup(selector).queryAll().stream()
                .filter(TestFxWorkflowTest::isVisible)
                .findFirst().orElseThrow(() -> new AssertionError("Нет видимых элементов " + selector));
        robot.clickOn(node);
    }

    /** TestFX refuses to click nodes whose bounds lie outside the scene viewport. */
    private static boolean isVisible(javafx.scene.Node node) {
        if (node.getScene() == null || !node.isVisible()) {
            return false;
        }
        javafx.geometry.Bounds bounds = node.localToScene(node.getBoundsInLocal());
        return bounds.getMaxX() > 0 && bounds.getMaxY() > 0
                && bounds.getMinX() < node.getScene().getWidth()
                && bounds.getMinY() < node.getScene().getHeight();
    }

    private static void waitUntil(BooleanSupplier condition, int seconds, String message)
            throws InterruptedException {
        long deadline = System.currentTimeMillis() + seconds * 1000L;
        while (System.currentTimeMillis() < deadline) {
            if (condition.getAsBoolean()) {
                return;
            }
            Thread.sleep(100);
        }
        assertTrue(condition.getAsBoolean(), message);
    }

    // ------------------------------------------------------------------ toolkit

    private static void ensureToolkit() {
        CountDownLatch latch = new CountDownLatch(1);
        try {
            Platform.startup(latch::countDown);
        } catch (IllegalStateException alreadyRunning) {
            latch.countDown();
        }
        try {
            latch.await(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void onFx(Runnable runnable) throws Exception {
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                runnable.run();
            } catch (Throwable error) {
                failure.set(error);
            } finally {
                done.countDown();
            }
        });
        assertTrue(done.await(30, TimeUnit.SECONDS), "JavaFX-задача не завершилась");
        if (failure.get() != null) {
            throw new AssertionError(failure.get());
        }
    }
}
