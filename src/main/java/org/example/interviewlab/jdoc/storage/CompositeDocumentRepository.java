package org.example.interviewlab.jdoc.storage;

import org.example.interviewlab.jdoc.model.Document;
import org.example.interviewlab.jdoc.model.DocumentDescriptor;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Combines built-in, user and real-content adapter repositories behind one interface. */
public final class CompositeDocumentRepository implements DocumentRepository {

    private final List<DocumentRepository> repositories;
    private String lastError = "";

    public CompositeDocumentRepository(List<DocumentRepository> repositories) {
        this.repositories = repositories == null ? List.of() : List.copyOf(repositories);
    }

    @Override
    public List<DocumentDescriptor> descriptors() {
        List<DocumentDescriptor> result = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (DocumentRepository repository : repositories) {
            for (DocumentDescriptor descriptor : repository.descriptors()) {
                if (seen.add(descriptor.id())) {
                    result.add(descriptor);
                }
            }
        }
        return result;
    }

    @Override
    public Optional<Document> find(String id) {
        for (DocumentRepository repository : repositories) {
            Optional<Document> document = repository.find(id);
            if (document.isPresent()) {
                return document;
            }
            if (!repository.lastError().isBlank()) {
                lastError = repository.lastError();
            }
        }
        return Optional.empty();
    }

    @Override
    public void save(Document document) throws IOException {
        for (DocumentRepository repository : repositories) {
            try {
                repository.save(document);
                return;
            } catch (UnsupportedOperationException ignored) {
                // try the next writable repository
            }
        }
        throw new IOException("Нет доступного хранилища для записи документа");
    }

    @Override
    public Optional<byte[]> asset(String path) {
        for (DocumentRepository repository : repositories) {
            Optional<byte[]> asset = repository.asset(path);
            if (asset.isPresent()) {
                return asset;
            }
        }
        return Optional.empty();
    }

    @Override
    public Path assetRoot() {
        return repositories.stream().map(DocumentRepository::assetRoot)
                .filter(java.util.Objects::nonNull).findFirst().orElse(null);
    }

    @Override
    public String lastError() {
        return lastError;
    }

    public List<DocumentRepository> repositories() {
        return repositories;
    }
}
