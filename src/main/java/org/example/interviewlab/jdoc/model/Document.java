package org.example.interviewlab.jdoc.model;

import java.util.List;

/**
 * Persisted document. JSON is only the wire format; code always works with this typed record.
 *
 * @param schemaVersion bump when a migration is required; version 1 is the initial schema
 */
public record Document(
        String id,
        String title,
        int schemaVersion,
        DocumentMetadata metadata,
        List<String> tags,
        String category,
        List<Block> blocks) {

    public static final int CURRENT_SCHEMA = 1;

    public Document {
        id = id == null ? "" : id.strip();
        title = title == null ? "" : title.strip();
        schemaVersion = schemaVersion <= 0 ? CURRENT_SCHEMA : schemaVersion;
        metadata = metadata == null ? DocumentMetadata.of("") : metadata;
        tags = tags == null ? List.of() : List.copyOf(tags);
        category = category == null || category.isBlank() ? "Документы" : category.strip();
        blocks = blocks == null ? List.of() : List.copyOf(blocks);
    }

    public static Document empty(String id, String title) {
        return new Document(id, title, CURRENT_SCHEMA, DocumentMetadata.of(""), List.of(),
                "Документы", List.of());
    }

    public Document withBlocks(List<Block> newBlocks) {
        return new Document(id, title, schemaVersion, metadata, tags, category, newBlocks);
    }

    public Document withMetadata(DocumentMetadata newMetadata) {
        return new Document(id, title, schemaVersion, newMetadata, tags, category, blocks);
    }
}
