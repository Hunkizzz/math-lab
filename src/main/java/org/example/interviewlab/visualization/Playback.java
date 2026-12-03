package org.example.interviewlab.visualization;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.util.Duration;
import org.example.interviewlab.stepengine.StepwiseAlgorithm;

/**
 * Drives automatic stepping on the JavaFX thread.
 *
 * <p>The algorithm itself never computes during playback: the trace is already built. This keeps
 * the animation smooth and guarantees that playback and manual stepping share one code path.</p>
 */
public final class Playback {

    private final StepwiseAlgorithm<?, ?> algorithm;
    private final Runnable onStep;
    private final Timeline timeline;
    private final BooleanProperty running = new SimpleBooleanProperty(false);

    public Playback(StepwiseAlgorithm<?, ?> algorithm, Runnable onStep) {
        this(algorithm, onStep, 620);
    }

    public Playback(StepwiseAlgorithm<?, ?> algorithm, Runnable onStep, int intervalMillis) {
        this.algorithm = algorithm;
        this.onStep = onStep;
        this.timeline = new Timeline(new KeyFrame(Duration.millis(intervalMillis), event -> tick()));
        this.timeline.setCycleCount(Timeline.INDEFINITE);
        this.running.addListener((obs, was, isRunning) -> {
            if (isRunning) {
                timeline.play();
            } else {
                timeline.stop();
            }
        });
    }

    private void tick() {
        if (algorithm.hasNextStep()) {
            algorithm.nextStep();
            onStep.run();
        } else {
            pause();
        }
    }

    public void play() {
        if (algorithm.hasNextStep()) {
            running.set(true);
        }
    }

    public void pause() {
        running.set(false);
    }

    public void toggle() {
        if (running.get()) {
            pause();
        } else {
            play();
        }
    }

    public void stop() {
        pause();
        timeline.stop();
    }

    public boolean isRunning() {
        return running.get();
    }

    public BooleanProperty runningProperty() {
        return running;
    }

    public void setIntervalMillis(int millis) {
        timeline.getKeyFrames().setAll(new KeyFrame(Duration.millis(Math.max(80, millis)), event -> tick()));
        if (running.get()) {
            timeline.playFromStart();
        }
    }
}
