package org.example.interviewlab.stepengine;

import java.util.*;

/**
 * Collects steps while an algorithm actually executes.
 *
 * <p>Algorithm implementations call {@link #var}, {@link #line}, {@link #call} and then
 * {@link #add} at every meaningful moment. Because the recorded state objects are immutable,
 * the resulting trace supports exact backward navigation.</p>
 */
public final class TraceBuilder<S> {

    private final List<Step<S>> steps = new ArrayList<>();
    private final Map<String, String> variables = new LinkedHashMap<>();
    private final Map<String, Integer> counters = new LinkedHashMap<>();
    private List<String> callStack = List.of();
    private int codeLine = -1;

    public TraceBuilder<S> var(String name, Object value) {
        variables.put(name, value == null ? "null" : String.valueOf(value));
        return this;
    }

    public TraceBuilder<S> vars(Map<String, ?> values) {
        values.forEach(this::var);
        return this;
    }

    public TraceBuilder<S> line(int zeroBasedLine) {
        this.codeLine = zeroBasedLine;
        return this;
    }

    public TraceBuilder<S> call(String... frames) {
        this.callStack = List.of(frames);
        return this;
    }

    public TraceBuilder<S> call(List<String> frames) {
        this.callStack = List.copyOf(frames);
        return this;
    }

    public TraceBuilder<S> counter(String name, int value) {
        counters.put(name, value);
        return this;
    }

    public TraceBuilder<S> inc(String name) {
        counters.merge(name, 1, Integer::sum);
        return this;
    }

    /**
     * Records a step and clears the per-step variables (stack and counters persist).
     */
    public TraceBuilder<S> add(S state, String title, String explanation) {
        steps.add(new Step<>(
                steps.size(),
                state,
                title,
                explanation,
                Collections.unmodifiableMap(new LinkedHashMap<>(variables)),
                callStack,
                Collections.unmodifiableMap(new LinkedHashMap<>(counters)),
                codeLine));
        variables.clear();
        return this;
    }

    public int size() {
        return steps.size();
    }

    public List<Step<S>> build() {
        return List.copyOf(steps);
    }
}
