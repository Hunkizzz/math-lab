package org.example.interviewlab.runner;

import javax.tools.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Compiles learner code with the JDK compiler.
 *
 * <p>Annotation processing is disabled ({@code -proc:none}) so compilation cannot execute
 * arbitrary processors, and the source size is capped. Compilation is not a sandbox boundary by
 * itself; execution isolation is handled by running the result in a separate process.</p>
 */
public final class JavaCompilerService {

    private static final int MAX_SOURCE_BYTES = 200_000;

    private static Path write(Path directory, String name, String content) throws IOException {
        Path file = directory.resolve(name);
        Files.writeString(file, content, StandardCharsets.UTF_8);
        return file;
    }

    private static String format(List<Diagnostic<? extends JavaFileObject>> diagnostics) {
        StringBuilder builder = new StringBuilder();
        int count = 0;
        for (Diagnostic<? extends JavaFileObject> diagnostic : diagnostics) {
            if (diagnostic.getKind() != Diagnostic.Kind.ERROR) {
                continue;
            }
            count++;
            builder.append("Строка ").append(diagnostic.getLineNumber()).append(": ")
                    .append(diagnostic.getMessage(null)).append('\n');
            if (count >= 20) {
                builder.append("…\n");
                break;
            }
        }
        return builder.isEmpty() ? "Компиляция не удалась без диагностики." : builder.toString().stripTrailing();
    }

    public CompileResult compile(Path workingDirectory, String userSource) {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            return new CompileResult(false,
                    "JDK compiler недоступен. Запустите приложение на JDK 21 (не JRE): нужен javax.tools.JavaCompiler.");
        }
        if (userSource == null || userSource.isBlank()) {
            return new CompileResult(false, "Код пуст.");
        }
        if (userSource.getBytes(StandardCharsets.UTF_8).length > MAX_SOURCE_BYTES) {
            return new CompileResult(false, "Код слишком большой (лимит 200 КБ).");
        }
        try {
            Files.createDirectories(workingDirectory);
            List<Path> sources = new ArrayList<>();
            sources.add(write(workingDirectory, "Solution.java", userSource));
            sources.add(write(workingDirectory, "ListNode.java", SupportSources.LIST_NODE));
            sources.add(write(workingDirectory, "TreeNode.java", SupportSources.TREE_NODE));

            DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
            try (StandardJavaFileManager fileManager = compiler.getStandardFileManager(
                    diagnostics, null, StandardCharsets.UTF_8)) {
                Iterable<? extends JavaFileObject> units = fileManager.getJavaFileObjectsFromPaths(sources);
                List<String> options = List.of(
                        "-proc:none",
                        "-encoding", "UTF-8",
                        "--release", "21",
                        "-d", workingDirectory.toString());
                boolean success = compiler.getTask(null, fileManager, diagnostics, options, null, units).call();
                if (success) {
                    return new CompileResult(true, "");
                }
                return new CompileResult(false, format(diagnostics.getDiagnostics()));
            }
        } catch (IOException e) {
            return new CompileResult(false, "Ошибка записи исходников: " + e.getMessage());
        }
    }

    /**
     * Compiles a standalone {@code Main.java} for the free-form sandbox (no support classes).
     */
    public CompileResult compileMain(Path workingDirectory, String source) {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            return new CompileResult(false,
                    "JDK compiler недоступен. Запустите приложение на JDK 21 (не JRE).");
        }
        if (source == null || source.isBlank()) {
            return new CompileResult(false, "Код пуст.");
        }
        if (source.getBytes(StandardCharsets.UTF_8).length > MAX_SOURCE_BYTES) {
            return new CompileResult(false, "Код слишком большой (лимит 200 КБ).");
        }
        try {
            Files.createDirectories(workingDirectory);
            Path file = write(workingDirectory, "Main.java", source);
            DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
            try (StandardJavaFileManager fileManager = compiler.getStandardFileManager(
                    diagnostics, null, StandardCharsets.UTF_8)) {
                Iterable<? extends JavaFileObject> units = fileManager.getJavaFileObjectsFromPaths(List.of(file));
                List<String> options = List.of(
                        "-proc:none",
                        "-encoding", "UTF-8",
                        "--release", "21",
                        "-d", workingDirectory.toString());
                boolean success = compiler.getTask(null, fileManager, diagnostics, options, null, units).call();
                return success ? new CompileResult(true, "") : new CompileResult(false, format(diagnostics.getDiagnostics()));
            }
        } catch (IOException e) {
            return new CompileResult(false, "Ошибка записи исходников: " + e.getMessage());
        }
    }

    public record CompileResult(boolean ok, String diagnostics) {
    }
}
