package org.example.interviewlab.algorithms;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.example.interviewlab.AppContext;
import org.example.interviewlab.ui.Ui;

/**
 * Dedicated page for one visualiser: description, caveats and the interactive pane.
 */
public final class VisualizerWorkspace {

    private final String visualizerId;
    private final AppContext context;

    public VisualizerWorkspace(String visualizerId, AppContext context) {
        this.visualizerId = visualizerId;
        this.context = context;
    }

    public Node build() {
        Visualizer prototype = Visualizers.create(visualizerId);

        HBox titleRow = new HBox(10,
                Ui.levelBadge(prototype.level()),
                Ui.label(prototype.title(), "h1"));
        titleRow.setAlignment(Pos.CENTER_LEFT);

        var summary = Ui.label(prototype.summary(), "muted");
        summary.setWrapText(true);
        summary.setMaxWidth(Double.MAX_VALUE);

        HBox meta = new HBox(8, Ui.chip(prototype.category(), "accent"),
                Ui.chip("Сложность: " + prototype.complexity()));
        meta.setAlignment(Pos.CENTER_LEFT);

        var caveat = Ui.label("⚠ " + prototype.caveat(), "warn-text", "small");
        caveat.setWrapText(true);
        caveat.setMaxWidth(Double.MAX_VALUE);

        VisualizerPane pane = new VisualizerPane(visualizerId, context);
        VBox.setVgrow(pane, Priority.ALWAYS);

        VBox header = new VBox(6, titleRow, summary, meta, caveat);
        header.setPadding(new Insets(16, 18, 10, 18));
        header.setMaxWidth(860);
        summary.setMaxWidth(840);
        caveat.setMaxWidth(840);

        BorderPane root = new BorderPane();
        root.setTop(header);
        javafx.scene.control.ScrollPane paneScroll = new javafx.scene.control.ScrollPane(pane);
        paneScroll.setFitToWidth(true);
        paneScroll.setFitToHeight(false);
        paneScroll.setPannable(true);
        paneScroll.setVbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.AS_NEEDED);
        paneScroll.setHbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.AS_NEEDED);
        paneScroll.setMinWidth(0);
        root.setCenter(paneScroll);
        BorderPane.setMargin(paneScroll, new Insets(0, 18, 14, 18));
        pane.start();
        javafx.application.Platform.runLater(() -> paneScroll.setVvalue(0));
        return root;
    }
}
