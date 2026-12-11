package org.example.interviewlab.jdoc;

import org.example.interviewlab.content.ContentRepository;
import org.example.interviewlab.jdoc.engine.DocumentEngine;
import org.example.interviewlab.jdoc.engine.JDocActionRegistry;
import org.example.interviewlab.jdoc.engine.JDocActions;
import org.example.interviewlab.jdoc.integration.ExistingContentDocumentRepository;
import org.example.interviewlab.jdoc.model.Block;
import org.example.interviewlab.jdoc.model.DocRef;
import org.example.interviewlab.jdoc.model.Document;
import org.example.interviewlab.jdoc.model.DocumentMetadata;
import org.example.interviewlab.jdoc.storage.ClasspathDocumentRepository;
import org.example.interviewlab.jdoc.storage.CompositeDocumentRepository;
import org.example.interviewlab.jdoc.storage.FileDocumentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JDocEngineIntegrationTest {

    @TempDir
    Path temp;

    @Test
    void adaptsRealTopicsAndProblemsWithoutMigration() {
        ContentRepository content = ContentRepository.loadDefault();
        ExistingContentDocumentRepository adapter = new ExistingContentDocumentRepository(content);
        assertTrue(adapter.descriptors().stream().anyMatch(d -> d.id().equals("topic:java-core-oop")));
        assertTrue(adapter.descriptors().stream().anyMatch(d -> d.id().equals("problem:two-sum")));

        Document topic = adapter.find("topic:java-core-oop").orElseThrow();
        assertEquals("ООП: инкапсуляция, наследование, полиморфизм", topic.title());
        assertFalse(topic.blocks().isEmpty());
        assertTrue(topic.blocks().stream().anyMatch(Block.Heading.class::isInstance));

        Document problem = adapter.find("problem:two-sum").orElseThrow();
        assertEquals("Two Sum", problem.title());
        assertTrue(problem.blocks().stream().anyMatch(Block.CodeBlock.class::isInstance));
        assertTrue(problem.blocks().stream().anyMatch(Block.TableBlock.class::isInstance));
    }

    @Test
    void resolvesAnchorsBacklinksAndSearchAcrossRealContent() {
        ContentRepository content = ContentRepository.loadDefault();
        CompositeDocumentRepository repository = new CompositeDocumentRepository(List.of(
                new ClasspathDocumentRepository(), new ExistingContentDocumentRepository(content)));
        DocumentEngine engine = new DocumentEngine(repository, JDocActions.empty());

        assertTrue(engine.resolver().resolves(DocRef.anchor("jdoc-authoring", "overview")));
        assertFalse(engine.resolver().resolves(DocRef.anchor("jdoc-authoring", "missing")));
        assertTrue(engine.backlinks("jdoc-authoring").stream()
                .anyMatch(descriptor -> descriptor.id().equals("jdoc")));
        assertTrue(engine.search("JDoc").stream().anyMatch(hit -> hit.documentId().equals("jdoc")));
        assertTrue(engine.search("hash").stream().anyMatch(hit -> hit.documentId().startsWith("topic:")));
    }

    @Test
    void savesWritableDocumentAndRejectsBrokenReference() throws Exception {
        CompositeDocumentRepository repository = new CompositeDocumentRepository(List.of(
                new FileDocumentRepository(temp.resolve("jdoc")),
                new ExistingContentDocumentRepository(ContentRepository.loadDefault())));
        DocumentEngine engine = new DocumentEngine(repository, JDocActions.empty());
        Document valid = new Document("user-doc", "User doc", 1, DocumentMetadata.of("s"),
                List.of(), "Tests", List.of(new Block.Paragraph("p",
                List.of(new org.example.interviewlab.jdoc.model.Inline.Text("ok")))));
        engine.save(valid);
        assertTrue(engine.document("user-doc").isPresent());

        Document broken = new Document("broken-doc", "Broken", 1, DocumentMetadata.of(""),
                List.of(), "Tests", List.of(new Block.LinkBlock("l", "missing",
                new DocRef("does-not-exist", null), null)));
        assertThrows(DocumentEngine.InvalidDocumentException.class, () -> engine.save(broken));
        assertTrue(repository.find("broken-doc").isEmpty());
    }

    @Test
    void engineActionRegistryRejectsMissingArguments() {
        JDocActionRegistry actions = JDocActions.empty();
        JDocActionRegistry.ActionResult result = actions.execute("app.open-problem", java.util.Map.of());
        assertFalse(result.success());
    }
}
