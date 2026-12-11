package org.example.interviewlab.jdoc.engine;

import org.example.interviewlab.AppContext;
import org.example.interviewlab.content.Problem;
import org.example.interviewlab.content.Topic;
import org.example.interviewlab.jdoc.model.DocRef;
import org.example.interviewlab.navigation.Navigator;

import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/** Registers the small, auditable set of actions available from documents. */
public final class JDocActions {

    private JDocActions() {
    }

    public static JDocActionRegistry standard(AppContext context, Navigator navigator,
                                              Consumer<DocRef> openDocument) {
        JDocActionRegistry registry = new JDocActionRegistry();
        registry.register("app.open-topic", "Открыть тему приложения", Set.of("id"), arguments -> {
            String id = arguments.get("id").strip();
            Topic topic = context.content().topic(id).orElse(null);
            if (topic == null) {
                return JDocActionRegistry.ActionResult.failed("Тема не найдена: " + id);
            }
            navigator.navigate(Navigator.topic(id));
            return JDocActionRegistry.ActionResult.ok("Открыта тема: " + topic.title());
        });
        registry.register("app.open-problem", "Открыть задачу в тренажёре", Set.of("id"), arguments -> {
            String id = arguments.get("id").strip();
            Problem problem = context.content().problem(id).orElse(null);
            if (problem == null) {
                return JDocActionRegistry.ActionResult.failed("Задача не найдена: " + id);
            }
            navigator.navigate(Navigator.problem(id));
            return JDocActionRegistry.ActionResult.ok("Открыта задача: " + problem.title());
        });
        registry.register("app.open-math-lab", "Открыть математическую лабораторию", Set.of(), arguments -> {
            navigator.navigate("math-lab");
            return JDocActionRegistry.ActionResult.ok("Открыта математическая лаборатория");
        });
        registry.register("app.open-visualizer", "Открыть визуализатор", Set.of("id"), arguments -> {
            String id = arguments.get("id").strip();
            if (!org.example.interviewlab.algorithms.Visualizers.has(id)) {
                return JDocActionRegistry.ActionResult.failed("Визуализатор не найден: " + id);
            }
            navigator.navigate(Navigator.visualizer(id));
            return JDocActionRegistry.ActionResult.ok("Открыт визуализатор");
        });
        registry.register("jdoc.open-document", "Открыть документ JDoc", Set.of("id"), arguments -> {
            try {
                openDocument.accept(DocRef.parse(arguments.get("id")));
                return JDocActionRegistry.ActionResult.ok("Документ открыт");
            } catch (RuntimeException e) {
                return JDocActionRegistry.ActionResult.failed("Некорректная ссылка: "
                        + e.getMessage());
            }
        });
        registry.register("progress.toggle-topic", "Отметить тему изученной или неизученной",
                Set.of("id"), arguments -> {
                    String id = arguments.get("id").strip();
                    if (context.content().topic(id).isEmpty()) {
                        return JDocActionRegistry.ActionResult.failed("Тема не найдена: " + id);
                    }
                    context.progress().toggleTopicCompleted(id);
                    context.progress().store().save();
                    return JDocActionRegistry.ActionResult.ok("Прогресс темы обновлён");
                });
        return registry;
    }

    /** Useful for validation tests and contexts without a running shell. */
    public static JDocActionRegistry empty() {
        return new JDocActionRegistry();
    }

    public static Map<String, String> args(String key, String value) {
        return Map.of(key, value);
    }
}
