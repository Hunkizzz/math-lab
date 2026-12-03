package org.example.interviewlab.ui;

import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.TextFlow;

import java.util.List;

/**
 * Small factory helpers that keep view code focused on content instead of boilerplate.
 */
public final class Ui {

    public static final String STYLESHEET_BASE = resource("/css/base.css");
    public static final String STYLESHEET_DARK = resource("/css/dark.css");
    public static final String STYLESHEET_LIGHT = resource("/css/light.css");

    private Ui() {
    }

    public static String resource(String path) {
        var url = Ui.class.getResource(path);
        if (url == null) {
            throw new IllegalStateException("Missing resource: " + path);
        }
        return url.toExternalForm();
    }

    // ---------------------------------------------------------------- layout

    public static HBox hbox(double spacing, Node... nodes) {
        HBox box = new HBox(spacing, nodes);
        box.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        return box;
    }

    public static VBox vbox(double spacing, Node... nodes) {
        return new VBox(spacing, nodes);
    }

    public static VBox page(Node... nodes) {
        VBox box = new VBox(14, nodes);
        box.setMinWidth(0);
        box.getStyleClass().add("page");
        return box;
    }

    public static VBox card(Node... nodes) {
        VBox box = new VBox(8, nodes);
        box.setMinWidth(0);
        box.getStyleClass().add("card");
        return box;
    }

    public static VBox cardFlat(Node... nodes) {
        VBox box = new VBox(6, nodes);
        box.getStyleClass().add("card-flat");
        return box;
    }

    public static Region spacer() {
        Region region = new Region();
        HBox.setHgrow(region, Priority.ALWAYS);
        VBox.setVgrow(region, Priority.ALWAYS);
        return region;
    }

    public static Region hSpacer() {
        Region region = new Region();
        HBox.setHgrow(region, Priority.ALWAYS);
        return region;
    }

    public static Region divider() {
        Region region = new Region();
        region.getStyleClass().add("dim-separator");
        return region;
    }

    public static Separator separator() {
        Separator separator = new Separator(Orientation.HORIZONTAL);
        return separator;
    }

    public static ScrollPane scroll(Node content) {
        ScrollPane pane = new ScrollPane(content);
        pane.setFitToWidth(true);
        pane.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        pane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        pane.getStyleClass().add("transparent-scroll");
        if (content instanceof Region region) {
            region.setMinWidth(0);
        }
        return pane;
    }

    public static ScrollPane scrollBoth(Node content) {
        ScrollPane pane = new ScrollPane(content);
        pane.setFitToWidth(false);
        pane.setFitToHeight(false);
        pane.setPannable(true);
        return pane;
    }

    // ---------------------------------------------------------------- text

    public static Label label(String text) {
        Label label = new Label(text);
        configureLabel(label);
        installCopyMenu(label);
        return label;
    }

    public static Label label(String text, String... styleClasses) {
        Label label = new Label(text);
        label.getStyleClass().addAll(styleClasses);
        configureLabel(label);
        installCopyMenu(label);
        return label;
    }

    private static void configureLabel(Label label) {
        // Never show "..." for UI text: wrap long labels instead of truncating them.
        label.setTextOverrun(javafx.scene.control.OverrunStyle.CLIP);
        if (label.getText() != null && label.getText().length() > 34) {
            label.setWrapText(true);
            label.setMaxWidth(Double.MAX_VALUE);
            label.setMinWidth(0);
        }
    }

    /**
     * Right-click "Копировать" on labels: JavaFX labels are not selectable by default.
     */
    private static void installCopyMenu(Label label) {
        if (label.getContextMenu() != null) {
            return;
        }
        javafx.scene.control.MenuItem copy = new javafx.scene.control.MenuItem("Копировать");
        copy.setOnAction(event -> copyToClipboard(label.getText()));
        label.setContextMenu(new javafx.scene.control.ContextMenu(copy));
    }

    public static javafx.scene.control.Button copyButton(java.util.function.Supplier<String> text) {
        javafx.scene.control.Button button = small("Копировать", () -> copyToClipboard(text.get()));
        button.setFocusTraversable(false);
        return button;
    }

    public static void copyToClipboard(String text) {
        javafx.scene.input.ClipboardContent content = new javafx.scene.input.ClipboardContent();
        content.putString(text == null ? "" : text);
        javafx.scene.input.Clipboard.getSystemClipboard().setContent(content);
    }

    public static Label title(String text) {
        return label(text, "section-heading");
    }

    public static Label sub(String text) {
        return label(text, "section-sub");
    }

    public static Label muted(String text) {
        return label(text, "muted");
    }

    public static Label mono(String text) {
        return label(text, "mono");
    }

    public static Label chip(String text, String... variants) {
        Label label = new Label(text);
        label.getStyleClass().add("chip");
        label.getStyleClass().addAll(variants);
        return label;
    }

    public static TextFlow textFlow(String text) {
        TextFlow flow = new TextFlow();
        MarkdownView.fillInline(flow, text);
        return flow;
    }

    public static Node marked(String markdown) {
        return new MarkdownView(markdown);
    }

    // ---------------------------------------------------------------- controls

    public static Button button(String text) {
        Button button = new Button(text);
        configureButton(button);
        return button;
    }

    public static Button button(String text, Runnable action) {
        Button button = new Button(text);
        configureButton(button);
        button.setOnAction(event -> action.run());
        return button;
    }

    private static void configureButton(Button button) {
        button.setTextOverrun(javafx.scene.control.OverrunStyle.CLIP);
        if (button.getText() != null && button.getText().length() > 18) {
            button.setWrapText(true);
        }
    }

    public static Button primary(String text, Runnable action) {
        Button button = button(text, action);
        button.getStyleClass().add("primary");
        return button;
    }

    public static Button ghost(String text, Runnable action) {
        Button button = button(text, action);
        button.getStyleClass().add("ghost");
        return button;
    }

    public static Button small(String text, Runnable action) {
        Button button = button(text, action);
        button.getStyleClass().add("small-btn");
        return button;
    }

    public static ProgressBar progress(double fraction) {
        ProgressBar bar = new ProgressBar(Math.max(0, Math.min(1, fraction)));
        bar.setMaxWidth(Double.MAX_VALUE);
        return bar;
    }

    public static VBox stat(String value, String caption) {
        VBox box = new VBox(1, label(value, "stat-value"), label(caption, "stat-label"));
        box.setMinWidth(90);
        return box;
    }

    public static HBox levelBadge(int level) {
        Label badge = label("L" + level, "badge-level");
        badge.setStyle("-fx-background-color: " + levelColor(level) + "; -fx-text-fill: " + levelTextColor(level) + ";");
        return new HBox(badge);
    }

    public static String levelColor(int level) {
        return switch (level) {
            case 1 -> "#4ad08a";
            case 2 -> "#4cc2ff";
            case 3 -> "#b18cff";
            case 4 -> "#f0b429";
            default -> "#ff6b6b";
        };
    }

    public static String levelTextColor(int level) {
        return level <= 2 ? "#04121b" : "#0b0e13";
    }

    // ---------------------------------------------------------------- theming

    public static void applyTheme(Scene scene, Theme theme) {
        scene.getStylesheets().setAll(
                STYLESHEET_BASE,
                theme == Theme.LIGHT ? STYLESHEET_LIGHT : STYLESHEET_DARK);
    }

    public static void style(Node node, String... classes) {
        node.getStyleClass().addAll(classes);
    }

    public static void setAll(Pane pane, Node... nodes) {
        pane.getChildren().setAll(nodes);
    }

    public static void padding(Node node, double top, double right, double bottom, double left) {
        if (node instanceof Region region) {
            region.setPadding(new Insets(top, right, bottom, left));
        }
    }

    public static List<Node> nodes(Node... nodes) {
        return List.of(nodes);
    }

    public static String plural(int count, String one, String few, String many) {
        int mod100 = count % 100;
        int mod10 = count % 10;
        if (mod100 >= 11 && mod100 <= 14) {
            return many;
        }
        if (mod10 == 1) {
            return one;
        }
        if (mod10 >= 2 && mod10 <= 4) {
            return few;
        }
        return many;
    }
}
