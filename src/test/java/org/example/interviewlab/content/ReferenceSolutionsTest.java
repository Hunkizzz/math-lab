package org.example.interviewlab.content;

import org.example.interviewlab.runner.RunResult;
import org.example.interviewlab.runner.SolutionRunner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Executes every reference solution against its own tests through the same harness the learner
 * uses. This keeps the catalogue honest: a task cannot ship with tests its own solution fails.
 */
class ReferenceSolutionsTest {

    @TempDir
    Path temp;

    @Test
    void everyReferenceSolutionPassesItsTests() {
        ContentRepository repository = ContentRepository.loadDefault();
        SolutionRunner runner = new SolutionRunner(temp);
        assertTrue(runner.available(), "Для проверки решений нужен JDK");

        List<String> failures = new ArrayList<>();
        int executed = 0;
        for (Problem problem : repository.problems()) {
            if (!problem.executable()) {
                continue;
            }
            executed++;
            RunResult result = runner.runReference(problem);
            if (!result.allPassed()) {
                failures.add(problem.id() + " → " + describe(result));
            }
        }
        assertTrue(executed >= 50, "Ожидалось минимум 50 исполняемых задач, найдено " + executed);
        assertTrue(failures.isEmpty(), () -> "Эталонные решения не проходят собственные тесты:\n"
                + String.join("\n", failures));
    }

    @Test
    void catalogueHasEnoughBreadth() {
        ContentRepository repository = ContentRepository.loadDefault();
        assertTrue(repository.problems().size() >= 50,
                "Ожидалось минимум 50 задач, найдено " + repository.problems().size());
        assertTrue(repository.topics().size() >= 40,
                "Ожидалось минимум 40 тем, найдено " + repository.topics().size());
        assertTrue(repository.systemDesignTasks().size() >= 5,
                "Ожидалось минимум 5 заданий System Design");
        assertTrue(repository.incidents().size() >= 5, "Ожидалось минимум 5 инцидентов");
        assertTrue(repository.interviewBank().size() >= 20, "Ожидалось минимум 20 вопросов интервью");
        assertTrue(repository.stages().size() >= 3, "Ожидалось минимум 3 этапа Learning Path");
        assertTrue(org.example.interviewlab.algorithms.Visualizers.catalog().size() >= 15,
                "Ожидалось минимум 15 визуализаторов");
    }

    private static String describe(RunResult result) {
        if (result.compileError() != null) {
            return "compile error: " + result.compileError();
        }
        if (result.runtimeError() != null) {
            return "runtime error: " + result.runtimeError();
        }
        if (result.timedOut()) {
            return "timeout";
        }
        StringBuilder builder = new StringBuilder();
        for (RunResult.TestOutcome outcome : result.outcomes()) {
            if (!outcome.passed()) {
                builder.append("\n    ").append(outcome.name())
                        .append(": expected ").append(outcome.expected())
                        .append(", actual ").append(outcome.actual());
                if (outcome.error() != null) {
                    builder.append(" (").append(outcome.error()).append(')');
                }
            }
        }
        return builder.toString();
    }
}
