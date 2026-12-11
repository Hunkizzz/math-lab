package org.example.interviewlab.jdoc.storage;

import org.example.interviewlab.jdoc.JDocJson;
import org.example.interviewlab.jdoc.model.Document;
import org.example.interviewlab.jdoc.model.DocumentDescriptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Git-friendly user document store: one JSON file per document plus a manifest with explorer
 * metadata. Writes are atomic and never touch existing learning content.
 */
public final class FileDocumentRepository implements DocumentRepository {

    private static final Pattern SAFE_ID = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._:-]*");
    private static final String MANIFEST = "manifest.json";

    private final Path root;
    private final Map<String, Document> cache = new LinkedHashMap<>();
    private JDocManifest manifest;
    private String lastError = "";

    public FileDocumentRepository(Path root) {
        this.root = root;
    }

    @Override
    public List<DocumentDescriptor> descriptors() {
        List<DocumentDescriptor> result = new ArrayList<>();
        for (JDocManifest.Entry entry : manifest().documents()) {
            result.add(new DocumentDescriptor(entry.id(), entry.title(), entry.category(),
                    entry.tags(), entry.summary(), "user", false));
        }
        return result;
    }

    @Override
    public Optional<Document> find(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        Document cached = cache.get(id);
        if (cached != null) {
            return Optional.of(cached);
        }
        JDocManifest.Entry entry = entry(id);
        if (entry == null || entry.file().isBlank()) {
            return Optional.empty();
        }
        Path file = root.resolve(entry.file()).normalize();
        if (!file.startsWith(root)) {
            lastError = "Небезопасный путь документа: " + entry.file();
            return Optional.empty();
        }
        try {
            if (!Files.isRegularFile(file)) {
                lastError = "Файл документа не найден: " + entry.file();
                return Optional.empty();
            }
            Document document = JDocJson.read(Files.readString(file, StandardCharsets.UTF_8));
            cache.put(id, document);
            lastError = "";
            return Optional.of(document);
        } catch (IOException | RuntimeException e) {
            lastError = "Не удалось прочитать " + entry.file() + ": " + e.getMessage();
            return Optional.empty();
        }
    }

    @Override
    public void save(Document document) throws IOException {
        if (document == null || !SAFE_ID.matcher(document.id()).matches()) {
            throw new IOException("Недопустимый id документа: "
                    + (document == null ? "null" : document.id()));
        }
        Files.createDirectories(root);
        String relative = document.id() + ".json";
        Path file = root.resolve(relative);
        Path temp = root.resolve(relative + ".tmp");
        Files.writeString(temp, JDocJson.write(document), StandardCharsets.UTF_8);
        try {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (java.nio.file.AtomicMoveNotSupportedException ignored) {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        }
        cache.put(document.id(), document);
        JDocManifest current = manifest();
        List<JDocManifest.Entry> entries = new ArrayList<>(current.documents());
        entries.removeIf(entry -> entry.id().equals(document.id()));
        entries.add(new JDocManifest.Entry(document.id(), document.title(), relative,
                document.category(), document.tags(), document.metadata().summary(), false));
        manifest = new JDocManifest(entries);
        writeManifest();
        lastError = "";
    }

    @Override
    public Optional<byte[]> asset(String path) {
        if (path == null || path.isBlank()) {
            return Optional.empty();
        }
        Path file = root.resolve("assets").resolve(path).normalize();
        if (!file.startsWith(root.resolve("assets")) || !Files.isRegularFile(file)) {
            return Optional.empty();
        }
        try {
            return Optional.of(Files.readAllBytes(file));
        } catch (IOException e) {
            lastError = "Не удалось прочитать ассет: " + e.getMessage();
            return Optional.empty();
        }
    }

    @Override
    public Path assetRoot() {
        return root.resolve("assets");
    }

    @Override
    public String lastError() {
        return lastError;
    }

    public Path root() {
        return root;
    }

    private JDocManifest.Entry entry(String id) {
        return manifest().documents().stream()
                .filter(entry -> entry.id().equals(id))
                .findFirst().orElse(null);
    }

    private JDocManifest manifest() {
        if (manifest != null) {
            return manifest;
        }
        Path file = root.resolve(MANIFEST);
        if (!Files.isRegularFile(file)) {
            manifest = new JDocManifest(List.of());
            return manifest;
        }
        try {
            manifest = JDocJson.mapper().readValue(Files.readString(file, StandardCharsets.UTF_8),
                    JDocManifest.class);
            if (manifest.documents() == null) {
                manifest = new JDocManifest(List.of());
            }
            lastError = "";
        } catch (IOException | RuntimeException e) {
            lastError = "Повреждён manifest JDoc: " + e.getMessage();
            manifest = new JDocManifest(List.of());
        }
        return manifest;
    }

    private void writeManifest() throws IOException {
        Path file = root.resolve(MANIFEST);
        Files.writeString(file, JDocJson.mapper().writeValueAsString(manifest),
                StandardCharsets.UTF_8);
    }
}
