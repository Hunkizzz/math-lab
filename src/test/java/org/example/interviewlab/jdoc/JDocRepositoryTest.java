package org.example.interviewlab.jdoc;

import org.example.interviewlab.jdoc.model.Block;
import org.example.interviewlab.jdoc.model.Document;
import org.example.interviewlab.jdoc.model.DocumentMetadata;
import org.example.interviewlab.jdoc.storage.ClasspathDocumentRepository;
import org.example.interviewlab.jdoc.storage.FileDocumentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JDocRepositoryTest {

    @TempDir
    Path temp;

    @Test
    void savesLoadsAndCachesUserDocument() throws Exception {
        FileDocumentRepository repository = new FileDocumentRepository(temp.resolve("jdoc"));
        Document document = new Document("my-doc", "My doc", 1,
                new DocumentMetadata("summary", "ru", "published", "user", java.util.Map.of()),
                List.of("one"), "Tests",
                List.of(new Block.Paragraph("p", List.of(new org.example.interviewlab.jdoc.model.Inline.Text("body")))));

        repository.save(document);

        assertTrue(Files.isRegularFile(temp.resolve("jdoc").resolve("manifest.json")));
        assertTrue(Files.isRegularFile(temp.resolve("jdoc").resolve("my-doc.json")));
        assertEquals(1, repository.descriptors().size());
        assertEquals("My doc", repository.find("my-doc").orElseThrow().title());
        assertEquals("My doc", repository.find("my-doc").orElseThrow().title());

        FileDocumentRepository reopened = new FileDocumentRepository(temp.resolve("jdoc"));
        assertEquals("My doc", reopened.find("my-doc").orElseThrow().title());
    }

    @Test
    void missingDocumentAndInvalidJsonAreGraceful() throws Exception {
        Path root = temp.resolve("jdoc");
        Files.createDirectories(root);
        Files.writeString(root.resolve("broken.json"), "{ not json");
        Files.writeString(root.resolve("manifest.json"), """
                {"documents":[{"id":"broken","title":"Broken","file":"broken.json",
                "category":"Tests","tags":[],"summary":"","readOnly":false}]}
                """);
        FileDocumentRepository repository = new FileDocumentRepository(root);

        assertTrue(repository.find("missing").isEmpty());
        assertTrue(repository.find("broken").isEmpty());
        assertFalse(repository.lastError().isBlank());
    }

    @Test
    void builtInDocumentsHaveManifestAndLoadLazily() {
        ClasspathDocumentRepository repository = new ClasspathDocumentRepository();
        assertTrue(repository.descriptors().stream().anyMatch(descriptor -> descriptor.id().equals("jdoc")));
        assertEquals("JDoc: документация как интерфейс",
                repository.find("jdoc").orElseThrow().title());
        assertTrue(repository.find("jdoc-authoring").isPresent());
    }

    @Test
    void invalidIdCannotBeSaved() {
        FileDocumentRepository repository = new FileDocumentRepository(temp.resolve("jdoc"));
        Document document = new Document("../escape", "Bad", 1, DocumentMetadata.of(""), List.of(),
                "Tests", List.of());
        org.junit.jupiter.api.Assertions.assertThrows(java.io.IOException.class,
                () -> repository.save(document));
    }
}
