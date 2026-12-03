package org.example.interviewlab.runner;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.interviewlab.content.Problem;
import org.example.interviewlab.runner.sandbox.DockerSandbox;

import javax.tools.ToolProvider;
import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Compiles and runs learner solutions.
 *
 * <p>Compilation happens in-process with annotation processing disabled. Execution uses the
 * strongest isolation available: a locked-down Docker container when Docker is present, otherwise a
 * plain child JVM limited by heap and wall-clock timeout. The active mode is reported to the UI, so
 * the learner always knows whether the sandbox is real or the fallback is in use.</p>
 */
public final class SolutionRunner {

    private static final int TIMEOUT_SECONDS = 20;
    private final Path root;
    private final JavaCompilerService compiler = new JavaCompilerService();
    private final ObjectMapper mapper = new ObjectMapper();
    private final DockerSandbox sandbox = new DockerSandbox();
    private final ExecutionMode mode;
    public SolutionRunner(Path root) {
        this(root, configuredMode());
    }

    public SolutionRunner(Path root, ExecutionMode mode) {
        this.root = root;
        this.mode = mode == null ? ExecutionMode.AUTO : mode;
    }

    private static ExecutionMode configuredMode() {
        String value = System.getProperty("interviewlab.sandbox", "auto");
        return switch (value == null ? "auto" : value.toLowerCase()) {
            case "docker" -> ExecutionMode.DOCKER;
            case "process", "fallback" -> ExecutionMode.PROCESS;
            default -> ExecutionMode.AUTO;
        };
    }

    public static RunnerJob jobFor(Problem problem) {
        List<RunnerJob.TestSpec> tests = new ArrayList<>();
        for (Problem.TestCase test : problem.tests()) {
            tests.add(new RunnerJob.TestSpec(test.name(), test.input(), test.expected(), test.visible()));
        }
        Problem.Signature signature = problem.signature();
        return new RunnerJob(problem.id(), signature.method(), signature.params(), signature.returns(),
                signature.unordered(), signature.mutatesFirstArg(), tests);
    }

    private static void cleanup(Path directory) {
        if (directory == null) {
            return;
        }
        try (var walk = Files.walk(directory)) {
            walk.sorted(java.util.Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                    // best effort
                }
            });
        } catch (IOException ignored) {
            // best effort
        }
    }

    public boolean available() {
        return ToolProvider.getSystemJavaCompiler() != null;
    }

    public Path root() {
        return root;
    }

    /**
     * True when code really executes inside the Docker sandbox.
     */
    public boolean sandboxActive() {
        return mode != ExecutionMode.PROCESS && sandbox.available();
    }

    /**
     * Human-readable description of the active isolation mode, shown in the UI.
     */
    public String executionModeLabel() {
        if (sandboxActive()) {
            return sandbox.description();
        }
        if (mode == ExecutionMode.DOCKER) {
            return "Docker sandbox обязателен, но недоступен";
        }
        return "Изолированный процесс JVM с таймаутом 20 с и лимитом 256 МБ (Docker sandbox не активен)";
    }

    /**
     * Runs the solution with the configured isolation mode. Used for learner code.
     */
    public RunResult run(Problem problem, String source) {
        long started = System.currentTimeMillis();
        if (!problem.executable()) {
            return RunResult.runtimeError("У задачи нет исполняемой спецификации тестов");
        }
        if (mode == ExecutionMode.DOCKER && !sandbox.available()) {
            return RunResult.runtimeError("Включён режим Docker sandbox, но Docker недоступен. "
                    + "Установите Docker или запустите с -Dinterviewlab.sandbox=auto.");
        }
        Path workingDirectory;
        try {
            Files.createDirectories(root);
            workingDirectory = Files.createTempDirectory(root, "run-");
        } catch (IOException e) {
            return RunResult.runtimeError("Не удалось создать временный каталог: " + e.getMessage());
        }
        try {
            JavaCompilerService.CompileResult compile = compiler.compile(workingDirectory, source);
            if (!compile.ok()) {
                return RunResult.compileError(compile.diagnostics());
            }
            RunnerJob job = jobFor(problem);
            Path jobFile = workingDirectory.resolve("job.json");
            mapper.writeValue(jobFile.toFile(), job);
            if (sandboxActive()) {
                return sandbox.run(workingDirectory, jobFile, started);
            }
            List<String> command = List.of(
                    RunnerProcess.javaBinary(),
                    "-Xmx256m",
                    "-XX:+UseSerialGC",
                    "-Dfile.encoding=UTF-8",
                    "-Dstdout.encoding=UTF-8",
                    "-Dstderr.encoding=UTF-8",
                    "-cp", System.getProperty("java.class.path"),
                    "org.example.interviewlab.runner.RunnerMain",
                    jobFile.toString(),
                    workingDirectory.toString());
            return RunnerProcess.execute(command, workingDirectory, TIMEOUT_SECONDS, started);
        } catch (Exception e) {
            return RunResult.runtimeError(e.getClass().getSimpleName() + ": " + e.getMessage());
        } finally {
            cleanup(workingDirectory);
        }
    }

    /**
     * Compiles and invokes in the current JVM. Only for trusted content (reference solutions in
     * tests); never use it for code typed by the learner.
     */
    public RunResult runInProcess(Problem problem, String source) {
        long started = System.currentTimeMillis();
        if (!problem.executable()) {
            return RunResult.runtimeError("У задачи нет исполняемой спецификации тестов");
        }
        Path workingDirectory;
        try {
            Files.createDirectories(root);
            workingDirectory = Files.createTempDirectory(root, "verify-");
        } catch (IOException e) {
            return RunResult.runtimeError("Не удалось создать временный каталог: " + e.getMessage());
        }
        try {
            JavaCompilerService.CompileResult compile = compiler.compile(workingDirectory, source);
            if (!compile.ok()) {
                return RunResult.compileError(compile.diagnostics());
            }
            RunnerJob job = jobFor(problem);
            try (URLClassLoader loader = new URLClassLoader(new URL[]{workingDirectory.toUri().toURL()},
                    SolutionRunner.class.getClassLoader())) {
                List<RunResult.TestOutcome> outcomes = HarnessCore.run(job, loader);
                return new RunResult(null, null, outcomes, false, System.currentTimeMillis() - started);
            }
        } catch (Exception e) {
            return RunResult.runtimeError(e.getClass().getSimpleName() + ": " + e.getMessage());
        } finally {
            cleanup(workingDirectory);
        }
    }

    public RunResult runReference(Problem problem) {
        return runInProcess(problem, problem.solution().code());
    }

    public enum ExecutionMode {
        AUTO, DOCKER, PROCESS
    }
}
