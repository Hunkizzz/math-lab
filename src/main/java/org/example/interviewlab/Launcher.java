package org.example.interviewlab;

/**
 * Process entry point.
 *
 * <p>The JVM refuses to start a main class that extends {@link javafx.application.Application}
 * when the JavaFX modules are on the classpath instead of the module path ("JavaFX runtime
 * components are missing"). Routing through a plain launcher class avoids that check while
 * still letting the application run as a regular, non-modular Gradle project.</p>
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        InterviewLabApplication.main(args);
    }
}
