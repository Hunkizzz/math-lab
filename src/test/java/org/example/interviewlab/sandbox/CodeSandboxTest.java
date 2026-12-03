package org.example.interviewlab.sandbox;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Verifies the visible Java playground compiles and runs a Main class (process fallback here). */
class CodeSandboxTest {

    @TempDir
    Path temp;

    @Test
    @Timeout(60)
    void runsMainAndCapturesStdout() {
        CodeSandbox sandbox = new CodeSandbox(temp.resolve("sandbox"));
        CodeSandbox.Result result = sandbox.run("""
                public class Main {
                    public static void main(String[] args) {
                        System.out.println("hello sandbox");
                    }
                }""", "");
        assertFalse(result.compileError(), result.output());
        assertTrue(result.output().contains("hello sandbox"), result.output());
        assertNotNull(result.mode());
    }

    @Test
    @Timeout(60)
    void feedsStdinToProgram() {
        CodeSandbox sandbox = new CodeSandbox(temp.resolve("stdin"));
        CodeSandbox.Result result = sandbox.run("""
                import java.util.Scanner;

                public class Main {
                    public static void main(String[] args) {
                        Scanner scanner = new Scanner(System.in);
                        System.out.println("name=" + scanner.nextLine());
                    }
                }""", "Ada\n");
        assertFalse(result.compileError(), result.output());
        assertTrue(result.output().contains("name=Ada"), result.output());
    }

    @Test
    @Timeout(60)
    void printsCyrillicWithoutUnicodeEscapes() {
        CodeSandbox sandbox = new CodeSandbox(temp.resolve("cyrillic"));
        CodeSandbox.Result result = sandbox.run("""
                public class Main {
                    public static void main(String[] args) {
                        System.out.println("Привет, песочница!");
                    }
                }""", "");
        assertFalse(result.compileError(), result.output());
        assertTrue(result.output().contains("Привет, песочница!"), result.output());
        assertFalse(result.output().contains("\\u04"), result.output());
    }

    @Test
    @Timeout(60)
    void reportsCompilationErrors() {
        CodeSandbox sandbox = new CodeSandbox(temp.resolve("broken"));
        CodeSandbox.Result result = sandbox.run("""
                public class Main {
                    public static void main(String[] args) {
                        int x = "not an int";
                    }
                }""", "");
        assertTrue(result.compileError());
        assertTrue(result.output().toLowerCase().contains("строка")
                || result.output().toLowerCase().contains("error"), result.output());
    }
}
