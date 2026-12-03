package org.example.interviewlab.runner;

import java.util.List;

/**
 * Result of one code execution.
 *
 * @param compileError compilation diagnostics, or {@code null}
 * @param runtimeError process/reflection failure, or {@code null}
 * @param outcomes     per-test results
 * @param timedOut     true when the isolated process exceeded its budget
 * @param durationMs   wall-clock duration
 */
public record RunResult(
        String compileError,
        String runtimeError,
        List<TestOutcome> outcomes,
        boolean timedOut,
        long durationMs) {

    public RunResult {
        outcomes = outcomes == null ? List.of() : List.copyOf(outcomes);
    }

    public static RunResult compileError(String message) {
        return new RunResult(message, null, List.of(), false, 0);
    }

    public static RunResult runtimeError(String message) {
        return new RunResult(null, message, List.of(), false, 0);
    }

    public static RunResult timedOut(long durationMs) {
        return new RunResult(null, "Превышен лимит времени выполнения", List.of(), true, durationMs);
    }

    public boolean failed() {
        return compileError != null || runtimeError != null || timedOut || outcomes.stream().anyMatch(o -> !o.passed());
    }

    public boolean allPassed() {
        return compileError == null && runtimeError == null && !timedOut
                && !outcomes.isEmpty() && outcomes.stream().allMatch(TestOutcome::passed);
    }

    public int passedCount() {
        return (int) outcomes.stream().filter(TestOutcome::passed).count();
    }

    public int totalCount() {
        return outcomes.size();
    }

    public record TestOutcome(String name, boolean passed, String expected, String actual,
                              String error, boolean visible) {
    }
}
