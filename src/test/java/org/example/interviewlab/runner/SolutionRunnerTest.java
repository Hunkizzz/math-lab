package org.example.interviewlab.runner;

import org.example.interviewlab.content.ContentRepository;
import org.example.interviewlab.content.Problem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SolutionRunnerTest {

    @TempDir
    Path temp;

    private final ContentRepository content = ContentRepository.loadDefault();

    @Test
    void referenceSolutionPassesAndWrongSolutionFails() {
        Problem problem = content.problem("two-sum").orElseThrow();
        SolutionRunner runner = new SolutionRunner(temp);

        RunResult reference = runner.runReference(problem);
        assertTrue(reference.allPassed(), () -> "reference failed: " + reference);
        assertEquals(5, reference.totalCount());

        String wrong = """
                import java.util.*;
                class Solution {
                    public int[] twoSum(int[] nums, int target) {
                        return new int[]{0, 0};
                    }
                }""";
        RunResult failed = runner.run(problem, wrong);
        assertFalse(failed.allPassed());
        assertEquals(0, failed.passedCount());
        assertNotNull(failed.outcomes().get(0).actual());
    }

    @Test
    void compileErrorIsReportedWithLineNumber() {
        Problem problem = content.problem("binary-search").orElseThrow();
        SolutionRunner runner = new SolutionRunner(temp);
        RunResult result = runner.run(problem, "class Solution { public int search(int[] a, int k) { return } }");
        assertNotNull(result.compileError(), "Ошибка компиляции должна возвращаться, а не игнорироваться");
        assertTrue(result.compileError().contains("Строка"), result.compileError());
    }

    @Test
    void runtimeExceptionInUserCodeIsIsolated() {
        Problem problem = content.problem("binary-search").orElseThrow();
        SolutionRunner runner = new SolutionRunner(temp);
        RunResult result = runner.run(problem, """
                class Solution {
                    public int search(int[] a, int k) {
                        throw new IllegalStateException("boom");
                    }
                }""");
        assertFalse(result.allPassed());
        assertTrue(result.outcomes().stream().anyMatch(outcome -> outcome.error() != null
                && outcome.error().contains("boom")));
    }

    @Test
    void packagePrivateSolutionCanBeInvoked() {
        Problem problem = content.problem("climbing-stairs").orElseThrow();
        SolutionRunner runner = new SolutionRunner(temp);
        RunResult result = runner.runInProcess(problem, """
                class Solution {
                    public int climbStairs(int n) {
                        int a = 1, b = 1;
                        for (int i = 2; i <= n; i++) {
                            int c = a + b;
                            a = b;
                            b = c;
                        }
                        return b;
                    }
                }""");
        assertTrue(result.allPassed(), () -> "package-private class failed: " + result);
    }
}
