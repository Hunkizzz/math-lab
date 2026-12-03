package org.example.interviewlab.navigation;

import javafx.scene.Node;
import org.example.interviewlab.AppContext;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Route-based navigation with history.
 *
 * <p>A route is a plain string ({@code dashboard}, {@code problems/two-sum}, {@code topics/algo-dp}).
 * The router maps it to a view through {@link ViewRouter}; the shell only renders whatever view
 * comes back, so new sections do not touch navigation code.</p>
 */
public final class Navigator {

    private final AppContext context;
    private final List<String> history = new ArrayList<>();
    private int index = -1;
    private Consumer<Navigation> listener;
    private Function<String, Navigation> router;
    public Navigator(AppContext context) {
        this.context = context;
    }

    public static String problem(String id) {
        return "problems/" + id;
    }

    public static String topic(String id) {
        return "topics/" + id;
    }

    public static String visualizer(String id) {
        return "visualizers/" + id;
    }

    public static String section(Section section) {
        return section.id();
    }

    public static String search(String query) {
        return "search/" + URLEncoder.encode(query, StandardCharsets.UTF_8);
    }

    public void setRouter(Function<String, Navigation> router) {
        this.router = router;
    }

    public void setListener(Consumer<Navigation> listener) {
        this.listener = listener;
    }

    public void navigate(String route) {
        String normalized = route == null || route.isBlank() ? "dashboard" : route.strip();
        if (index >= 0 && history.get(index).equals(normalized)) {
            emit();
            return;
        }
        while (history.size() > index + 1) {
            history.remove(history.size() - 1);
        }
        history.add(normalized);
        index = history.size() - 1;
        emit();
    }

    /**
     * Re-renders the current route, e.g. after progress changed.
     */
    public void refresh() {
        emit();
    }

    public void back() {
        if (canBack()) {
            index--;
            emit();
        }
    }

    public void forward() {
        if (canForward()) {
            index++;
            emit();
        }
    }

    public boolean canBack() {
        return index > 0;
    }

    public boolean canForward() {
        return index >= 0 && index < history.size() - 1;
    }

    public String currentRoute() {
        return index >= 0 ? history.get(index) : "dashboard";
    }

    private void emit() {
        if (router == null || listener == null) {
            return;
        }
        Navigation navigation = router.apply(currentRoute());
        if (navigation == null) {
            navigation = router.apply("dashboard");
        }
        context.progress().state().lastRoute = currentRoute();
        listener.accept(navigation);
    }

    public AppContext context() {
        return context;
    }

    public record Navigation(String route, Node view, String title, String subtitle) {
    }
}
