package org.example.interviewlab.runner.sandbox;

import org.example.interviewlab.runner.RunResult;
import org.example.interviewlab.runner.RunnerProcess;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Runs learner code inside a locked-down Docker container.
 *
 * <p>Isolation: no network, read-only root filesystem, 256 MB memory, 1 CPU, 128 PID limit,
 * dropped capabilities, non-root user, only {@code /tmp} writable (tmpfs), classpath and job
 * mounted read-only. If Docker is unavailable the caller falls back to a plain child JVM and the
 * UI states that the sandbox is not active.</p>
 */
public final class DockerSandbox {

    private static final String DEFAULT_IMAGE =
            System.getProperty("interviewlab.sandbox.image", "eclipse-temurin:21-jre");

    private volatile Boolean available;

    private static String mount(Path path) {
        String absolute = path.toAbsolutePath().normalize().toString().replace('\\', '/');
        return absolute.replace("\"", "");
    }

    public boolean available() {
        Boolean cached = available;
        if (cached != null) {
            return cached;
        }
        synchronized (this) {
            if (available == null) {
                available = detect();
            }
            return available;
        }
    }

    private boolean detect() {
        try {
            ProcessBuilder builder = new ProcessBuilder("docker", "version", "--format", "{{.Server.Version}}");
            builder.redirectErrorStream(true);
            Process process = builder.start();
            boolean finished = process.waitFor(4, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return false;
            }
            String output = new String(process.getInputStream().readAllBytes()).strip();
            return process.exitValue() == 0 && output.matches("\\d+\\..*");
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            return false;
        }
    }

    public String description() {
        return "Docker sandbox: network off, read-only FS, 256 MB, 1 CPU, pids 128";
    }

    /**
     * @param classesDirectory compiled {@code Solution.class} + support classes
     * @param jobFile          serialized {@link org.example.interviewlab.runner.RunnerJob}
     */
    public RunResult run(Path classesDirectory, Path jobFile, long started) {
        if (!available()) {
            return RunResult.runtimeError("Docker sandbox недоступен: docker не найден или daemon не запущен");
        }
        List<String> cpEntries = new ArrayList<>();
        for (String entry : System.getProperty("java.class.path").split(java.io.File.pathSeparator)) {
            if (!entry.isBlank() && Files.exists(Path.of(entry))) {
                cpEntries.add(entry);
            }
        }
        if (cpEntries.isEmpty()) {
            return RunResult.runtimeError("Не удалось определить classpath для sandbox");
        }
        List<String> command = new ArrayList<>(List.of(
                "docker", "run", "--rm",
                "--network", "none",
                "--memory", "256m", "--memory-swap", "256m",
                "--cpus", "1",
                "--pids-limit", "128",
                "--cap-drop", "ALL",
                "--security-opt", "no-new-privileges",
                "--read-only",
                "--tmpfs", "/tmp:rw,size=64m,mode=1777",
                "--user", "65534:65534",
                "-e", "HOME=/tmp",
                "-v", mount(classesDirectory) + ":/classes:ro",
                "-v", mount(jobFile) + ":/job.json:ro"));
        StringBuilder mappedClasspath = new StringBuilder();
        for (int i = 0; i < cpEntries.size(); i++) {
            Path entry = Path.of(cpEntries.get(i));
            command.add("-v");
            command.add(mount(entry) + ":/cp/" + i + ":ro");
            if (i > 0) {
                mappedClasspath.append(':');
            }
            mappedClasspath.append("/cp/").append(i);
        }
        command.add(DEFAULT_IMAGE);
        command.add("java");
        command.add("-Xmx256m");
        command.add("-XX:+UseSerialGC");
        command.add("-XX:ActiveProcessorCount=1");
        command.add("-Dfile.encoding=UTF-8");
        command.add("-Dstdout.encoding=UTF-8");
        command.add("-Dstderr.encoding=UTF-8");
        command.add("-cp");
        command.add(mappedClasspath.toString());
        command.add("org.example.interviewlab.runner.RunnerMain");
        command.add("/job.json");
        command.add("/classes");
        return RunnerProcess.execute(command, classesDirectory, 90, started);
    }

    /**
     * Runs a free-form {@code Main} class with stdin inside the sandbox (Java playground).
     */
    public RunnerProcess.RawOutput runMain(Path classesDirectory, String stdin, long started) {
        if (!available()) {
            return new RunnerProcess.RawOutput("", false, 0,
                    "Docker sandbox недоступен: docker не найден или daemon не запущен");
        }
        List<String> cpEntries = new ArrayList<>();
        for (String entry : System.getProperty("java.class.path").split(java.io.File.pathSeparator)) {
            if (!entry.isBlank() && Files.exists(Path.of(entry))) {
                cpEntries.add(entry);
            }
        }
        List<String> command = new ArrayList<>(List.of(
                "docker", "run", "--rm", "-i",
                "--network", "none",
                "--memory", "256m", "--memory-swap", "256m",
                "--cpus", "1",
                "--pids-limit", "128",
                "--cap-drop", "ALL",
                "--security-opt", "no-new-privileges",
                "--read-only",
                "--tmpfs", "/tmp:rw,size=64m,mode=1777",
                "--user", "65534:65534",
                "-e", "HOME=/tmp",
                "-v", mount(classesDirectory) + ":/classes:ro"));
        StringBuilder mappedClasspath = new StringBuilder("/classes");
        for (int i = 0; i < cpEntries.size(); i++) {
            command.add("-v");
            command.add(mount(Path.of(cpEntries.get(i))) + ":/cp/" + i + ":ro");
            mappedClasspath.append(":/cp/").append(i);
        }
        command.add(DEFAULT_IMAGE);
        command.add("java");
        command.add("-Xmx256m");
        command.add("-XX:+UseSerialGC");
        command.add("-Dfile.encoding=UTF-8");
        command.add("-Dstdout.encoding=UTF-8");
        command.add("-Dstderr.encoding=UTF-8");
        command.add("-cp");
        command.add(mappedClasspath.toString());
        command.add("Main");
        ProcessBuilder builder = new ProcessBuilder(command);
        builder.directory(classesDirectory.toFile());
        builder.redirectErrorStream(true);
        return RunnerProcess.executeRaw(builder, 20, stdin, started);
    }
}
