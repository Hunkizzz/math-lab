package org.example.interviewlab.runner;

import org.example.interviewlab.content.ContentRepository;
import org.example.interviewlab.content.Problem;
import org.example.interviewlab.runner.sandbox.DockerSandbox;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Docker-backed execution test. Skipped when Docker is unavailable; on a Docker machine it proves
 * that learner code really runs inside the hardened container and still reports test results.
 */
class DockerSandboxTest {

    @TempDir
    Path temp;

    @Test
    @Timeout(180)
    void dockerSandboxExecutesUserCodeWithNetworkDisabled() {
        DockerSandbox sandbox = new DockerSandbox();
        Assumptions.assumeTrue(sandbox.available(), "Docker недоступен — sandbox-тест пропущен");
        Problem problem = ContentRepository.loadDefault().problem("two-sum").orElseThrow();
        SolutionRunner runner = new SolutionRunner(temp, SolutionRunner.ExecutionMode.DOCKER);
        assertTrue(runner.sandboxActive());
        assertTrue(runner.executionModeLabel().toLowerCase().contains("docker"));

        RunResult result = runner.run(problem, problem.solution().code());
        assertTrue(result.allPassed(), () -> "sandbox run failed: " + result);
    }

    @Test
    void modeIsReportedEvenWithoutDocker() {
        SolutionRunner runner = new SolutionRunner(temp, SolutionRunner.ExecutionMode.PROCESS);
        assertFalse(runner.sandboxActive());
        assertNotNull(runner.executionModeLabel());
        assertTrue(runner.executionModeLabel().toLowerCase().contains("docker"));

        SolutionRunner mandatory = new SolutionRunner(temp, SolutionRunner.ExecutionMode.DOCKER);
        Problem problem = ContentRepository.loadDefault().problem("binary-search").orElseThrow();
        if (!new DockerSandbox().available()) {
            RunResult result = mandatory.run(problem, problem.solution().code());
            assertNotNull(result.runtimeError());
            assertTrue(result.runtimeError().toLowerCase().contains("docker"));
        }
    }
}
