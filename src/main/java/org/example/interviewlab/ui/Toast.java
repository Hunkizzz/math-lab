package org.example.interviewlab.ui;

import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

/**
 * Non-blocking in-app notification shown in the shell overlay.
 */
public final class Toast {

    private Toast() {
    }

    public static void show(StackPane host, String message) {
        if (host == null || message == null || message.isBlank()) {
            return;
        }
        Label label = new Label(message);
        label.setWrapText(true);
        HBox box = new HBox(label);
        box.getStyleClass().add("toast");
        box.setMaxWidth(520);
        box.setAlignment(Pos.CENTER_LEFT);
        StackPane.setAlignment(box, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(box, new Insets(0, 24, 24, 0));
        host.getChildren().add(box);

        FadeTransition in = new FadeTransition(Duration.millis(150), box);
        in.setFromValue(0);
        in.setToValue(1);
        PauseTransition stay = new PauseTransition(Duration.millis(2300));
        FadeTransition out = new FadeTransition(Duration.millis(350), box);
        out.setFromValue(1);
        out.setToValue(0);
        SequentialTransition sequence = new SequentialTransition(in, stay, out);
        sequence.setOnFinished(event -> host.getChildren().remove(box));
        sequence.play();
    }
}
