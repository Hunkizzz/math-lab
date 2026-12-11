package org.example.interviewlab.jdoc.model;

import java.util.List;

/** Lightweight catalogue entry; rendering a full document is not required to show the explorer. */
public record DocumentDescriptor(
        String id,
        String title,
        String category,
        List<String> tags,
        String summary,
        String source,
        boolean readOnly) {

    public DocumentDescriptor {
        id = id == null ? "" : id.strip();
        title = title == null ? "" : title;
        category = category == null || category.isBlank() ? "Документы" : category;
        tags = tags == null ? List.of() : List.copyOf(tags);
        summary = summary == null ? "" : summary;
        source = source == null ? "" : source;
    }

    public static DocumentDescriptor of(Document document, String source, boolean readOnly) {
        return new DocumentDescriptor(document.id(), document.title(), document.category(),
                document.tags(), document.metadata().summary(), source, readOnly);
    }
}
