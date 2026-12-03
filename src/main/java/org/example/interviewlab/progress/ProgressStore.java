package org.example.interviewlab.progress;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.Objects;

/**
 * JSON persistence for user progress.
 *
 * <p>Writes go to a temporary file first and are then moved over the real file, so a crash
 * mid-write cannot corrupt existing progress. A corrupt file is backed up instead of silently
 * discarding the learner's history.</p>
 */
public final class ProgressStore {

    private static final Logger log = LoggerFactory.getLogger(ProgressStore.class);
    private static final String FILE_NAME = "progress.json";

    private final Path file;
    private final Object lock = new Object();
    private final ObjectMapper mapper;
    private volatile ProgressState state;

    public ProgressStore(Path home) {
        Objects.requireNonNull(home, "home");
        this.file = home.resolve(FILE_NAME);
        this.mapper = new ObjectMapper()
                .enable(SerializationFeature.INDENT_OUTPUT)
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        this.state = load();
    }

    public static ProgressStore openDefault() {
        String configured = System.getProperty("interviewlab.home");
        Path home = configured != null && !configured.isBlank()
                ? Path.of(configured)
                : Path.of(System.getProperty("user.home"), ".java-interview-lab");
        return new ProgressStore(home);
    }

    public Path file() {
        return file;
    }

    public ProgressState state() {
        return state;
    }

    public Object lock() {
        return lock;
    }

    private ProgressState load() {
        if (!Files.exists(file)) {
            return new ProgressState();
        }
        try {
            ProgressState loaded = mapper.readValue(file.toFile(), ProgressState.class);
            return loaded == null ? new ProgressState() : loaded;
        } catch (IOException e) {
            log.warn("Не удалось прочитать {}: {}. Файл сохранён как резервная копия.", file, e.getMessage());
            try {
                Files.copy(file, file.resolveSibling(FILE_NAME + ".corrupt-" + Instant.now().toEpochMilli()),
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException copyError) {
                log.warn("Не удалось сохранить резервную копию: {}", copyError.getMessage());
            }
            return new ProgressState();
        }
    }

    /**
     * Persists the current state atomically. Returns false when the write failed.
     */
    public boolean save() {
        synchronized (lock) {
            try {
                Files.createDirectories(file.getParent());
                Path temp = file.resolveSibling(FILE_NAME + ".tmp");
                mapper.writeValue(temp.toFile(), state);
                try {
                    Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING,
                            StandardCopyOption.ATOMIC_MOVE);
                } catch (IOException atomicFailure) {
                    Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
                }
                return true;
            } catch (IOException e) {
                log.error("Не удалось сохранить прогресс в {}: {}", file, e.getMessage());
                return false;
            }
        }
    }

    /**
     * Replaces the whole state; used by "reset progress" and by tests.
     */
    public void replace(ProgressState newState) {
        synchronized (lock) {
            this.state = Objects.requireNonNull(newState, "newState");
            save();
        }
    }
}
