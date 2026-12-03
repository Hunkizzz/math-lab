package org.example.interviewlab.math.ui;

import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import org.example.interviewlab.ui.Ui;

/**
 * Shared controls and formatting for mathematics panels.
 */
public final class MathWidgets {

    private MathWidgets() {
    }

    public static javafx.scene.control.TextField field(String prompt, String value) {
        javafx.scene.control.TextField field = new javafx.scene.control.TextField(value);
        field.setPromptText(prompt);
        field.setPrefColumnCount(18);
        field.setTooltip(new javafx.scene.control.Tooltip(prompt));
        return field;
    }

    public static javafx.scene.control.TextArea area(int rows, String value) {
        javafx.scene.control.TextArea area = new javafx.scene.control.TextArea(value);
        area.setPrefRowCount(rows);
        area.setWrapText(true);
        area.getStyleClass().add("mono");
        return area;
    }

    public static javafx.scene.control.TextArea output(int rows) {
        javafx.scene.control.TextArea area = new javafx.scene.control.TextArea();
        area.setEditable(false);
        area.setWrapText(true);
        area.setPrefRowCount(rows);
        area.getStyleClass().add("mono");
        return area;
    }

    public static javafx.scene.layout.HBox row(String label, Node... nodes) {
        javafx.scene.layout.HBox box = new javafx.scene.layout.HBox(8);
        box.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        Label name = Ui.label(label, "small");
        name.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        box.getChildren().add(name);
        box.getChildren().addAll(nodes);
        return box;
    }

    public static VBox section(String title, Node... nodes) {
        VBox box = Ui.card();
        box.setMinWidth(0);
        box.getChildren().add(Ui.label(title, "h2"));
        box.getChildren().addAll(nodes);
        return box;
    }

    public static Label status() {
        Label label = new Label();
        label.setWrapText(true);
        label.setTextOverrun(javafx.scene.control.OverrunStyle.CLIP);
        label.getStyleClass().addAll("small", "muted");
        return label;
    }

    public static String matrix(org.example.interviewlab.math.core.RMatrix matrix) {
        return matrix.toString();
    }

    public static javafx.scene.layout.FlowPane buttons(Node... nodes) {
        return flowButtons(nodes);
    }

    /**
     * Wrapping toolbar: unlike HBox, it never truncates long action labels.
     */
    public static javafx.scene.layout.FlowPane flowButtons(Node... nodes) {
        javafx.scene.layout.FlowPane pane = new javafx.scene.layout.FlowPane(8, 8);
        pane.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        pane.getChildren().addAll(nodes);
        return pane;
    }

    public static javafx.scene.control.Button run(String text, Runnable action) {
        javafx.scene.control.Button button = Ui.primary(text, action);
        button.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        return button;
    }

    public static VBox card(String title, String subtitle) {
        VBox box = Ui.card();
        box.setMinWidth(0);
        box.getChildren().add(Ui.label(title, "h2"));
        if (subtitle != null && !subtitle.isBlank()) {
            Label label = Ui.label(subtitle, "muted", "small");
            label.setWrapText(true);
            label.setMaxWidth(Double.MAX_VALUE);
            label.setMinWidth(0);
            box.getChildren().add(label);
        }
        return box;
    }

    public static VBox page(String title, String subtitle, Node... content) {
        VBox page = Ui.page();
        page.setMinWidth(0);
        page.setMaxWidth(Double.MAX_VALUE);
        page.getChildren().add(Ui.label(title, "h1"));
        Label sub = Ui.label(subtitle, "muted");
        sub.setWrapText(true);
        sub.setMaxWidth(Double.MAX_VALUE);
        sub.setMinWidth(0);
        page.getChildren().add(sub);
        page.getChildren().addAll(content);
        return page;
    }

    /**
     * ScrollPane for math pages. The page itself controls its readable max width.
     */
    public static javafx.scene.control.ScrollPane scroll(Node content) {
        javafx.scene.control.ScrollPane pane = new javafx.scene.control.ScrollPane(content);
        pane.setMinWidth(0);
        pane.setMaxWidth(Double.MAX_VALUE);
        pane.setFitToWidth(true);
        pane.setHbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.NEVER);
        pane.setVbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.AS_NEEDED);
        pane.getStyleClass().add("transparent-scroll");
        if (content instanceof javafx.scene.layout.Region region) {
            region.setMinWidth(0);
            region.setMaxWidth(Double.MAX_VALUE);
            region.sceneProperty().addListener((observable, oldScene, scene) -> {
                region.prefWidthProperty().unbind();
                region.maxWidthProperty().unbind();
                if (scene == null) {
                    return;
                }
                javafx.beans.binding.DoubleBinding width =
                        javafx.beans.binding.Bindings.createDoubleBinding(
                                () -> Math.max(620, scene.getWidth() - 480),
                                scene.widthProperty());
                region.prefWidthProperty().bind(width);
                region.maxWidthProperty().bind(width);
            });
        }
        return pane;
    }

    public static void setResult(javafx.scene.control.TextArea area, String text) {
        area.setText(text);
    }

    public static VBox spacer() {
        VBox box = new VBox();
        VBox.setVgrow(box, javafx.scene.layout.Priority.ALWAYS);
        return box;
    }

    public static Label mono(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("mono");
        label.setPadding(new javafx.geometry.Insets(2, 0, 2, 0));
        label.setWrapText(true);
        label.setTextOverrun(javafx.scene.control.OverrunStyle.CLIP);
        return label;
    }
}
