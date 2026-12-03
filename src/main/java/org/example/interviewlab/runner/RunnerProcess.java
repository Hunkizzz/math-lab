package org.example.interviewlab.runner;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Launches a child process and converts its {@code RESULT:{json}} line into a {@link RunResult}.
 */
public final class RunnerProcess {

    private static final long MAX_OUTPUT = 1_000_000;
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private RunnerProcess() {
    }

    public static RunResult execute(List<String> command, Path workingDirectory,
                                    int timeoutSeconds, long started) {
        ProcessBuilder builder = new ProcessBuilder(command);
        builder.directory(workingDirectory.toFile());
        builder.redirectErrorStream(true);
        return execute(builder, timeoutSeconds, started);
    }

    public static RunResult execute(ProcessBuilder builder, int timeoutSeconds, long started) {
        AtomicReference<String> captured = new AtomicReference<>("");
        Process process;
        try {
            process = builder.start();
        } catch (IOException e) {
            return RunResult.runtimeError("Не удалось запустить процесс: " + e.getMessage());
        }
        Thread reader = new Thread(() -> {
            StringBuilder output = new StringBuilder();
            try (var stream = process.getInputStream()) {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = stream.read(buffer)) > 0) {
                    if (output.length() < MAX_OUTPUT) {
                        output.append(new String(buffer, 0, read, StandardCharsets.UTF_8));
                    }
                }
            } catch (IOException ignored) {
                // process ended
            }
            captured.set(output.toString());
        }, "runner-output");
        reader.setDaemon(true);
        reader.start();

        boolean finished;
        try {
            finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            process.destroyForcibly();
            return RunResult.runtimeError("Выполнение прервано");
        }
        if (!finished) {
            process.destroyForcibly();
            try {
                process.waitFor(2, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return RunResult.timedOut(System.currentTimeMillis() - started);
        }
        try {
            reader.join(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return parse(captured.get(), started);
    }

    /**
     * Runs a process with optional stdin and returns raw stdout+stderr (used by the sandbox).
     */
    public static RawOutput executeRaw(ProcessBuilder builder, int timeoutSeconds, String stdin, long started) {
        AtomicReference<String> captured = new AtomicReference<>("");
        Process process;
        try {
            process = builder.start();
        } catch (IOException e) {
            return new RawOutput("", false, System.currentTimeMillis() - started,
                    "Не удалось запустить процесс: " + e.getMessage());
        }
        try (var input = process.getOutputStream()) {
            if (stdin != null && !stdin.isEmpty()) {
                input.write(stdin.getBytes(StandardCharsets.UTF_8));
            }
        } catch (IOException ignored) {
            // the program may not read stdin
        }
        Thread reader = new Thread(() -> {
            StringBuilder output = new StringBuilder();
            try (var stream = process.getInputStream()) {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = stream.read(buffer)) > 0) {
                    if (output.length() < MAX_OUTPUT) {
                        output.append(new String(buffer, 0, read, StandardCharsets.UTF_8));
                    }
                }
            } catch (IOException ignored) {
                // process ended
            }
            captured.set(output.toString());
        }, "sandbox-output");
        reader.setDaemon(true);
        reader.start();

        boolean finished;
        try {
            finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            process.destroyForcibly();
            return new RawOutput(captured.get(), true, System.currentTimeMillis() - started, "Выполнение прервано");
        }
        if (!finished) {
            process.destroyForcibly();
        }
        try {
            reader.join(1500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return new RawOutput(captured.get(), !finished, System.currentTimeMillis() - started, null);
    }

    public static RunResult parse(String output, long started) {
        String resultLine = null;
        for (String line : output.split("\\R")) {
            if (line.startsWith("RESULT:")) {
                resultLine = line;
            }
        }
        if (resultLine == null) {
            String tail = output.length() > 2000 ? output.substring(output.length() - 2000) : output;
            return RunResult.runtimeError("Runner не вернул результат. Вывод процесса:\n" + tail.strip());
        }
        try {
            JsonNode node = MAPPER.readTree(resultLine.substring("RESULT:".length()));
            String runtimeError = node.hasNonNull("runtimeError") ? node.get("runtimeError").asText() : null;
            List<RunResult.TestOutcome> outcomes = new ArrayList<>();
            for (JsonNode item : node.withArray("outcomes")) {
                outcomes.add(new RunResult.TestOutcome(
                        item.path("name").asText("case"),
                        item.path("passed").asBoolean(false),
                        item.path("expected").asText(""),
                        item.path("actual").asText(""),
                        item.hasNonNull("error") ? item.get("error").asText() : null,
                        item.path("visible").asBoolean(true)));
            }
            return new RunResult(null, runtimeError, outcomes, false,
                    System.currentTimeMillis() - started);
        } catch (Exception e) {
            return RunResult.runtimeError("Некорректный ответ runner: " + e.getMessage());
        }
    }

    public static String javaBinary() {
        String executable = System.getProperty("os.name").toLowerCase().contains("win") ? "java.exe" : "java";
        return Path.of(System.getProperty("java.home"), "bin", executable).toString();
    }

    public record RawOutput(String output, boolean timedOut, long durationMs, String launchError) {
    }
}
