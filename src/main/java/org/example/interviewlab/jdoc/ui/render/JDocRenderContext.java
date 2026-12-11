package org.example.interviewlab.jdoc.ui.render;

import org.example.interviewlab.jdoc.engine.DocumentEngine;
import org.example.interviewlab.jdoc.model.DocRef;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * State passed to renderers. It is the only bridge between the document engine and JavaFX;
 * renderers cannot reach repositories or mutable application internals directly.
 */
public final class JDocRenderContext {

    private final DocumentEngine engine;
    private final Consumer<DocRef> openDocument;
    private final Consumer<String> status;
    private final Map<String, javafx.scene.Node> anchors = new LinkedHashMap<>();
    private final int depth;

    public JDocRenderContext(DocumentEngine engine, Consumer<DocRef> openDocument,
                             Consumer<String> status, int depth) {
        this.engine = engine;
        this.openDocument = openDocument == null ? ref -> {
        } : openDocument;
        this.status = status == null ? message -> {
        } : status;
        this.depth = depth;
    }

    public DocumentEngine engine() {
        return engine;
    }

    public void open(DocRef reference) {
        if (reference != null) {
            openDocument.accept(reference);
        }
    }

    public void status(String message) {
        status.accept(message == null ? "" : message);
    }

    public Optional<byte[]> asset(String path) {
        return engine.asset(path);
    }

    public Map<String, javafx.scene.Node> anchors() {
        return anchors;
    }

    public void registerAnchor(String anchor, javafx.scene.Node node) {
        if (anchor != null && !anchor.isBlank() && node != null) {
            anchors.put(anchor, node);
        }
    }

    public int depth() {
        return depth;
    }

    public JDocRenderContext nested() {
        return new JDocRenderContext(engine, openDocument, status, depth + 1);
    }
}
