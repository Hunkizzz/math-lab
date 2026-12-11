package org.example.interviewlab.jdoc.ui.render;

import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import org.example.interviewlab.jdoc.model.Block;
import org.example.interviewlab.jdoc.model.Document;

import java.util.List;

/** Renders a document's blocks in order and exposes anchor nodes to the viewer. */
public final class JDocRenderer {

    private final RendererRegistry registry;
    private final JDocRenderContext context;

    public JDocRenderer(RendererRegistry registry, JDocRenderContext context) {
        this.registry = registry;
        this.context = context;
    }

    public VBox render(Document document) {
        VBox content = new VBox(10);
        content.getStyleClass().add("jdoc-document");
        content.setMinWidth(0);
        content.getChildren().addAll(renderBlocks(document.blocks()));
        return content;
    }

    public List<Node> renderBlocks(List<Block> blocks) {
        return blocks.stream().map(block -> registry.render(block, context)).toList();
    }

    public JDocRenderContext context() {
        return context;
    }

    public RendererRegistry registry() {
        return registry;
    }

    public static Node placeholder(String message) {
        Label label = new Label(message);
        label.getStyleClass().addAll("muted", "small");
        label.setWrapText(true);
        return label;
    }
}
