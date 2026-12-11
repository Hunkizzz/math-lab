package org.example.interviewlab.jdoc.ui.render;

import javafx.scene.Node;
import javafx.scene.control.Label;
import org.example.interviewlab.jdoc.model.Block;

import java.util.LinkedHashMap;
import java.util.Map;

/** Type-to-renderer registry with an explicit placeholder for unknown block implementations. */
public final class RendererRegistry {

    private final Map<Class<? extends Block>, BlockRenderer<?>> renderers = new LinkedHashMap<>();

    public <T extends Block> RendererRegistry register(Class<T> type, BlockRenderer<T> renderer) {
        renderers.put(type, renderer);
        return this;
    }

    public boolean supports(Class<? extends Block> type) {
        return renderers.containsKey(type);
    }

    public Node render(Block block, JDocRenderContext context) {
        if (block == null) {
            return missing("Пустой блок");
        }
        BlockRenderer<?> renderer = renderers.get(block.getClass());
        if (renderer == null) {
            return missing("Нет renderer для " + block.getClass().getSimpleName());
        }
        @SuppressWarnings("unchecked")
        BlockRenderer<Block> typed = (BlockRenderer<Block>) renderer;
        return typed.render(block, context);
    }

    public int size() {
        return renderers.size();
    }

    private static Node missing(String message) {
        Label label = new Label(message);
        label.getStyleClass().addAll("muted", "small");
        label.setWrapText(true);
        return label;
    }
}
