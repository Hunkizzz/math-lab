package org.example.interviewlab;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;
import org.example.interviewlab.navigation.ShellController;
import org.example.interviewlab.ui.Theme;
import org.example.interviewlab.ui.ThemeManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * JavaFX application bootstrap.
 */
public class InterviewLabApplication extends Application {

    private static final Logger log = LoggerFactory.getLogger(InterviewLabApplication.class);

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        try {
            AppContext context = AppContext.create();
            Theme theme = Theme.fromId(context.progress().state().theme);
            ThemeManager.set(theme);

            ShellController shell = new ShellController(context);
            Parent root = shell.load();

            javafx.stage.Screen screen = javafx.stage.Screen.getPrimary();
            javafx.geometry.Rectangle2D bounds = screen.getVisualBounds();
            // On this platform Scene units map to physical pixels while the screen reports a
            // UI scale, so divide by it to get a window that actually fits the display.
            double scale = Math.max(1.0, screen.getOutputScaleX());
            double availableWidth = bounds.getWidth() / scale;
            double availableHeight = bounds.getHeight() / scale;
            double width = Math.min(1320, availableWidth * 0.95);
            double height = Math.min(880, availableHeight * 0.94);

            Scene scene = new Scene(root, width, height);
            ThemeManager.apply(scene);
            stage.setScene(scene);
            stage.setTitle("Java Interview Lab — Senior / Architect preparation");
            stage.setMinWidth(Math.min(900, availableWidth * 0.85));
            stage.setMinHeight(Math.min(600, availableHeight * 0.85));
            stage.setX(Math.max(0, (availableWidth - width) / 2));
            stage.setY(Math.max(0, (availableHeight - height) / 2));
            stage.setMaximized(false);
            stage.show();
            // This window manager sizes the stage in physical pixels while JavaFX lays the scene
            // out in scaled units. Expand the stage so the whole scene is visible.
            if (scale > 1.01) {
                stage.setWidth(Math.min(bounds.getWidth(), width * scale + 18));
                stage.setHeight(Math.min(bounds.getHeight(), height * scale + 44));
            }
            log.info("UI: screen bounds={}x{} visual={}x{} scaleX={} scaleY={} stage={}x{} scene={}x{}",
                    Math.round(javafx.stage.Screen.getPrimary().getBounds().getWidth()),
                    Math.round(javafx.stage.Screen.getPrimary().getBounds().getHeight()),
                    Math.round(bounds.getWidth()), Math.round(bounds.getHeight()),
                    javafx.stage.Screen.getPrimary().getOutputScaleX(),
                    javafx.stage.Screen.getPrimary().getOutputScaleY(),
                    Math.round(stage.getWidth()), Math.round(stage.getHeight()),
                    Math.round(scene.getWidth()), Math.round(scene.getHeight()));

            if (System.getProperty("interviewlab.selftest") != null) {
                // Headless-ish smoke check used by the build: the window is created, laid out and
                // closed automatically so `./gradlew run -Pselftest` can verify startup.
                javafx.animation.PauseTransition close =
                        new javafx.animation.PauseTransition(javafx.util.Duration.seconds(2.5));
                close.setOnFinished(event -> {
                    log.info("Self-test: UI started successfully, closing.");
                    Platform.exit();
                });
                close.play();
            }
        } catch (Throwable error) {
            log.error("Не удалось запустить приложение", error);
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Java Interview Lab");
            alert.setHeaderText("Приложение не запустилось");
            alert.setContentText(error.getClass().getSimpleName() + ": " + error.getMessage());
            alert.showAndWait();
            Platform.exit();
        }
    }
}
