package org.example.interviewlab.algorithms;

import org.example.interviewlab.stepengine.RecordedAlgorithm;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.visualization.Scene;

import java.util.List;
import java.util.function.Function;

/**
 * Base class that turns a {@code input -> trace} function into the {@link Visualizer} contract.
 */
public abstract class AbstractVisualizer implements Visualizer {

    private final RecordedAlgorithm<String, Scene> engine;

    protected AbstractVisualizer() {
        Function<String, List<Step<Scene>>> tracer = this::trace;
        this.engine = new RecordedAlgorithm<>(tracer);
    }

    /**
     * Runs the real algorithm and records every state. Must be side-effect free.
     */
    protected abstract List<Step<Scene>> trace(String input) throws VisualizerInputException;

    @Override
    public final void initialize(String input) {
        engine.initialize(input == null || input.isBlank() ? defaultInput() : input);
    }

    @Override
    public final boolean hasNextStep() {
        return engine.hasNextStep();
    }

    @Override
    public final Scene nextStep() {
        return engine.nextStep();
    }

    @Override
    public final Scene previousStep() {
        return engine.previousStep();
    }

    @Override
    public final Scene currentState() {
        return engine.currentState();
    }

    @Override
    public final void reset() {
        engine.reset();
    }

    @Override
    public final boolean hasPreviousStep() {
        return engine.hasPreviousStep();
    }

    @Override
    public final int currentIndex() {
        return engine.currentIndex();
    }

    @Override
    public final int totalSteps() {
        return engine.totalSteps();
    }

    @Override
    public final Step<Scene> currentStep() {
        return engine.currentStep();
    }

    @Override
    public final List<Step<Scene>> history() {
        return engine.history();
    }

    /**
     * Thrown for malformed user input; the message is shown to the learner.
     */
    public static final class VisualizerInputException extends IllegalArgumentException {
        public VisualizerInputException(String message) {
            super(message);
        }
    }
}
