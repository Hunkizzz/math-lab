package org.example.interviewlab.jdoc;

import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.TabPane;
import org.example.interviewlab.AppContext;
import org.example.interviewlab.content.ContentRepository;
import org.example.interviewlab.jdoc.engine.DocumentEngine;
import org.example.interviewlab.jdoc.engine.JDocActions;
import org.example.interviewlab.jdoc.ui.JDocStudioView;
import org.example.interviewlab.jdoc.ui.JDocView;
import org.example.interviewlab.navigation.Navigator;
import org.example.interviewlab.progress.ProgressService;
import org.example.interviewlab.progress.ProgressStore;
import org.example.interviewlab.runner.SolutionRunner;
import org.example.interviewlab.ui.ThemeManager;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.CleanupMode;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JDocUiSmokeTest {

    @TempDir(cleanup = CleanupMode.NEVER)
    Path temp;

    @Test
    @Timeout(60)
    void viewerBuildsWithExplorerTabsAndInspector() throws Exception {
        runOnFx(context -> {
            Parent root = (Parent) new JDocView(context, new Navigator(context)).build();
            Scene scene = new Scene(root, 1200, 800);
            ThemeManager.apply(scene);
            root.applyCss();
            root.layout();
            TabPane tabs = (TabPane) root.lookup("#jdoc-tabs");
            assertNotNull(tabs, "JDoc tabs");
            assertTrue(tabs.getTabs().size() >= 1, "initial document is open");
            assertNotNull(root.lookup("#jdoc-explorer"), "explorer");
            assertNotNull(root.lookup("#jdoc-inspector"), "inspector");
        });
    }

    @Test
    @Timeout(60)
    void studioSavesAValidNewDocument() throws Exception {
        runOnFx(context -> {
            DocumentEngine engine = new DocumentEngine(
                    JDocRepositories.create(context), JDocActions.empty());
            JDocStudioView studio = new JDocStudioView(context, engine, null, null);
            Parent root = (Parent) studio.build();
            Scene scene = new Scene(root, 1100, 800);
            ThemeManager.apply(scene);
            root.applyCss();
            root.layout();
            Button save = root.lookupAll(".button").stream()
                    .filter(Button.class::isInstance).map(Button.class::cast)
                    .filter(button -> "Сохранить".equals(button.getText()))
                    .findFirst().orElseThrow();
            save.fire();
            assertTrue(engine.documents().stream().anyMatch(descriptor -> !descriptor.readOnly()),
                    "user document should be persisted");
        });
    }

    private AppContext context() {
        ContentRepository content = ContentRepository.loadDefault();
        ProgressService progress = new ProgressService(
                new ProgressStore(temp.resolve("progress")), content);
        return new AppContext(content, progress, new SolutionRunner(temp.resolve("runner")), temp);
    }

    private void runOnFx(java.util.function.Consumer<AppContext> action) throws Exception {
        Assumptions.assumeFalse(java.awt.GraphicsEnvironment.isHeadless(), "display required");
        try {
            Platform.startup(() -> {
            });
        } catch (IllegalStateException ignored) {
        }
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                action.accept(context());
            } catch (Throwable error) {
                failure.set(error);
            } finally {
                done.countDown();
            }
        });
        assertTrue(done.await(45, TimeUnit.SECONDS));
        if (failure.get() != null) {
            throw new AssertionError(failure.get());
        }
    }
}
