package org.example.interviewlab.content;

import java.util.List;

/**
 * The single problem contract: every task in the platform — algorithmic or architectural —
 * carries the same metadata, so search, filtering, progress and review work uniformly.
 */
public record Problem(
        String id,
        String title,
        String category,
        int level,
        Difficulty difficulty,
        List<String> tags,
        List<String> prerequisites,
        String visualizerId,
        Statement statement,
        List<Hint> hints,
        SolutionDoc solution,
        Signature signature,
        List<TestCase> tests,
        Criteria criteria,
        List<String> related) {

    public Problem {
        tags = tags == null ? List.of() : List.copyOf(tags);
        prerequisites = prerequisites == null ? List.of() : List.copyOf(prerequisites);
        hints = hints == null ? List.of() : List.copyOf(hints);
        tests = tests == null ? List.of() : List.copyOf(tests);
        related = related == null ? List.of() : List.copyOf(related);
        difficulty = difficulty == null ? Difficulty.MEDIUM : difficulty;
        statement = statement == null ? new Statement("", "", "", List.of(), List.of(), List.of()) : statement;
        solution = solution == null ? SolutionDoc.empty() : solution;
        signature = signature == null ? Signature.NONE : signature;
        criteria = criteria == null ? Criteria.empty() : criteria;
    }

    public boolean hasVisualizer() {
        return visualizerId != null && !visualizerId.isBlank();
    }

    public boolean executable() {
        return signature != null && signature.method() != null && !signature.method().isBlank()
                && solution != null && solution.code() != null && !solution.code().isBlank();
    }

    public record Statement(
            String description,
            String input,
            String output,
            List<String> constraints,
            List<Example> examples,
            List<String> edgeCases) {

        public Statement {
            constraints = constraints == null ? List.of() : List.copyOf(constraints);
            examples = examples == null ? List.of() : List.copyOf(examples);
            edgeCases = edgeCases == null ? List.of() : List.copyOf(edgeCases);
            description = description == null ? "" : description;
            input = input == null ? "" : input;
            output = output == null ? "" : output;
        }
    }

    public record Example(String input, String output, String explanation) {
    }

    /**
     * Five-stage hint ladder: direction → pattern → data structure → algorithm → pseudocode.
     */
    public record Hint(int order, String title, String text) {
    }

    public record SolutionDoc(
            String approach,
            String code,
            List<LineNote> lineNotes,
            String correctness,
            String timeComplexity,
            String spaceComplexity,
            List<String> mistakes,
            List<Alternative> alternatives,
            List<String> interviewQuestions,
            List<String> followUps) {

        public SolutionDoc {
            lineNotes = lineNotes == null ? List.of() : List.copyOf(lineNotes);
            mistakes = mistakes == null ? List.of() : List.copyOf(mistakes);
            alternatives = alternatives == null ? List.of() : List.copyOf(alternatives);
            interviewQuestions = interviewQuestions == null ? List.of() : List.copyOf(interviewQuestions);
            followUps = followUps == null ? List.of() : List.copyOf(followUps);
            approach = approach == null ? "" : approach;
            code = code == null ? "" : code;
            correctness = correctness == null ? "" : correctness;
            timeComplexity = timeComplexity == null ? "" : timeComplexity;
            spaceComplexity = spaceComplexity == null ? "" : spaceComplexity;
        }

        public static SolutionDoc empty() {
            return new SolutionDoc("", "", List.of(), "", "", "", List.of(), List.of(), List.of(), List.of());
        }
    }

    public record LineNote(int line, String note) {
    }

    public record Alternative(String name, String idea, String complexity) {
    }

    /**
     * Reflection contract used by the isolated Java runner.
     */
    public record Signature(
            String method,
            List<String> params,
            String returns,
            boolean unordered,
            boolean mutatesFirstArg) {

        public static final Signature NONE = new Signature("", List.of(), "void", false, false);

        public Signature {
            params = params == null ? List.of() : List.copyOf(params);
            returns = returns == null ? "void" : returns;
        }
    }

    public record TestCase(String name, String input, String expected, boolean visible) {
        public TestCase {
            name = name == null || name.isBlank() ? "case" : name;
        }
    }

    public record Criteria(String correctness, String efficiency, String independence, String explanation) {
        public Criteria {
            correctness = correctness == null ? "" : correctness;
            efficiency = efficiency == null ? "" : efficiency;
            independence = independence == null ? "" : independence;
            explanation = explanation == null ? "" : explanation;
        }

        public static Criteria empty() {
            return new Criteria("", "", "", "");
        }
    }
}
