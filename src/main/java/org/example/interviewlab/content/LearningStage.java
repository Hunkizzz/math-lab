package org.example.interviewlab.content;

import java.util.List;

/**
 * A stage on the learning map. Stages are guidance, not gates: nothing is locked.
 */
public record LearningStage(
        String id,
        String title,
        int level,
        String goal,
        String description,
        List<String> topicIds,
        List<String> checkpointProblemIds) {

    public LearningStage {
        topicIds = topicIds == null ? List.of() : List.copyOf(topicIds);
        checkpointProblemIds = checkpointProblemIds == null ? List.of() : List.copyOf(checkpointProblemIds);
        description = description == null ? "" : description;
        goal = goal == null ? "" : goal;
    }
}
