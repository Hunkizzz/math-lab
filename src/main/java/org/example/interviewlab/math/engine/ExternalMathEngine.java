package org.example.interviewlab.math.engine;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Optional GNU Octave / SageMath backend. The executable is never installed automatically and
 * every failure is reported instead of silently falling back to a fabricated result.
 */
public final class ExternalMathEngine implements MathEngine {

    private final String name;
    private final String executable;
    private final String versionArgument;

    public ExternalMathEngine(String name, String executable, String versionArgument) {
        this.name = name;
        this.executable = executable;
        this.versionArgument = versionArgument;
    }

    public static ExternalMathEngine octave(String configuredPath) {
        return new ExternalMathEngine("GNU Octave", configuredPath == null ? "octave" : configuredPath,
                "--version");
    }

    public static ExternalMathEngine sage(String configuredPath) {
        return new ExternalMathEngine("SageMath", configuredPath == null ? "sage" : configuredPath,
                "--version");
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public boolean isAvailable() {
        try {
            Process process = new ProcessBuilder(executable, versionArgument)
                    .redirectErrorStream(true).start();
            boolean finished = process.waitFor(3, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return false;
            }
            return process.exitValue() == 0;
        } catch (IOException e) {
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    public String version() {
        try {
            Process process = new ProcessBuilder(executable, versionArgument)
                    .redirectErrorStream(true).start();
            if (!process.waitFor(3, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                return "timeout";
            }
            return new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).strip();
        } catch (Exception e) {
            return "недоступен: " + e.getMessage();
        }
    }

    @Override
    public MathCapabilities getCapabilities() {
        return new MathCapabilities(true, true, true, false, true);
    }

    /**
     * Executes a short script in a temporary file. The caller must display the code to the user;
     * external engine execution is never silent.
     */
    public MathResult executeScript(String script) {
        if (!isAvailable()) {
            return MathResult.error(name + " не найден. Укажите путь в настройках или установите "
                    + "движок вручную; встроенный движок продолжает работать.");
        }
        Path file = null;
        try {
            file = Files.createTempFile("math-engine-", ".m");
            Files.writeString(file, script, StandardCharsets.UTF_8);
            Process process = new ProcessBuilder(List.of(executable, file.toString()))
                    .redirectErrorStream(true).start();
            if (!process.waitFor(8, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                return MathResult.error(name + ": превышен таймаут 8 секунд");
            }
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            return new MathResult(name, output, false, process.exitValue() == 0,
                    process.exitValue() == 0 ? "" : "exit code " + process.exitValue());
        } catch (Exception e) {
            return MathResult.error(name + ": " + e.getMessage());
        } finally {
            if (file != null) {
                try {
                    Files.deleteIfExists(file);
                } catch (IOException ignored) {
                    // best effort
                }
            }
        }
    }

    @Override
    public MathResult evaluate(MathRequest request) {
        return executeScript(request.expression());
    }
}
