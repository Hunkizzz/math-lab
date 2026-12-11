package org.example.interviewlab.jdoc.model;

/** Search result with enough context for the explorer and snippets. */
public record SearchHit(
        String documentId,
        String title,
        String category,
        String snippet,
        double score) {
}
