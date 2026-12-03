package org.example.interviewlab.stepengine;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * A {@link StepwiseAlgorithm} backed by a pre-computed, immutable trace.
 *
 * <p>The algorithm runs to completion inside {@link #initialize(Object)} and records every
 * state. Navigation is then pure index movement over immutable snapshots, which makes backward
 * steps exact by construction and keeps heavy computation out of the JavaFX animation thread
 * (the UI calls {@code initialize} from a background task).</p>
 */
public final class RecordedAlgorithm<I, S> implements StepwiseAlgorithm<I, S> {

    private final Function<I, List<Step<S>>> tracer;
    private List<Step<S>> steps = List.of();
    private int index;

    public RecordedAlgorithm(Function<I, List<Step<S>>> tracer) {
        this.tracer = Objects.requireNonNull(tracer, "tracer");
    }

    @Override
    public void initialize(I input) {
        steps = List.copyOf(tracer.apply(input));
        if (steps.isEmpty()) {
            throw new IllegalStateException("Algorithm produced no steps");
        }
        index = 0;
    }

    @Override
    public boolean hasNextStep() {
        return index < steps.size() - 1;
    }

    @Override
    public S nextStep() {
        if (hasNextStep()) {
            index++;
        }
        return currentState();
    }

    @Override
    public S previousStep() {
        if (index > 0) {
            index--;
        }
        return currentState();
    }

    @Override
    public S currentState() {
        if (steps.isEmpty()) {
            throw new IllegalStateException("Call initialize(input) first");
        }
        return steps.get(index).state();
    }

    @Override
    public void reset() {
        index = 0;
    }

    @Override
    public boolean hasPreviousStep() {
        return index > 0;
    }

    @Override
    public int currentIndex() {
        return index;
    }

    @Override
    public int totalSteps() {
        return steps.size();
    }

    @Override
    public Step<S> currentStep() {
        return steps.get(index);
    }

    @Override
    public List<Step<S>> history() {
        return steps;
    }

    /**
     * Jumps to an absolute index (used by the step slider/history list).
     */
    public void seek(int newIndex) {
        if (steps.isEmpty()) {
            return;
        }
        index = Math.max(0, Math.min(steps.size() - 1, newIndex));
    }
}
