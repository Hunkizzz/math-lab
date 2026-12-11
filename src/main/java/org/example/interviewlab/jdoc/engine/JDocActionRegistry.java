package org.example.interviewlab.jdoc.engine;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Explicit allow-list of documentation actions. A JSON document can only refer to an ID that was
 * registered by application code; it can never name a Java method or execute a script.
 */
public final class JDocActionRegistry {

    public record ActionResult(boolean success, String message) {
        public static ActionResult ok(String message) {
            return new ActionResult(true, message == null ? "" : message);
        }

        public static ActionResult failed(String message) {
            return new ActionResult(false, message == null ? "Действие не выполнено" : message);
        }
    }

    @FunctionalInterface
    public interface Handler {
        ActionResult execute(Map<String, String> arguments);
    }

    public record ActionSpec(String id, String description, Set<String> requiredArguments,
                             Handler handler) {
        public ActionSpec {
            id = id == null ? "" : id.strip();
            description = description == null ? "" : description;
            requiredArguments = requiredArguments == null ? Set.of() : Set.copyOf(requiredArguments);
        }
    }

    private final Map<String, ActionSpec> actions = new LinkedHashMap<>();

    public void register(String id, String description, Set<String> required, Handler handler) {
        ActionSpec spec = new ActionSpec(id, description, required, handler);
        if (spec.id().isBlank() || handler == null) {
            throw new IllegalArgumentException("Action id and handler are required");
        }
        if (actions.putIfAbsent(spec.id(), spec) != null) {
            throw new IllegalStateException("Duplicate JDoc action: " + spec.id());
        }
    }

    public boolean has(String id) {
        return actions.containsKey(id);
    }

    public Optional<ActionSpec> find(String id) {
        return Optional.ofNullable(actions.get(id));
    }

    public List<ActionSpec> all() {
        return new ArrayList<>(actions.values());
    }

    public ActionResult execute(String id, Map<String, String> arguments) {
        ActionSpec spec = actions.get(id);
        if (spec == null) {
            return ActionResult.failed("Действие не зарегистрировано: " + id);
        }
        Map<String, String> safeArguments = arguments == null ? Map.of() : Map.copyOf(arguments);
        for (String required : spec.requiredArguments()) {
            String value = safeArguments.get(required);
            if (value == null || value.isBlank()) {
                return ActionResult.failed("Не хватает аргумента «" + required + "»");
            }
        }
        try {
            return spec.handler().execute(safeArguments);
        } catch (RuntimeException e) {
            return ActionResult.failed("Ошибка действия: " + e.getMessage());
        }
    }
}
