package org.example.interviewlab.stepengine;

import java.util.List;

/**
 * Contract for anything that can be executed one step at a time.
 *
 * <p>The six methods below are the original contract requested by the product spec. The
 * default methods add the richer metadata the UI needs (step titles, explanations, counters)
 * without forcing simple algorithms to implement trace bookkeeping themselves.</p>
 *
 * @param <I> input type
 * @param <S> visual state type
 */
public interface StepwiseAlgorithm<I, S> {

    void initialize(I input);

    boolean hasNextStep();

    S nextStep();

    S previousStep();

    S currentState();

    void reset();

    // ------------------------------------------------------------- extended contract

    default boolean hasPreviousStep() {
        return currentIndex() > 0;
    }

    default int currentIndex() {
        return 0;
    }

    default int totalSteps() {
        return 1;
    }

    default boolean isAtEnd() {
        return !hasNextStep();
    }

    default Step<S> currentStep() {
        throw new UnsupportedOperationException("This algorithm does not expose step metadata");
    }

    default List<Step<S>> history() {
        return List.of();
    }

    /**
     * Moves one step forward and returns the full step record.
     */
    default Step<S> advance() {
        nextStep();
        return currentStep();
    }

    /**
     * Moves one step back and returns the full step record.
     */
    default Step<S> back() {
        previousStep();
        return currentStep();
    }

    /**
     * Jumps to an absolute step. Implementations may override with an O(1) version.
     */
    default void seek(int index) {
        int target = Math.max(0, Math.min(index, totalSteps() - 1));
        reset();
        while (currentIndex() < target && hasNextStep()) {
            nextStep();
        }
    }
}
