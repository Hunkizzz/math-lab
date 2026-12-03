package org.example.interviewlab;

import org.example.interviewlab.content.ContentRepository;
import org.example.interviewlab.databases.SqlLab;
import org.example.interviewlab.i18n.I18n;
import org.example.interviewlab.progress.ProgressService;
import org.example.interviewlab.progress.ProgressStore;
import org.example.interviewlab.runner.SolutionRunner;

import java.nio.file.Path;

/**
 * Explicit service wiring; no dependency-injection framework is needed for a desktop app.
 */
public final class AppContext {

    private final ContentRepository content;
    private final ProgressService progress;
    private final SolutionRunner runner;
    private final Path home;
    private SqlLab sqlLab;

    public AppContext(ContentRepository content, ProgressService progress, SolutionRunner runner, Path home) {
        this.content = content;
        this.progress = progress;
        this.runner = runner;
        this.home = home;
    }

    public static AppContext create() {
        String configured = System.getProperty("interviewlab.home");
        Path home = configured != null && !configured.isBlank()
                ? Path.of(configured)
                : Path.of(System.getProperty("user.home"), ".java-interview-lab");
        ContentRepository content = ContentRepository.loadDefault();
        ProgressStore store = new ProgressStore(home);
        ProgressService progress = new ProgressService(store, content);
        I18n.setLanguage(progress.state().locale == null ? "ru" : progress.state().locale);
        SolutionRunner runner = new SolutionRunner(home.resolve("runner"));
        return new AppContext(content, progress, runner, home);
    }

    public ContentRepository content() {
        return content;
    }

    public ProgressService progress() {
        return progress;
    }

    public SolutionRunner runner() {
        return runner;
    }

    public Path home() {
        return home;
    }

    /**
     * Lazily created, shared embedded SQL database for the SQL Playground.
     */
    public synchronized SqlLab sqlLab() {
        if (sqlLab == null) {
            sqlLab = new SqlLab();
        }
        return sqlLab;
    }
}
