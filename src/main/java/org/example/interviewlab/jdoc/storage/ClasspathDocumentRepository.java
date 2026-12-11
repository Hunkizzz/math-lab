package org.example.interviewlab.jdoc.storage;

import org.example.interviewlab.jdoc.JDocJson;
import org.example.interviewlab.jdoc.model.Document;
import org.example.interviewlab.jdoc.model.DocumentDescriptor;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Read-only built-in documents from the application classpath. The manifest is the only index;
 * documents are deserialized on first open and cached afterwards.
 */
public final class ClasspathDocumentRepository implements DocumentRepository {

    private static final String MANIFEST = "content/jdoc/manifest.json";

    private final Map<String, Document> cache = new LinkedHashMap<>();
    private JDocManifest manifest;
    private String lastError = "";

    @Override
    public List<DocumentDescriptor> descriptors() {
        List<DocumentDescriptor> result = new ArrayList<>();
        for (JDocManifest.Entry entry : manifest().documents()) {
            result.add(new DocumentDescriptor(entry.id(), entry.title(), entry.category(),
                    entry.tags(), entry.summary(), "built-in", true));
        }
        return result;
    }

    @Override
    public Optional<Document> find(String id) {
        Document cached = cache.get(id);
        if (cached != null) {
            return Optional.of(cached);
        }
        JDocManifest.Entry entry = manifest().documents().stream()
                .filter(candidate -> candidate.id().equals(id)).findFirst().orElse(null);
        if (entry == null || entry.file().isBlank()) {
            return Optional.empty();
        }
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream(entry.file())) {
            if (stream == null) {
                lastError = "Встроенный документ не найден: " + entry.file();
                return Optional.empty();
            }
            Document document = JDocJson.read(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
            cache.put(id, document);
            return Optional.of(document);
        } catch (IOException | RuntimeException e) {
            lastError = "Не удалось прочитать встроенный документ " + id + ": " + e.getMessage();
            return Optional.empty();
        }
    }

    @Override
    public Optional<byte[]> asset(String path) {
        if (path == null || path.isBlank()) {
            return Optional.empty();
        }
        try (InputStream stream = getClass().getClassLoader()
                .getResourceAsStream("content/jdoc/assets/" + path)) {
            return stream == null ? Optional.empty() : Optional.of(stream.readAllBytes());
        } catch (IOException e) {
            lastError = "Не удалось прочитать встроенный ассет: " + e.getMessage();
            return Optional.empty();
        }
    }

    @Override
    public String lastError() {
        return lastError;
    }

    private JDocManifest manifest() {
        if (manifest != null) {
            return manifest;
        }
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream(MANIFEST)) {
            if (stream == null) {
                manifest = new JDocManifest(List.of());
                return manifest;
            }
            manifest = JDocJson.mapper().readValue(
                    new String(stream.readAllBytes(), StandardCharsets.UTF_8), JDocManifest.class);
            if (manifest.documents() == null) {
                manifest = new JDocManifest(List.of());
            }
        } catch (IOException | RuntimeException e) {
            lastError = "Повреждён встроенный manifest JDoc: " + e.getMessage();
            manifest = new JDocManifest(List.of());
        }
        return manifest;
    }
}
