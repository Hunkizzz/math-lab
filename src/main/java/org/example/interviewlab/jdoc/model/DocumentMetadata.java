package org.example.interviewlab.jdoc.model;

import java.util.Map;

/** Human-facing metadata kept separate from the block content. */
public record DocumentMetadata(
        String summary,
        String locale,
        String status,
        String source,
        Map<String, String> attributes) {

    public DocumentMetadata {
        summary = summary == null ? "" : summary;
        locale = locale == null || locale.isBlank() ? "ru" : locale.strip();
        status = status == null || status.isBlank() ? "published" : status.strip();
        source = source == null ? "" : source.strip();
        attributes = attributes == null ? Map.of() : Map.copyOf(attributes);
    }

    public static DocumentMetadata of(String summary) {
        return new DocumentMetadata(summary, "ru", "published", "", Map.of());
    }
}
