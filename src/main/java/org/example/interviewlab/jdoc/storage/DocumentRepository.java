package org.example.interviewlab.jdoc.storage;

import org.example.interviewlab.jdoc.model.Document;
import org.example.interviewlab.jdoc.model.DocumentDescriptor;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/**
 * Storage abstraction. Implementations may be read-only (classpath or existing domain content)
 * or writable (user documents).
 */
public interface DocumentRepository {

    List<DocumentDescriptor> descriptors();

    Optional<Document> find(String id);

    default void save(Document document) throws IOException {
        throw new UnsupportedOperationException("Repository is read-only");
    }

    default Optional<byte[]> asset(String path) {
        return Optional.empty();
    }

    default Path assetRoot() {
        return null;
    }

    default String lastError() {
        return "";
    }
}
