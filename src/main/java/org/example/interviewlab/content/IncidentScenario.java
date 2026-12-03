package org.example.interviewlab.content;

import java.util.List;

/**
 * A production incident for the SRE lab.
 *
 * <p>The learner inspects evidence (logs, metrics, events), forms a hypothesis and picks
 * remediation actions. Each action carries concrete feedback, including for wrong choices.</p>
 */
public record IncidentScenario(
        String id,
        String title,
        String severity,
        String service,
        String summary,
        List<Evidence> evidence,
        List<Action> actions,
        String rootCause,
        List<String> resolutionSteps,
        String explanation) {

    public IncidentScenario {
        evidence = evidence == null ? List.of() : List.copyOf(evidence);
        actions = actions == null ? List.of() : List.copyOf(actions);
        resolutionSteps = resolutionSteps == null ? List.of() : List.copyOf(resolutionSteps);
        summary = summary == null ? "" : summary;
        rootCause = rootCause == null ? "" : rootCause;
        explanation = explanation == null ? "" : explanation;
    }

    public record Evidence(String id, String kind, String label, String content) {
        public Evidence {
            kind = kind == null ? "log" : kind;
        }
    }

    public record Action(String id, String label, boolean correct, String result) {
    }
}
