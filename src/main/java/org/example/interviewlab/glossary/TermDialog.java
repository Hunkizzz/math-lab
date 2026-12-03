package org.example.interviewlab.glossary;

import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.VBox;
import org.example.interviewlab.navigation.NavigationBus;

/**
 * Definition popup for an in-text term; optionally jumps to a related topic.
 */
public final class TermDialog {

    private TermDialog() {
    }

    public static void show(Glossary.Entry entry) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Термин: " + entry.term());
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        Label title = new Label(entry.term());
        title.getStyleClass().add("h1");
        TextArea definition = new TextArea(entry.definition());
        definition.setEditable(false);
        definition.setWrapText(true);
        definition.setPrefRowCount(5);
        definition.getStyleClass().add("copyable-text");

        VBox content = new VBox(10, title, definition);
        content.setPrefWidth(460);
        content.setPadding(new javafx.geometry.Insets(6));

        if (entry.topicId() != null && !entry.topicId().isBlank()) {
            ButtonType open = new ButtonType("Открыть тему", ButtonType.OK.getButtonData());
            dialog.getDialogPane().getButtonTypes().add(open);
            var button = dialog.getDialogPane().lookupButton(open);
            button.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
                dialog.close();
                NavigationBus.navigate("topics/" + entry.topicId());
                event.consume();
            });
        }
        ButtonType copy = new ButtonType("Копировать", ButtonType.APPLY.getButtonData());
        dialog.getDialogPane().getButtonTypes().add(copy);
        dialog.getDialogPane().lookupButton(copy).addEventFilter(
                javafx.event.ActionEvent.ACTION, event -> {
                    ClipboardContent clipboard = new ClipboardContent();
                    clipboard.putString(entry.term() + ": " + entry.definition());
                    Clipboard.getSystemClipboard().setContent(clipboard);
                });

        dialog.getDialogPane().setContent(content);
        dialog.showAndWait();
    }
}
