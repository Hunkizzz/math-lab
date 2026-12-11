package org.example.interviewlab.jdoc;

import org.example.interviewlab.jdoc.model.Block;
import org.example.interviewlab.jdoc.model.DocRef;
import org.example.interviewlab.jdoc.model.Document;
import org.example.interviewlab.jdoc.model.DocumentMetadata;
import org.example.interviewlab.jdoc.model.Inline;
import org.example.interviewlab.jdoc.validation.DocumentValidator;
import org.example.interviewlab.jdoc.validation.Severity;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JDocModelTest {

    @Test
    void polymorphicDocumentRoundTrips() throws Exception {
        List<Block> blocks = new ArrayList<>();
        blocks.add(new Block.Heading("h", "Заголовок", 1, "overview"));
        blocks.add(new Block.Paragraph("p", List.of(
                new Inline.Text("plain "), new Inline.Bold("bold"),
                new Inline.Italic("italic"), new Inline.Highlight("hi"),
                new Inline.Code("code"), new Inline.Math("x^2"),
                new Inline.Link("link", new DocRef("other", "a"), null))));
        blocks.add(new Block.ListBlock("l", false, List.of(new Block.ListItem("one"))));
        blocks.add(new Block.TableBlock("t", "table", List.of("A", "B"),
                List.of(List.of("1", "2"))));
        blocks.add(new Block.CodeBlock("c", "java", "class A {}"));
        blocks.add(new Block.ImageBlock("i", "img.png", "alt", "caption"));
        blocks.add(new Block.LinkBlock("lb", "link", new DocRef("other", null), null));
        blocks.add(new Block.Callout("ca", "info", "title", List.of(new Inline.Text("body"))));
        blocks.add(new Block.Quote("q", List.of(new Inline.Text("quote")), "author"));
        blocks.add(new Block.Collapsible("co", "more",
                List.of(new Block.Paragraph("nested", List.of(new Inline.Text("nested")))), true));
        blocks.add(new Block.EmbeddedDocument("e", new DocRef("other", "a"), true));
        blocks.add(new Block.Exercise("ex", "two-sum", "", false));
        blocks.add(new Block.Quiz("qz", "Question", List.of("A", "B"), 1, "Because"));
        blocks.add(new Block.Action("a", "Run", "app.open-topic",
                Map.of("id", "java-core-oop"), "primary"));
        blocks.add(new Block.Adapter("ad", "topic", "java-core-oop", "ООП"));
        Document source = new Document("jdoc-test", "Test", 1,
                new DocumentMetadata("summary", "ru", "published", "test", Map.of("k", "v")),
                List.of("tag"), "Tests", blocks);

        String json = JDocJson.write(source);
        Document restored = JDocJson.read(json);

        assertEquals(source.id(), restored.id());
        assertEquals(source.blocks().size(), restored.blocks().size());
        assertTrue(restored.blocks().get(1) instanceof Block.Paragraph);
        assertTrue(((Block.Paragraph) restored.blocks().get(1)).inlines().get(1)
                instanceof Inline.Bold);
        assertTrue(restored.blocks().get(14) instanceof Block.Adapter);
        assertEquals("v", restored.metadata().attributes().get("k"));
    }

    @Test
    void unknownBlockTypeIsRejected() {
        String json = """
                {"id":"x","title":"X","schemaVersion":1,
                 "blocks":[{"type":"mystery","id":"m"}]}
                """;
        assertThrows(java.io.IOException.class, () -> JDocJson.read(json));
    }

    @Test
    void validationFindsDuplicateAnchorsAndBrokenReferences() {
        List<Block> blocks = List.of(
                new Block.Heading("h1", "A", 1, "same"),
                new Block.Heading("h2", "B", 2, "same"),
                new Block.LinkBlock("l", "broken", new DocRef("missing", null), null),
                new Block.Action("a", "Unknown", "app.unknown", Map.of(), "primary"));
        Document document = new Document("doc", "Doc", 1, DocumentMetadata.of(""), List.of(),
                "Tests", blocks);

        var result = new DocumentValidator(ref -> false, id -> false, path -> false)
                .validate(document);
        assertTrue(result.hasErrors());
        assertTrue(result.issues().stream().anyMatch(issue -> issue.code().equals("anchor.duplicate")));
        assertTrue(result.issues().stream().anyMatch(issue -> issue.code().equals("reference.unresolved")));
        assertTrue(result.issues().stream().anyMatch(issue -> issue.code().equals("action.unknown")));
    }

    @Test
    void permissiveValidatorAcceptsaDocumentWithoutReferences() {
        Document document = new Document("doc", "Doc", 1, DocumentMetadata.of(""), List.of(),
                "Tests", List.of(new Block.Paragraph("p", List.of(new Inline.Text("text")))));
        var result = DocumentValidator.permissive().validate(document);
        assertFalse(result.hasErrors());
        assertTrue(result.issues().isEmpty());
    }

    @Test
    void docRefParsesUriAndAnchor() {
        assertEquals("doc", DocRef.parse("jdoc:doc#h").documentId());
        assertEquals("h", DocRef.parse("doc#h").anchor());
        assertEquals("jdoc:doc", DocRef.document("doc").uri());
        assertEquals(Severity.ERROR, Severity.ERROR);
    }

    @Test
    void actionRegistryOnlyCallsRegisteredHandlersWithRequiredArguments() {
        org.example.interviewlab.jdoc.engine.JDocActionRegistry registry =
                new org.example.interviewlab.jdoc.engine.JDocActionRegistry();
        registry.register("test.echo", "Echo", java.util.Set.of("text"),
                arguments -> org.example.interviewlab.jdoc.engine.JDocActionRegistry.ActionResult
                        .ok(arguments.get("text")));
        assertTrue(registry.has("test.echo"));
        assertTrue(registry.execute("test.echo", java.util.Map.of("text", "ok")).success());
        assertFalse(registry.execute("test.echo", java.util.Map.of()).success());
        assertFalse(registry.execute("missing", java.util.Map.of()).success());
    }
}
