package org.example.interviewlab.visualization;

import javafx.geometry.Pos;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

/**
 * Hosts the renderer output for one {@link Scene}, with scrolling for large structures.
 */
public final class SceneView extends StackPane {

    private final StackPane holder = new StackPane();
    private final ScrollPane scroller;

    public SceneView() {
        getStyleClass().add("viz-scene");
        setMinHeight(220);
        // Allow the pane to shrink: the inner scroll pane must not force the whole workspace
        // wider than the window (otherwise controls on the right become unreachable).
        setMinWidth(0);
        holder.setMinWidth(0);
        holder.setAlignment(Pos.TOP_LEFT);
        scroller = new ScrollPane(holder);
        scroller.setFitToWidth(true);
        scroller.setFitToHeight(true);
        scroller.setPannable(true);
        scroller.setMinWidth(0);
        scroller.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroller.getStyleClass().add("transparent-scroll");
        getChildren().add(scroller);
    }

    public void show(Scene scene) {
        holder.getChildren().setAll(scene == null ? new Region() : SceneRenderers.render(scene));
    }

    public void clear() {
        holder.getChildren().clear();
    }
}
