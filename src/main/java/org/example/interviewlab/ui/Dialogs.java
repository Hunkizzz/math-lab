package org.example.interviewlab.ui;

import javafx.scene.control.*;
import javafx.stage.Window;

import java.util.Optional;

/**
 * Themed modal dialogs.
 */
public final class Dialogs {

    private Dialogs() {
    }

    public static void info(String title, String message) {
        show(Alert.AlertType.INFORMATION, title, message);
    }

    public static void warn(String title, String message) {
        show(Alert.AlertType.WARNING, title, message);
    }

    public static void error(String title, String message) {
        show(Alert.AlertType.ERROR, title, message);
    }

    public static boolean confirm(String title, String message) {
        Alert alert = base(Alert.AlertType.CONFIRMATION, title);
        alert.setContentText(message);
        return alert.showAndWait().filter(button -> button == ButtonType.OK).isPresent();
    }

    public static Optional<String> textInput(String title, String prompt, String initial) {
        TextInputDialog dialog = new TextInputDialog(initial);
        dialog.setTitle(title);
        dialog.setHeaderText(null);
        dialog.setContentText(prompt);
        theme(dialog.getDialogPane());
        return dialog.showAndWait().map(String::strip).filter(value -> !value.isEmpty());
    }

    /**
     * Scrollable long text (compile errors, test output).
     */
    public static void longText(String title, String header, String content) {
        Alert alert = base(Alert.AlertType.INFORMATION, title);
        alert.setHeaderText(header);
        TextArea area = new TextArea(content);
        area.setEditable(false);
        area.setWrapText(false);
        area.setPrefRowCount(18);
        area.setPrefColumnCount(90);
        area.getStyleClass().add("mono");
        alert.getDialogPane().setContent(area);
        alert.showAndWait();
    }

    private static void show(Alert.AlertType type, String title, String message) {
        Alert alert = base(type, title);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private static Alert base(Alert.AlertType type, String title) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.initOwner(owner());
        theme(alert.getDialogPane());
        return alert;
    }

    private static void theme(DialogPane pane) {
        pane.getStylesheets().setAll(Ui.STYLESHEET_BASE,
                ThemeManager.current() == Theme.LIGHT ? Ui.STYLESHEET_LIGHT : Ui.STYLESHEET_DARK);
    }

    private static Window owner() {
        return Window.getWindows().stream()
                .filter(Window::isShowing)
                .filter(window -> window instanceof javafx.stage.Stage)
                .findFirst()
                .orElse(null);
    }
}
