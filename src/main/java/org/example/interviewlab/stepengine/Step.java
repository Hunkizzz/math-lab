package org.example.interviewlab.stepengine;

import java.util.List;
import java.util.Map;

/**
 * One immutable snapshot of an algorithm run.
 *
 * <p>Every field is a value copy: going backwards re-renders exactly the same state instead of
 * attempting to "undo" mutations. That is the reason backward navigation is trustworthy.</p>
 *
 * @param index       zero-based position inside the trace
 * @param state       the visual state for this step
 * @param title       short phase name, e.g. "Сравнение"
 * @param explanation why the algorithm did this
 * @param variables   named values visible to the learner at this step
 * @param callStack   active call frames (recursive algorithms)
 * @param counters    operation counters accumulated so far
 * @param codeLine    zero-based reference-code line to highlight, or -1
 */
public record Step<S>(
        int index,
        S state,
        String title,
        String explanation,
        Map<String, String> variables,
        List<String> callStack,
        Map<String, Integer> counters,
        int codeLine) {

    public Step {
        variables = variables == null ? Map.of() : Map.copyOf(variables);
        callStack = callStack == null ? List.of() : List.copyOf(callStack);
        counters = counters == null ? Map.of() : Map.copyOf(counters);
    }
}
