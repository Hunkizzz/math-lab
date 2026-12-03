package org.example.interviewlab.content;

import java.util.List;

/**
 * A system design assignment.
 *
 * <p>There is deliberately no single "correct" answer: scoring is based on requirement coverage,
 * estimation quality, failure handling and the depth of the trade-off analysis.</p>
 */
public record SystemDesignTask(
        String id,
        String title,
        int level,
        String prompt,
        List<String> functional,
        List<String> nonFunctional,
        List<String> constraints,
        List<String> estimation,
        List<String> dataModel,
        List<String> failureAnalysis,
        List<String> bottlenecks,
        List<String> tradeoffs,
        List<String> alternatives,
        List<String> checklist) {

    public SystemDesignTask {
        functional = list(functional);
        nonFunctional = list(nonFunctional);
        constraints = list(constraints);
        estimation = list(estimation);
        dataModel = list(dataModel);
        failureAnalysis = list(failureAnalysis);
        bottlenecks = list(bottlenecks);
        tradeoffs = list(tradeoffs);
        alternatives = list(alternatives);
        checklist = list(checklist);
        prompt = prompt == null ? "" : prompt;
    }

    private static List<String> list(List<String> value) {
        return value == null ? List.of() : List.copyOf(value);
    }
}
