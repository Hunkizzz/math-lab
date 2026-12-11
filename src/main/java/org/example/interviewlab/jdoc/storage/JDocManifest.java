package org.example.interviewlab.jdoc.storage;

import java.util.List;

/** Manifest entry stores just enough metadata to build the explorer without loading documents. */
public record JDocManifest(List<Entry> documents) {

    public JDocManifest {
        documents = documents == null ? List.of() : List.copyOf(documents);
    }

    public record Entry(
            String id,
            String title,
            String file,
            String category,
            List<String> tags,
            String summary,
            boolean readOnly) {

        public Entry {
            id = id == null ? "" : id.strip();
            title = title == null ? "" : title;
            file = file == null ? "" : file.strip();
            category = category == null || category.isBlank() ? "Документы" : category;
            tags = tags == null ? List.of() : List.copyOf(tags);
            summary = summary == null ? "" : summary;
        }
    }
}
