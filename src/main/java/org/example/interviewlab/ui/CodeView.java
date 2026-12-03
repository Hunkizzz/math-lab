package org.example.interviewlab.ui;

import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;

/**
 * Line-numbered, read-only code view with a single highlighted line.
 */
public final class CodeView extends VBox {

    private final List<HBox> rows = new ArrayList<>();

    public CodeView(String code) {
        getStyleClass().add("code-view");
        setFillWidth(true);
        String[] lines = (code == null ? "" : code.replace("\t", "    ")).split("\n", -1);
        int width = Math.max(2, String.valueOf(lines.length).length());
        for (int i = 0; i < lines.length; i++) {
            Label number = new Label(String.format("%" + width + "d", i + 1));
            number.getStyleClass().add("code-line-number");
            number.setMinWidth(Region.USE_PREF_SIZE);
            number.setMinHeight(17);

            Label text = new Label(lines[i].isEmpty() ? " " : lines[i]);
            text.getStyleClass().add("code-line");
            text.setMinWidth(Region.USE_PREF_SIZE);
            text.setMinHeight(17);

            HBox row = new HBox(number, text);
            row.setMaxWidth(Region.USE_PREF_SIZE);
            rows.add(row);
            getChildren().add(row);
        }
    }

    public static ScrollPane scrolled(String code) {
        CodeView view = new CodeView(code);
        ScrollPane pane = new ScrollPane(view);
        pane.setFitToWidth(false);
        pane.setFitToHeight(true);
        pane.setPannable(true);
        pane.setPrefHeight(Math.min(460, 24 + view.lineCount() * 17));
        HBox.setHgrow(pane, Priority.ALWAYS);
        return pane;
    }

    /**
     * Highlights a zero-based line; pass a negative value to clear the highlight.
     */
    public void highlight(int zeroBasedLine) {
        for (int i = 0; i < rows.size(); i++) {
            HBox row = rows.get(i);
            boolean active = i == zeroBasedLine;
            if (active && !row.getStyleClass().contains("code-line-active")) {
                row.getStyleClass().add("code-line-active");
            } else if (!active) {
                row.getStyleClass().remove("code-line-active");
            }
        }
    }

    public int lineCount() {
        return rows.size();
    }
}
