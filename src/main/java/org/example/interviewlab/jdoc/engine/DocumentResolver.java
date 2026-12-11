package org.example.interviewlab.jdoc.engine;

import org.example.interviewlab.jdoc.model.Block;
import org.example.interviewlab.jdoc.model.DocRef;
import org.example.interviewlab.jdoc.model.Document;
import org.example.interviewlab.jdoc.storage.DocumentRepository;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/** Resolves stable document IDs and heading anchors without exposing file paths. */
public final class DocumentResolver {

    private final DocumentRepository repository;

    public DocumentResolver(DocumentRepository repository) {
        this.repository = repository;
    }

    public Optional<Document> resolve(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        return repository.find(parseId(id));
    }

    public Optional<Document> resolve(DocRef reference) {
        return reference == null ? Optional.empty() : repository.find(reference.documentId());
    }

    public boolean resolves(DocRef reference) {
        if (reference == null) {
            return false;
        }
        Optional<Document> document = repository.find(reference.documentId());
        if (document.isEmpty()) {
            return false;
        }
        if (reference.anchor() == null) {
            return true;
        }
        return anchors(document.get()).contains(reference.anchor());
    }

    public Set<String> anchors(Document document) {
        Set<String> anchors = new HashSet<>();
        collect(document.blocks(), anchors);
        return anchors;
    }

    public Optional<String> title(String id) {
        return repository.descriptors().stream()
                .filter(descriptor -> descriptor.id().equals(id))
                .map(org.example.interviewlab.jdoc.model.DocumentDescriptor::title)
                .findFirst();
    }

    private static void collect(java.util.List<Block> blocks, Set<String> anchors) {
        for (Block block : blocks) {
            if (block instanceof Block.Heading heading && heading.anchor() != null) {
                anchors.add(heading.anchor());
            }
            if (block instanceof Block.Collapsible collapsible) {
                collect(collapsible.blocks(), anchors);
            }
        }
    }

    private static String parseId(String value) {
        String raw = value.strip();
        if (raw.startsWith("jdoc:")) {
            raw = raw.substring("jdoc:".length());
        }
        int hash = raw.indexOf('#');
        return hash < 0 ? raw : raw.substring(0, hash);
    }
}
