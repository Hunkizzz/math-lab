package org.example.interviewlab.ui;

import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import org.example.interviewlab.AppContext;
import org.example.interviewlab.algorithms.VisualizerPane;
import org.example.interviewlab.content.ContentRepository;
import org.example.interviewlab.navigation.ShellController;
import org.example.interviewlab.progress.ProgressService;
import org.example.interviewlab.progress.ProgressStore;
import org.example.interviewlab.runner.SolutionRunner;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.CleanupMode;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Scene-graph smoke tests: real shell, router, breadcrumbs and the visualiser "run" button.
 *
 * <p>They verify wiring without a browser. On machines without a display the class is skipped
 * through assumptions instead of failing the build.</p>
 */
class UiSmokeTest {

    // JavaFX/H2 may still hold handles when Windows tries to delete the temp tree; keeping the
    // directory is harmless and avoids a flaky cleanup failure unrelated to the assertions.
    @TempDir(cleanup = CleanupMode.NEVER)
    Path temp;

    @AfterAll
    static void shutdown() {
        try {
            Platform.exit();
        } catch (IllegalStateException ignored) {
            // toolkit was never started
        }
    }

    @Test
    @Timeout(90)
    void shellBuildsNavigatesAndShowsBreadcrumbs() throws Exception {
        org.example.interviewlab.i18n.I18n.setLanguage("ru");
        assumeDisplay();
        ensureToolkit();
        AtomicReference<ShellController> shellRef = new AtomicReference<>();
        AtomicReference<Parent> rootRef = new AtomicReference<>();

        onFx(() -> {
            ContentRepository content = ContentRepository.loadDefault();
            ProgressService progress = new ProgressService(new ProgressStore(temp), content);
            AppContext context = new AppContext(content, progress,
                    new SolutionRunner(temp.resolve("runner")), temp);
            ShellController shell = new ShellController(context);
            Parent root = shell.load();
            Scene scene = new Scene(root, 1280, 800);
            ThemeManager.apply(scene);
            shellRef.set(shell);
            rootRef.set(root);
        });

        for (String route : new String[]{"dashboard", "algorithms", "sandbox", "mathematics", "math-lab",
                "progress", "review", "interviews", "sql-playground", "messaging-lab", "k8s-lab",
                "design-studio", "visualizers/binary-search", "problems/two-sum", "topics/java-core-oop"}) {
            onFx(() -> shellRef.get().navigator().navigate(route));
        }

        onFx(() -> shellRef.get().navigator().navigate("visualizers/binary-search"));
        assertNotNull(rootRef.get().lookup("#breadcrumbs"), "Breadcrumb bar must exist");
        List<String> crumbs = onFxGet(() -> {
            HBox bar = (HBox) rootRef.get().lookup("#breadcrumbs");
            List<String> labels = new ArrayList<>();
            for (var node : bar.getChildren()) {
                if (node instanceof Label label) {
                    labels.add(label.getText());
                }
            }
            return labels;
        });
        assertTrue(crumbs.contains(org.example.interviewlab.navigation.Section.ALGORITHMS.title()),
                crumbs.toString());
        assertTrue(crumbs.contains("Binary Search"), crumbs.toString());

        onFx(() -> shellRef.get().switchLanguage("en"));
        List<String> englishCrumbs = onFxGet(() -> {
            HBox bar = (HBox) rootRef.get().lookup("#breadcrumbs");
            List<String> labels = new ArrayList<>();
            for (var node : bar.getChildren()) {
                if (node instanceof Label label) {
                    labels.add(label.getText());
                }
            }
            return labels;
        });
        assertTrue(englishCrumbs.contains("Algorithms"), englishCrumbs.toString());
        assertTrue(englishCrumbs.contains("Dashboard"), englishCrumbs.toString());
        onFx(() -> shellRef.get().switchLanguage("ru"));
    }

    @Test
    @Timeout(90)
    void runButtonRebuildsTheVisualizerTrace() throws Exception {
        org.example.interviewlab.i18n.I18n.setLanguage("ru");
        assumeDisplay();
        ensureToolkit();
        ContentRepository content = ContentRepository.loadDefault();
        ProgressService progress = new ProgressService(new ProgressStore(temp.resolve("viz")), content);
        AppContext context = new AppContext(content, progress,
                new SolutionRunner(temp.resolve("viz-runner")), temp.resolve("viz"));
        AtomicReference<VisualizerPane> paneRef = new AtomicReference<>();

        onFx(() -> {
            VisualizerPane pane = new VisualizerPane("binary-search", context);
            Scene scene = new Scene(pane, 1200, 760);
            ThemeManager.apply(scene);
            paneRef.set(pane);
            pane.start();
        });
        await(() -> paneRef.get().isReady(), 30, "Первая трассировка не построилась");
        String firstStep = paneRef.get().stepDescription();
        assertTrue(firstStep.startsWith("Шаг 1 из"), firstStep);

        onFx(() -> {
            VisualizerPane pane = paneRef.get();
            TextField input = (TextField) pane.lookup("#visualizer-input");
            assertNotNull(input, "Поле ввода должно быть доступно по id");
            input.setText("[1, 2, 3, 4, 5, 6, 7, 8, 9]; 9");
            Button run = (Button) pane.lookup("#visualizer-run");
            assertNotNull(run, "Кнопка «Выполнить» должна быть доступна по id");
            run.fire();
        });
        await(() -> paneRef.get().isReady() && !paneRef.get().stepDescription().equals(firstStep),
                30, "Повторное выполнение не обновило трассировку");
        assertTrue(paneRef.get().stepDescription().startsWith("Шаг 1 из"),
                paneRef.get().stepDescription());
        assertTrue(paneRef.get().stepDescription().contains("из"));
    }

    @Test
    @Timeout(90)
    void algorithmScreensExposeVerticalScrolling() throws Exception {
        assumeDisplay();
        ensureToolkit();
        ContentRepository content = ContentRepository.loadDefault();
        ProgressService progress = new ProgressService(new ProgressStore(temp.resolve("scroll")), content);
        AppContext context = new AppContext(content, progress,
                new SolutionRunner(temp.resolve("scroll-runner")), temp.resolve("scroll"));

        onFx(() -> {
            javafx.scene.Node page = new org.example.interviewlab.algorithms.AlgorithmsView(
                    context, new org.example.interviewlab.navigation.Navigator(context)).build();
            javafx.scene.control.TabPane tabs =
                    (javafx.scene.control.TabPane) page.lookup(".tab-pane");
            assertNotNull(tabs, "Algorithms must use a TabPane");
            assertTrue(tabs.getTabs().stream()
                            .allMatch(tab -> tab.getContent() instanceof javafx.scene.control.ScrollPane),
                    "Both algorithm tabs must be vertically scrollable");

            javafx.scene.Node visualizer =
                    new org.example.interviewlab.algorithms.VisualizerWorkspace("binary-search", context).build();
            assertTrue(((javafx.scene.layout.BorderPane) visualizer).getCenter()
                            instanceof javafx.scene.control.ScrollPane,
                    "Visualizer workspace must expose a vertical ScrollPane");
        });
    }

    @Test
    @Timeout(90)
    void showingHintKeepsTheHintsTabSelected() throws Exception {
        assumeDisplay();
        ensureToolkit();
        ContentRepository content = ContentRepository.loadDefault();
        ProgressService progress = new ProgressService(new ProgressStore(temp.resolve("hints")), content);
        AppContext context = new AppContext(content, progress,
                new SolutionRunner(temp.resolve("hints-runner")), temp.resolve("hints"));

        onFx(() -> {
            org.example.interviewlab.learning.ProblemWorkspace workspace =
                    new org.example.interviewlab.learning.ProblemWorkspace(
                            content.problem("two-sum").orElseThrow(), context,
                            new org.example.interviewlab.navigation.Navigator(context));
            javafx.scene.Node root = workspace.build();
            javafx.scene.control.TabPane tabs =
                    (javafx.scene.control.TabPane) root.lookup(".tab-pane");
            assertNotNull(tabs);
            assertTrue(tabs.getTabs().stream()
                            .filter(tab -> !tab.getText().equals("Визуализация"))
                            .allMatch(tab -> tab.getContent() instanceof javafx.scene.control.ScrollPane),
                    "Каждая текстовая вкладка задачи должна быть вертикально прокручиваемой");
            javafx.scene.control.Tab hints = tabs.getTabs().stream()
                    .filter(tab -> tab.getText().equals("Подсказки"))
                    .findFirst().orElseThrow();
            tabs.getSelectionModel().select(hints);

            javafx.scene.Node hintsContent = hints.getContent();
            if (hintsContent instanceof javafx.scene.control.ScrollPane scroll
                    && scroll.getContent() != null) {
                hintsContent = scroll.getContent();
            }
            javafx.scene.control.Button reveal = hintsContent.lookupAll(".button").stream()
                    .filter(javafx.scene.control.Button.class::isInstance)
                    .map(javafx.scene.control.Button.class::cast)
                    .filter(button -> button.getText().startsWith("Показать подсказку"))
                    .findFirst().orElseThrow();
            reveal.fire();

            assertTrue(tabs.getSelectionModel().getSelectedItem() == hints,
                    "После показа подсказки должна остаться вкладка «Подсказки», а не «Условие»");
        });
    }

    @Test
    @Timeout(90)
    void architectureStudioDragsComponents() throws Exception {
        assumeDisplay();
        ensureToolkit();
        ContentRepository content = ContentRepository.loadDefault();
        ProgressService progress = new ProgressService(new ProgressStore(temp.resolve("studio")), content);
        AppContext context = new AppContext(content, progress,
                new SolutionRunner(temp.resolve("studio-runner")), temp.resolve("studio"));

        onFx(() -> {
            org.example.interviewlab.systemdesign.ArchitectureStudio studio =
                    new org.example.interviewlab.systemdesign.ArchitectureStudio(
                            context, new org.example.interviewlab.navigation.Navigator(context), null);
            javafx.scene.Node root = studio.build();
            javafx.scene.Scene scene = new javafx.scene.Scene(
                    (javafx.scene.Parent) root, 1400, 900);
            ThemeManager.apply(scene);
            root.applyCss();
            ((javafx.scene.Parent) root).layout();

            java.util.List<javafx.scene.control.Button> buttons =
                    root.lookupAll(".button").stream()
                            .filter(javafx.scene.control.Button.class::isInstance)
                            .map(javafx.scene.control.Button.class::cast)
                            .toList();
            buttons.stream().filter(button -> button.getText().equals("+ Client"))
                    .findFirst().orElseThrow().fire();
            buttons.stream().filter(button -> button.getText().equals("+ Service"))
                    .findFirst().orElseThrow().fire();

            javafx.scene.layout.Pane canvas =
                    (javafx.scene.layout.Pane) root.lookup(".viz-scene");
            assertNotNull(canvas, "Canvas must exist");
            java.util.List<javafx.scene.layout.VBox> nodes = canvas.getChildren().stream()
                    .filter(javafx.scene.layout.VBox.class::isInstance)
                    .map(javafx.scene.layout.VBox.class::cast)
                    .toList();
            assertTrue(nodes.size() >= 2, "Должны быть добавлены два компонента");
            javafx.scene.layout.VBox first = nodes.get(0);
            double startX = first.getLayoutX();
            double startY = first.getLayoutY();

            fireMouse(first, javafx.scene.input.MouseEvent.MOUSE_PRESSED, 20, 20);
            fireMouse(first, javafx.scene.input.MouseEvent.MOUSE_DRAGGED, 130, 140);
            fireMouse(first, javafx.scene.input.MouseEvent.MOUSE_RELEASED, 130, 140);

            assertTrue(first.getLayoutX() > startX,
                    "Перетаскивание должно сдвигать компонент по X: " + startX + " -> " + first.getLayoutX());
            assertTrue(first.getLayoutY() > startY,
                    "Перетаскивание должно сдвигать компонент по Y: " + startY + " -> " + first.getLayoutY());
        });
    }

    @Test
    @Timeout(90)
    void architectureStudioRenamesComponent() throws Exception {
        assumeDisplay();
        ensureToolkit();
        ContentRepository content = ContentRepository.loadDefault();
        ProgressService progress = new ProgressService(new ProgressStore(temp.resolve("rename")), content);
        AppContext context = new AppContext(content, progress,
                new SolutionRunner(temp.resolve("rename-runner")), temp.resolve("rename"));

        onFx(() -> {
            org.example.interviewlab.systemdesign.ArchitectureStudio studio =
                    new org.example.interviewlab.systemdesign.ArchitectureStudio(
                            context, new org.example.interviewlab.navigation.Navigator(context), null);
            javafx.scene.Node root = studio.build();
            new javafx.scene.Scene((javafx.scene.Parent) root, 1400, 900);
            root.applyCss();
            ((javafx.scene.Parent) root).layout();

            javafx.scene.control.Button add = root.lookupAll(".button").stream()
                    .filter(javafx.scene.control.Button.class::isInstance)
                    .map(javafx.scene.control.Button.class::cast)
                    .filter(button -> button.getText().equals("+ Service"))
                    .findFirst().orElseThrow();
            add.fire();

            javafx.scene.control.TextField name = root.lookupAll(".text-field").stream()
                    .filter(javafx.scene.control.TextField.class::isInstance)
                    .map(javafx.scene.control.TextField.class::cast)
                    .filter(field -> "Название компонента".equals(field.getPromptText()))
                    .findFirst().orElseThrow();
            name.setText("Order Service");
            name.fireEvent(new javafx.event.ActionEvent());

            boolean renamed = root.lookupAll(".label").stream()
                    .filter(javafx.scene.control.Label.class::isInstance)
                    .map(javafx.scene.control.Label.class::cast)
                    .anyMatch(label -> "Order Service".equals(label.getText()));
            assertTrue(renamed, "Компонент должен переименовываться через инспектор");
        });
    }

    @Test
    @Timeout(90)
    void architectureStudioLoadsExampleTemplate() throws Exception {
        assumeDisplay();
        ensureToolkit();
        ContentRepository content = ContentRepository.loadDefault();
        ProgressService progress = new ProgressService(new ProgressStore(temp.resolve("template")), content);
        AppContext context = new AppContext(content, progress,
                new SolutionRunner(temp.resolve("template-runner")), temp.resolve("template"));

        onFx(() -> {
            org.example.interviewlab.systemdesign.ArchitectureStudio studio =
                    new org.example.interviewlab.systemdesign.ArchitectureStudio(
                            context, new org.example.interviewlab.navigation.Navigator(context), null);
            javafx.scene.Node root = studio.build();
            new javafx.scene.Scene((javafx.scene.Parent) root, 1400, 900);
            root.applyCss();
            ((javafx.scene.Parent) root).layout();
            javafx.scene.control.MenuButton templates =
                    root.lookupAll(".menu-button").stream()
                            .filter(javafx.scene.control.MenuButton.class::isInstance)
                            .map(javafx.scene.control.MenuButton.class::cast)
                            .filter(button -> "Шаблоны".equals(button.getText()))
                            .findFirst().orElseThrow();
            templates.getItems().get(0).fire();
            javafx.scene.layout.Pane canvas =
                    (javafx.scene.layout.Pane) root.lookup(".viz-scene");
            long nodes = canvas.getChildren().stream()
                    .filter(javafx.scene.layout.VBox.class::isInstance)
                    .count();
            assertTrue(nodes >= 5, "Шаблон должен добавить компоненты, найдено: " + nodes);
        });
    }

    @Test
    @Timeout(90)
    void architectureStudioTogglesGrid() throws Exception {
        assumeDisplay();
        ensureToolkit();
        ContentRepository content = ContentRepository.loadDefault();
        ProgressService progress = new ProgressService(new ProgressStore(temp.resolve("grid")), content);
        AppContext context = new AppContext(content, progress,
                new SolutionRunner(temp.resolve("grid-runner")), temp.resolve("grid"));

        onFx(() -> {
            org.example.interviewlab.systemdesign.ArchitectureStudio studio =
                    new org.example.interviewlab.systemdesign.ArchitectureStudio(
                            context, new org.example.interviewlab.navigation.Navigator(context), null);
            javafx.scene.Node root = studio.build();
            new javafx.scene.Scene((javafx.scene.Parent) root, 1400, 900);
            root.applyCss();
            ((javafx.scene.Parent) root).layout();

            javafx.scene.Node grid = root.lookup("#studio-grid");
            javafx.scene.control.CheckBox toggle =
                    (javafx.scene.control.CheckBox) root.lookup("#studio-grid-toggle");
            assertNotNull(grid, "Сетка должна существовать");
            assertNotNull(toggle, "Переключатель сетки должен существовать");
            assertTrue(grid.isVisible(), "Сетка включена по умолчанию");
            javafx.scene.Node canvas = root.lookup(".viz-scene");
            javafx.scene.Node inspector = root.lookup("#studio-inspector");
            assertNotNull(inspector, "Инспектор должен быть в сцене");
            assertTrue(inspector.localToScene(inspector.getBoundsInLocal()).getMinX()
                            > canvas.localToScene(canvas.getBoundsInLocal()).getMinX(),
                    "Инспектор должен находиться справа от холста");
            toggle.setSelected(false);
            assertTrue(!grid.isVisible(), "Сетка должна выключаться");
            toggle.setSelected(true);
            assertTrue(grid.isVisible(), "Сетка должна включаться обратно");
        });
    }

    private static void fireMouse(javafx.scene.Node node,
                                  javafx.event.EventType<javafx.scene.input.MouseEvent> type,
                                  double x, double y) {
        javafx.scene.input.MouseEvent event = new javafx.scene.input.MouseEvent(
                type, x, y, x, y, javafx.scene.input.MouseButton.PRIMARY, 1,
                false, false, false, false, true, false, false, true, false, false, null);
        javafx.event.Event.fireEvent(node, event);
    }

    // ------------------------------------------------------------------ JavaFX helpers

    private static void assumeDisplay() {
        Assumptions.assumeFalse(java.awt.GraphicsEnvironment.isHeadless(),
                "UI smoke test требует графическую сессию");
    }

    private static void ensureToolkit() {
        try {
            Platform.startup(() -> {
            });
        } catch (IllegalStateException alreadyRunning) {
            // toolkit is initialized once per JVM
        } catch (Throwable unavailable) {
            Assumptions.abort("JavaFX toolkit недоступен: " + unavailable.getMessage());
        }
    }

    @FunctionalInterface
    private interface FxTask {
        void run() throws Exception;
    }

    private static void onFx(FxTask task) throws Exception {
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                task.run();
            } catch (Throwable error) {
                failure.set(error);
            } finally {
                done.countDown();
            }
        });
        assertTrue(done.await(45, TimeUnit.SECONDS), "FX-задача не завершилась");
        if (failure.get() != null) {
            throw new AssertionError("Ошибка на JavaFX-потоке: " + failure.get(), failure.get());
        }
    }

    private static <T> T onFxGet(java.util.concurrent.Callable<T> task) throws Exception {
        AtomicReference<T> value = new AtomicReference<>();
        onFx(() -> value.set(task.call()));
        assertNotNull(value.get(), "FX-задача не вернула значение");
        return value.get();
    }

    private static void await(BooleanSupplier condition, int seconds, String message)
            throws InterruptedException {
        long deadline = System.currentTimeMillis() + seconds * 1000L;
        while (System.currentTimeMillis() < deadline) {
            if (condition.getAsBoolean()) {
                return;
            }
            Thread.sleep(80);
        }
        assertTrue(condition.getAsBoolean(), message);
    }
}
