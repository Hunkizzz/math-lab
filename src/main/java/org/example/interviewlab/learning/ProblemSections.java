package org.example.interviewlab.learning;

import org.example.interviewlab.content.Problem;

import java.util.Locale;

/**
 * Maps a problem category to the section that owns it, so section pages can show practice.
 */
public final class ProblemSections {

    private ProblemSections() {
    }

    public static String sectionOf(Problem problem) {
        String category = problem.category().toLowerCase(Locale.ROOT);
        String tags = String.join(" ", problem.tags()).toLowerCase(Locale.ROOT);
        if (category.contains("mathemat") || tags.contains("mathematics")) {
            return "mathematics";
        }
        if (category.contains("matrix") || category.contains("matrices")) {
            return "algorithms";
        }
        if (category.contains("string") || category.contains("word")) {
            return "algorithms";
        }
        if (category.contains("collection")) {
            return "collections";
        }
        if (category.contains("concurrency") || tags.contains("concurrency") || tags.contains("thread")) {
            return "concurrency";
        }
        if (category.contains("jvm") || tags.contains("jvm") || tags.contains("gc")) {
            return "jvm";
        }
        if (category.contains("sql") || category.contains("database")) {
            return "databases";
        }
        if (category.contains("messaging") || category.contains("kafka")) {
            return "messaging";
        }
        if (category.contains("kubernetes") || category.contains("sre")) {
            return "kubernetes";
        }
        if (category.contains("system design")) {
            return "system-design";
        }
        if (category.contains("architecture")) {
            return "architecture";
        }
        if (category.contains("distributed")) {
            return "distributed";
        }
        if (category.contains("spring")) {
            return "spring";
        }
        return "algorithms";
    }
}
