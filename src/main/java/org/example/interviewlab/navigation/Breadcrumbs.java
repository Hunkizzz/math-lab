package org.example.interviewlab.navigation;

import org.example.interviewlab.AppContext;
import org.example.interviewlab.i18n.I18n;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds a clickable breadcrumb trail for the current route.
 *
 * <p>Routes are hierarchical even when they are flat strings, so the trail is derived from the
 * route plus the content catalogue (topic section, problem title, design task, incident).</p>
 */
public final class Breadcrumbs {

    private Breadcrumbs() {
    }

    public static List<Crumb> forRoute(String route, AppContext context) {
        List<Crumb> crumbs = new ArrayList<>();
        crumbs.add(new Crumb(I18n.tr("nav.home"), "dashboard"));
        if (route == null || route.isBlank() || route.equals("dashboard")) {
            return crumbs;
        }
        if (route.startsWith("topics/")) {
            String id = route.substring("topics/".length());
            context.content().topic(id).ifPresent(topic -> {
                crumbs.add(new Crumb(sectionTitle(topic.section()), topic.section()));
                crumbs.add(new Crumb(topic.title(), null));
            });
            return crumbs;
        }
        if (route.startsWith("problems/")) {
            String id = route.substring("problems/".length());
            crumbs.add(new Crumb(Section.ALGORITHMS.title(), "algorithms"));
            context.content().problem(id).ifPresent(problem -> crumbs.add(new Crumb(problem.title(), null)));
            return crumbs;
        }
        if (route.startsWith("visualizers/")) {
            String id = route.substring("visualizers/".length());
            crumbs.add(new Crumb(Section.ALGORITHMS.title(), "algorithms"));
            org.example.interviewlab.algorithms.Visualizers.find(id)
                    .ifPresent(visualizer -> crumbs.add(new Crumb(visualizer.title(), null)));
            return crumbs;
        }
        if (route.startsWith("search/")) {
            crumbs.add(new Crumb(I18n.tr("nav.search"), null));
            return crumbs;
        }
        if (route.startsWith("design/")) {
            String id = route.substring("design/".length());
            crumbs.add(new Crumb(Section.SYSTEM_DESIGN.title(), "system-design"));
            context.content().systemDesignTask(id)
                    .ifPresent(task -> crumbs.add(new Crumb(task.title(), null)));
            return crumbs;
        }
        if (route.startsWith("incidents/")) {
            String id = route.substring("incidents/".length());
            crumbs.add(new Crumb(Section.KUBERNETES.title(), "kubernetes"));
            context.content().incident(id)
                    .ifPresent(incident -> crumbs.add(new Crumb(incident.title(), null)));
            return crumbs;
        }
        String labSection = labSection(route);
        if (labSection != null) {
            crumbs.add(new Crumb(sectionTitle(labSection), labSection));
            labs().stream().filter(lab -> lab.route().equals(route)).findFirst()
                    .ifPresent(lab -> crumbs.add(new Crumb(lab.title(), null)));
            return crumbs;
        }
        crumbs.add(new Crumb(sectionTitle(route), null));
        return crumbs;
    }

    private static List<Labs.LabLink> labs() {
        return Labs.all();
    }

    private static String sectionTitle(String sectionId) {
        return Section.byId(sectionId).title();
    }

    private static String labSection(String route) {
        return switch (route) {
            case "sql-playground", "nosql-lab" -> "databases";
            case "messaging-lab" -> "messaging";
            case "k8s-lab" -> "kubernetes";
            case "distributed-lab" -> "distributed";
            case "jvm-lab" -> "jvm";
            case "concurrency-lab" -> "concurrency";
            case "spring-lab" -> "spring";
            case "collections-lab" -> "collections";
            case "design-studio" -> "system-design";
            case "math-lab" -> "mathematics";
            case "interviews" -> "interviews";
            case "progress" -> "progress";
            case "review" -> "review";
            default -> null;
        };
    }

    public record Crumb(String label, String route) {
    }
}
