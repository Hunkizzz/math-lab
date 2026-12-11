package org.example.interviewlab.jdoc;

import javafx.application.Platform;
import javafx.scene.Node;
import org.example.interviewlab.content.ContentRepository;
import org.example.interviewlab.jdoc.engine.DocumentEngine;
import org.example.interviewlab.jdoc.engine.JDocActions;
import org.example.interviewlab.jdoc.integration.ExistingContentDocumentRepository;
import org.example.interviewlab.jdoc.model.Block;
import org.example.interviewlab.jdoc.model.DocRef;
import org.example.interviewlab.jdoc.model.Document;
import org.example.interviewlab.jdoc.model.DocumentMetadata;
import org.example.interviewlab.jdoc.model.Inline;
import org.example.interviewlab.jdoc.storage.CompositeDocumentRepository;
import org.example.interviewlab.jdoc.ui.render.JDocRenderContext;
import org.example.interviewlab.jdoc.ui.render.JDocRenderer;
import org.example.interviewlab.jdoc.ui.render.StandardBlockRenderers;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JDocRendererTest {

    @Test
    @Timeout(60)
    void everyStandardBlockHasARenderer() throws Exception {
        Assumptions.assumeFalse(java.awt.GraphicsEnvironment.isHeadless(), "display required");
        try {
            Platform.startup(() -> {
            });
        } catch (IllegalStateException ignored) {
        }
        AtomicReference<Throwable> failure = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                CompositeDocumentRepository repository = new CompositeDocumentRepository(List.of(
                        new ExistingContentDocumentRepository(ContentRepository.loadDefault())));
                DocumentEngine engine = new DocumentEngine(repository, JDocActions.empty());
                List<Block> blocks = List.of(
                        new Block.Heading("h", "Heading", 1, "h"),
                        new Block.Paragraph("p", List.of(new Inline.Text("text"),
                                new Inline.Bold("bold"), new Inline.Link("link",
                                        new DocRef("topic:java-core-oop", null), null))),
                        new Block.ListBlock("l", false, List.of(new Block.ListItem("item"))),
                        new Block.TableBlock("t", "cap", List.of("A"), List.of(List.of("1"))),
                        new Block.CodeBlock("c", "java", "class A {}"),
                        new Block.ImageBlock("i", "missing.png", "alt", "caption"),
                        new Block.LinkBlock("lb", "Link", new DocRef("topic:java-core-oop", null), null),
                        new Block.Callout("ca", "info", "Title", List.of(new Inline.Text("body"))),
                        new Block.Quote("q", List.of(new Inline.Text("quote")), "author"),
                        new Block.Collapsible("co", "More", List.of(new Block.Paragraph("p2",
                                List.of(new Inline.Text("nested")))), true),
                        new Block.EmbeddedDocument("e", new DocRef("topic:java-core-oop", null), true),
                        new Block.Exercise("ex", "two-sum", "", false),
                        new Block.Quiz("qz", "Q?", List.of("A", "B"), 0, "because"),
                        new Block.Action("a", "Run", "app.open-topic",
                                Map.of("id", "java-core-oop"), "primary"),
                        new Block.Adapter("ad", "topic", "java-core-oop", "Topic"));
                Document document = new Document("render-test", "Render", 1,
                        DocumentMetadata.of(""), List.of(), "Tests", blocks);
                JDocRenderContext context = new JDocRenderContext(engine, ref -> {
                }, message -> {
                }, 0);
                JDocRenderer renderer = new JDocRenderer(StandardBlockRenderers.registry(), context);
                Node node = renderer.render(document);
                assertNotNull(node);
                assertTrue(context.anchors().containsKey("h"));
                assertTrue(StandardBlockRenderers.registry().size() >= 15);
            } catch (Throwable error) {
                failure.set(error);
            } finally {
                done.countDown();
            }
        });
        assertTrue(done.await(45, TimeUnit.SECONDS));
        if (failure.get() != null) {
            throw new AssertionError(failure.get());
        }
    }
}
