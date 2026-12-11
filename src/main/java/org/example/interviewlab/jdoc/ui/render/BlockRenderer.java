package org.example.interviewlab.jdoc.ui.render;

import javafx.scene.Node;
import org.example.interviewlab.jdoc.model.Block;

/** One renderer per block type; implementations are registered, not switched centrally. */
@FunctionalInterface
public interface BlockRenderer<T extends Block> {
    Node render(T block, JDocRenderContext context);
}
