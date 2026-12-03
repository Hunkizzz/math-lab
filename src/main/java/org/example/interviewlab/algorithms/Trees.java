package org.example.interviewlab.algorithms;

import org.example.interviewlab.visualization.Scene;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Helpers shared by tree visualisers: level-order parsing and immutable tree snapshots.
 */
public final class Trees {

    private Trees() {
    }

    public static Integer[] parseLevelOrder(String text) {
        String cleaned = text.strip().replace("[", "").replace("]", "");
        if (cleaned.isBlank()) {
            throw new AbstractVisualizer.VisualizerInputException("Пустой уровень дерева");
        }
        String[] tokens = cleaned.split("[,;\\s]+");
        Integer[] values = new Integer[tokens.length];
        for (int i = 0; i < tokens.length; i++) {
            String token = tokens[i].strip();
            if (token.isEmpty() || token.equalsIgnoreCase("null") || token.equals("—") || token.equals("#")) {
                values[i] = null;
            } else {
                try {
                    values[i] = Integer.parseInt(token);
                } catch (NumberFormatException e) {
                    throw new AbstractVisualizer.VisualizerInputException("Ожидалось число или null: " + token);
                }
            }
        }
        return values;
    }

    /**
     * Builds a tree from a LeetCode-style level-order array where {@code null} marks a missing
     * child. Node ids are positional ({@code n0}, {@code n1}, ...) so duplicate values remain
     * distinguishable in the visualisation.
     */
    public static Scene.Node build(Integer[] levelOrder) {
        if (levelOrder.length == 0 || levelOrder[0] == null) {
            return null;
        }
        NodeBuilder root = new NodeBuilder(levelOrder[0], "n0");
        Deque<NodeBuilder> queue = new ArrayDeque<>();
        queue.add(root);
        int index = 1;
        int id = 1;
        while (!queue.isEmpty() && index < levelOrder.length) {
            NodeBuilder parent = queue.poll();
            if (index < levelOrder.length && levelOrder[index] != null) {
                NodeBuilder left = new NodeBuilder(levelOrder[index], "n" + id++);
                parent.left = left;
                queue.add(left);
            }
            index++;
            if (index < levelOrder.length && levelOrder[index] != null) {
                NodeBuilder right = new NodeBuilder(levelOrder[index], "n" + id++);
                parent.right = right;
                queue.add(right);
            }
            index++;
        }
        return root.toScene();
    }

    public static Scene.Node build(String levelOrder) {
        return build(parseLevelOrder(levelOrder));
    }

    public static List<Scene.Node> allNodes(Scene.Node root) {
        List<Scene.Node> nodes = new ArrayList<>();
        collect(root, nodes);
        return nodes;
    }

    private static void collect(Scene.Node node, List<Scene.Node> out) {
        if (node == null) {
            return;
        }
        out.add(node);
        collect(node.left(), out);
        collect(node.right(), out);
    }

    public static int height(Scene.Node node) {
        if (node == null) {
            return 0;
        }
        return 1 + Math.max(height(node.left()), height(node.right()));
    }

    public static int size(Scene.Node node) {
        return node == null ? 0 : 1 + size(node.left()) + size(node.right());
    }

    /**
     * Mutable builder used only while constructing the immutable snapshot.
     */
    private static final class NodeBuilder {
        private final int value;
        private final String id;
        private NodeBuilder left;
        private NodeBuilder right;

        private NodeBuilder(int value, String id) {
            this.value = value;
            this.id = id;
        }

        private Scene.Node toScene() {
            return new Scene.Node(id, String.valueOf(value),
                    left == null ? null : left.toScene(),
                    right == null ? null : right.toScene());
        }
    }
}
