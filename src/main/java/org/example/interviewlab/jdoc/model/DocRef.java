package org.example.interviewlab.jdoc.model;

import java.util.Objects;

/**
 * Stable reference to a document and an optional heading anchor.
 *
 * <p>References use IDs, never file paths. The URI form is useful in JSON and actions:
 * {@code jdoc:topic:java-core#overview}, {@code problem:two-sum}.</p>
 */
public record DocRef(String documentId, String anchor) {

    public DocRef {
        documentId = documentId == null ? "" : documentId.strip();
        anchor = anchor == null || anchor.isBlank() ? null : anchor.strip();
        if (documentId.isEmpty()) {
            throw new IllegalArgumentException("documentId must not be blank");
        }
    }

    public static DocRef document(String id) {
        return new DocRef(id, null);
    }

    public static DocRef anchor(String id, String anchor) {
        return new DocRef(id, anchor);
    }

    /** Accepts both {@code id#anchor} and the explicit {@code jdoc:id#anchor} form. */
    public static DocRef parse(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("empty reference");
        }
        String raw = value.strip();
        if (raw.startsWith("jdoc:")) {
            raw = raw.substring("jdoc:".length());
        }
        int hash = raw.indexOf('#');
        return hash < 0
                ? document(raw)
                : anchor(raw.substring(0, hash), raw.substring(hash + 1));
    }

    public String uri() {
        return "jdoc:" + documentId + (anchor == null ? "" : "#" + anchor);
    }

    public boolean sameDocument(DocRef other) {
        return other != null && Objects.equals(documentId, other.documentId);
    }
}
