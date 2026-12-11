package org.example.interviewlab.navigation;

import org.example.interviewlab.i18n.I18n;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Top-level navigation sections, in sidebar order. Titles are localized at call time.
 */
public enum Section {
    DASHBOARD("dashboard", "section.dashboard", "group.overview", "▦"),
    JDOC("jdoc", "section.jdoc", "group.overview", "▤"),
    LEARNING_PATH("path", "section.path", "group.overview", "⇢"),
    ALGORITHMS("algorithms", "section.algorithms", "group.practice", "◆"),
    SANDBOX("sandbox", "section.sandbox", "group.practice", "⌘"),
    JAVA_CORE("java-core", "section.java-core", "group.java", "☕"),
    COLLECTIONS("collections", "section.collections", "group.java", "▤"),
    JVM("jvm", "section.jvm", "group.java", "⚙"),
    CONCURRENCY("concurrency", "section.concurrency", "group.java", "⚡"),
    SPRING("spring", "section.spring", "group.backend", "❖"),
    DATABASES("databases", "section.databases", "group.backend", "⌗"),
    MESSAGING("messaging", "section.messaging", "group.backend", "⇄"),
    DISTRIBUTED("distributed", "section.distributed", "group.architecture", "⬡"),
    KUBERNETES("kubernetes", "section.kubernetes", "group.architecture", "☸"),
    SYSTEM_DESIGN("system-design", "section.system-design", "group.architecture", "▣"),
    ARCHITECTURE("architecture", "section.architecture", "group.architecture", "◫"),
    MATHEMATICS("mathematics", "section.mathematics", "group.mathematics", "∑"),
    INTERVIEWS("interviews", "section.interviews", "group.career", "★"),
    PROGRESS("progress", "section.progress", "group.career", "◔"),
    REVIEW("review", "section.review", "group.career", "↻");

    private static final List<String> GROUP_ORDER = List.of(
            "group.overview", "group.practice", "group.java", "group.backend",
            "group.architecture", "group.mathematics", "group.career");

    private final String id;
    private final String titleKey;
    private final String groupKey;
    private final String icon;

    Section(String id, String titleKey, String groupKey, String icon) {
        this.id = id;
        this.titleKey = titleKey;
        this.groupKey = groupKey;
        this.icon = icon;
    }

    public static Section byId(String id) {
        for (Section section : values()) {
            if (section.id.equals(id)) {
                return section;
            }
        }
        return DASHBOARD;
    }

    /**
     * Groups in display order, each with its sections.
     */
    public static List<List<Section>> groups() {
        List<List<Section>> groups = new ArrayList<>();
        for (String groupKey : GROUP_ORDER) {
            List<Section> sections = Arrays.stream(values())
                    .filter(section -> section.groupKey.equals(groupKey))
                    .toList();
            if (!sections.isEmpty()) {
                groups.add(sections);
            }
        }
        return groups;
    }

    public String id() {
        return id;
    }

    public String title() {
        return I18n.tr(titleKey);
    }

    public String titleKey() {
        return titleKey;
    }

    public String group() {
        return I18n.tr(groupKey);
    }

    public String groupKey() {
        return groupKey;
    }

    public String icon() {
        return icon;
    }
}
