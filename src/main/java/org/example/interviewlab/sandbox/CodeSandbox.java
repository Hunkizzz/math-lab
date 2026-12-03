package org.example.interviewlab.sandbox;

import org.example.interviewlab.runner.JavaCompilerService;
import org.example.interviewlab.runner.RunnerProcess;
import org.example.interviewlab.runner.sandbox.DockerSandbox;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Runs a free-form Java {@code Main} class typed by the learner.
 *
 * <p>Compilation is in-process; execution uses the Docker sandbox when available, otherwise a
 * separate JVM with a heap cap and timeout. This is the engine behind the visible "Песочница"
 * section, not just the hidden test runner.</p>
 */
public final class CodeSandbox {

    private static final int TIMEOUT_SECONDS = 15;
    private final Path root;
    private final JavaCompilerService compiler = new JavaCompilerService();
    private final DockerSandbox docker = new DockerSandbox();
    public CodeSandbox(Path root) {
        this.root = root;
    }

    private static String classpath(Path classes) {
        return classes + java.io.File.pathSeparator + System.getProperty("java.class.path");
    }

    private static String format(RunnerProcess.RawOutput raw) {
        StringBuilder builder = new StringBuilder();
        if (raw.launchError() != null) {
            builder.append(raw.launchError()).append('\n');
        }
        builder.append(raw.output() == null ? "" : raw.output());
        if (raw.timedOut()) {
            builder.append("\n[превышен таймаут ").append(TIMEOUT_SECONDS).append(" с]");
        }
        if (builder.isEmpty()) {
            builder.append("(программа ничего не вывела)");
        }
        return builder.toString();
    }

    private static void cleanup(Path directory) {
        try (var walk = Files.walk(directory)) {
            walk.sorted(Comparator.reverseOrder()).forEach(path -> {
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

    public boolean dockerActive() {
        return docker.available();
    }

    public String modeLabel() {
        return dockerActive()
                ? "Docker sandbox: сеть выключена, read-only ФС, 256 МБ, 1 CPU"
                : "Процесс без Docker: только таймаут 15 с и лимит 256 МБ (изоляции нет)";
    }

    public Result run(String source, String stdin) {
        long started = System.currentTimeMillis();
        if (source == null || !source.contains("class Main")) {
            return new Result("Нужен класс `public class Main` с методом `public static void main(String[] args)`.",
                    true, false, 0, modeLabel());
        }
        Path directory;
        try {
            Files.createDirectories(root);
            directory = Files.createTempDirectory(root, "sandbox-");
        } catch (IOException e) {
            return new Result("Не удалось создать временный каталог: " + e.getMessage(),
                    true, false, 0, modeLabel());
        }
        try {
            JavaCompilerService.CompileResult compile = compiler.compileMain(directory, source);
            if (!compile.ok()) {
                return new Result(compile.diagnostics(), true, false,
                        System.currentTimeMillis() - started, modeLabel());
            }
            if (dockerActive()) {
                RunnerProcess.RawOutput raw = docker.runMain(directory, stdin, started);
                return new Result(format(raw), false, raw.timedOut(), raw.durationMs(), modeLabel());
            }
            List<String> command = new ArrayList<>(List.of(
                    RunnerProcess.javaBinary(),
                    "-Xmx256m",
                    "-XX:+UseSerialGC",
                    "-Dfile.encoding=UTF-8",
                    "-Dstdout.encoding=UTF-8",
                    "-Dstderr.encoding=UTF-8",
                    "-cp", classpath(directory),
                    "Main"));
            ProcessBuilder builder = new ProcessBuilder(command);
            builder.directory(directory.toFile());
            builder.redirectErrorStream(true);
            RunnerProcess.RawOutput raw = RunnerProcess.executeRaw(builder, TIMEOUT_SECONDS, stdin, started);
            return new Result(format(raw), false, raw.timedOut(), raw.durationMs(), modeLabel());
        } finally {
            cleanup(directory);
        }
    }

    public record Result(String output, boolean compileError, boolean timedOut,
                         long durationMs, String mode) {
    }
}
