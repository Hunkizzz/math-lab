package org.example.interviewlab.content;

import com.fasterxml.jackson.databind.JsonNode;
import org.example.interviewlab.algorithms.Visualizers;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Structural validation of the catalogue.
 *
 * <p>Runs in tests and can be triggered from the UI. Content quality (is the explanation
 * actually good?) cannot be automated, but completeness and referential integrity can.</p>
 */
public final class ContentValidator {

    private static final Pattern ID = Pattern.compile("^[a-z0-9]+(-[a-z0-9]+)*$");
    private static final Set<String> PARAM_TYPES = Set.of(
            "int", "long", "double", "boolean", "String", "int[]", "int[][]", "String[]", "char[]",
            "ListNode", "TreeNode");
    private static final Set<String> RETURN_TYPES = Set.of(
            "int", "long", "double", "boolean", "String", "int[]", "int[][]", "String[]", "char[]",
            "List<Integer>", "ListNode", "TreeNode", "void");

    private final ContentRepository repository;
    private final List<String> errors = new ArrayList<>();
    private final List<String> warnings = new ArrayList<>();

    public ContentValidator(ContentRepository repository) {
        this.repository = repository;
    }

    public List<String> errors() {
        return List.copyOf(errors);
    }

    public List<String> warnings() {
        return List.copyOf(warnings);
    }

    public List<String> validate() {
        errors.clear();
        warnings.clear();

        Set<String> topicIds = new HashSet<>();
        for (Topic topic : repository.topics()) {
            validateId("topic", topic.id());
            topicIds.add(topic.id());
            if (topic.title() == null || topic.title().isBlank()) {
                error("Topic " + topic.id() + ": empty title");
            }
            if (topic.summary() == null || topic.summary().length() < 40) {
                error("Topic " + topic.id() + ": summary is too short to be useful");
            }
            if (topic.levels().isEmpty()) {
                error("Topic " + topic.id() + ": no levels declared");
            }
            for (int level : topic.levels()) {
                if (level < 1 || level > 5) {
                    error("Topic " + topic.id() + ": invalid level " + level);
                }
            }
            if (topic.sections().size() < 5) {
                error("Topic " + topic.id() + ": needs at least 5 sections (definition, purpose, "
                        + "mechanism, examples/pitfalls, limits/trade-offs)");
            }
            if (topic.questions().size() < 2) {
                error("Topic " + topic.id() + ": needs at least 2 interview questions");
            }
            for (Topic.Question question : topic.questions()) {
                if (question.answer() == null || question.answer().length() < 30) {
                    error("Topic " + topic.id() + ": question has a too-short answer: " + question.question());
                }
            }
        }

        for (Topic topic : repository.topics()) {
            for (String related : topic.related()) {
                if (!topicIds.contains(related)) {
                    error("Topic " + topic.id() + ": unknown related topic " + related);
                }
            }
            for (String prerequisite : topic.prerequisites()) {
                if (!topicIds.contains(prerequisite)) {
                    error("Topic " + topic.id() + ": unknown prerequisite " + prerequisite);
                }
            }
        }

        Set<String> problemIds = new HashSet<>();
        for (Problem problem : repository.problems()) {
            problemIds.add(problem.id());
        }
        for (Problem problem : repository.problems()) {
            validateId("problem", problem.id());
            if (problem.title() == null || problem.title().isBlank()) {
                error("Problem " + problem.id() + ": empty title");
            }
            if (problem.category() == null || problem.category().isBlank()) {
                error("Problem " + problem.id() + ": empty category");
            }
            if (problem.level() < 1 || problem.level() > 5) {
                error("Problem " + problem.id() + ": invalid level " + problem.level());
            }
            if (problem.statement().description().length() < 80) {
                error("Problem " + problem.id() + ": statement is too short");
            }
            if (problem.statement().examples().isEmpty()) {
                error("Problem " + problem.id() + ": needs at least one example");
            }
            if (problem.hints().size() < 5) {
                error("Problem " + problem.id() + ": the hint ladder must have 5 levels, found "
                        + problem.hints().size());
            }
            if (problem.solution().code().isBlank()) {
                error("Problem " + problem.id() + ": missing reference solution code");
            }
            if (problem.solution().approach().length() < 80) {
                error("Problem " + problem.id() + ": solution explanation is too short");
            }
            if (problem.solution().timeComplexity().isBlank() || problem.solution().spaceComplexity().isBlank()) {
                error("Problem " + problem.id() + ": complexity is not documented");
            }
            if (problem.solution().mistakes().isEmpty()) {
                error("Problem " + problem.id() + ": typical mistakes are not documented");
            }
            if (problem.solution().interviewQuestions().isEmpty()) {
                error("Problem " + problem.id() + ": no senior interview questions");
            }
            if (problem.solution().alternatives().isEmpty()) {
                error("Problem " + problem.id() + ": no alternative approaches documented");
            }
            if (problem.tests().size() < 3) {
                error("Problem " + problem.id() + ": needs at least 3 test cases");
            }
            if (problem.hasVisualizer() && !Visualizers.has(problem.visualizerId())) {
                error("Problem " + problem.id() + ": unknown visualizer " + problem.visualizerId());
            }
            if (problem.executable()) {
                validateSignature(problem);
                for (Problem.TestCase test : problem.tests()) {
                    validateJson(problem, test);
                }
            }
            for (String related : problem.related()) {
                if (!problemIds.contains(related)) {
                    error("Problem " + problem.id() + ": unknown related problem " + related);
                }
            }
        }

        for (LearningStage stage : repository.stages()) {
            validateId("stage", stage.id());
            if (stage.topicIds().isEmpty()) {
                error("Stage " + stage.id() + ": no topics");
            }
            for (String topicId : stage.topicIds()) {
                if (!topicIds.contains(topicId)) {
                    error("Stage " + stage.id() + ": unknown topic " + topicId);
                }
            }
            for (String problemId : stage.checkpointProblemIds()) {
                if (!problemIds.contains(problemId)) {
                    error("Stage " + stage.id() + ": unknown checkpoint problem " + problemId);
                }
            }
        }

        for (SystemDesignTask task : repository.systemDesignTasks()) {
            validateId("design", task.id());
            if (task.functional().size() < 3) {
                error("Design task " + task.id() + ": needs at least 3 functional requirements");
            }
            if (task.nonFunctional().isEmpty()) {
                error("Design task " + task.id() + ": no non-functional requirements");
            }
            if (task.estimation().isEmpty()) {
                error("Design task " + task.id() + ": no capacity estimation guidance");
            }
            if (task.failureAnalysis().isEmpty() || task.tradeoffs().isEmpty()) {
                error("Design task " + task.id() + ": failure analysis and trade-offs are required");
            }
        }

        for (IncidentScenario scenario : repository.incidents()) {
            validateId("incident", scenario.id());
            if (scenario.evidence().size() < 3) {
                error("Incident " + scenario.id() + ": needs at least 3 pieces of evidence");
            }
            if (scenario.actions().stream().noneMatch(IncidentScenario.Action::correct)) {
                error("Incident " + scenario.id() + ": has no correct remediation action");
            }
            if (scenario.actions().stream().allMatch(IncidentScenario.Action::correct)) {
                error("Incident " + scenario.id() + ": every action is correct, which removes the diagnosis");
            }
            if (scenario.rootCause().isBlank()) {
                error("Incident " + scenario.id() + ": no root cause documented");
            }
        }

        for (InterviewBankItem item : repository.interviewBank()) {
            validateId("question", item.id());
            if (item.keywords().isEmpty()) {
                error("Question " + item.id() + ": no scoring keywords");
            }
            if (item.answer().length() < 40) {
                error("Question " + item.id() + ": reference answer is too short");
            }
        }

        return List.copyOf(errors);
    }

    private void validateSignature(Problem problem) {
        Problem.Signature signature = problem.signature();
        if (signature.method().isBlank()) {
            error("Problem " + problem.id() + ": executable but has no method signature");
            return;
        }
        if (!problem.solution().code().contains(signature.method())) {
            error("Problem " + problem.id() + ": solution code does not contain method '"
                    + signature.method() + "'");
        }
        for (String type : signature.params()) {
            if (!PARAM_TYPES.contains(type)) {
                error("Problem " + problem.id() + ": unsupported parameter type " + type);
            }
        }
        if (!RETURN_TYPES.contains(signature.returns())) {
            error("Problem " + problem.id() + ": unsupported return type " + signature.returns());
        }
        if (signature.mutatesFirstArg() && signature.params().isEmpty()) {
            error("Problem " + problem.id() + ": mutatesFirstArg requires at least one parameter");
        }
        if (!problem.solution().code().contains("class Solution")) {
            error("Problem " + problem.id() + ": reference code must declare 'class Solution'");
        }
    }

    private void validateJson(Problem problem, Problem.TestCase test) {
        try {
            JsonNode input = ContentRepository.mapper().readTree(test.input());
            if (!input.isArray()) {
                error("Problem " + problem.id() + " / " + test.name() + ": input must be a JSON array of arguments");
            } else if (input.size() != problem.signature().params().size()) {
                error("Problem " + problem.id() + " / " + test.name() + ": input has " + input.size()
                        + " arguments, signature declares " + problem.signature().params().size());
            }
            ContentRepository.mapper().readTree(test.expected());
        } catch (Exception e) {
            error("Problem " + problem.id() + " / " + test.name() + ": invalid JSON (" + e.getMessage() + ")");
        }
    }

    private void validateId(String kind, String id) {
        if (id == null || !ID.matcher(id).matches()) {
            error("Invalid " + kind + " id: " + id + " (expected kebab-case)");
        }
    }

    private void error(String message) {
        errors.add(message);
    }

    public String report() {
        StringBuilder builder = new StringBuilder();
        builder.append("Ошибки (").append(errors.size()).append("):\n");
        errors.forEach(error -> builder.append("  - ").append(error).append('\n'));
        builder.append("Предупреждения (").append(warnings.size()).append("):\n");
        warnings.forEach(warning -> builder.append("  - ").append(warning).append('\n'));
        return builder.toString();
    }
}
