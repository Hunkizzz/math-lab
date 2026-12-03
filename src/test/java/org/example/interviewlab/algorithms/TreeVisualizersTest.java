package org.example.interviewlab.algorithms;

import org.example.interviewlab.visualization.Scene;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Structural checks for the AVL/RB/B-tree visualisers, beyond the generic step-engine test. */
class TreeVisualizersTest {

    @Test
    void avlStaysAValidBstAfterRotations() {
        assertStaysOrdered("avl-tree");
        Visualizer visualizer = Visualizers.create("avl-tree");
        visualizer.initialize(visualizer.defaultInput());
        visualizer.seek(visualizer.totalSteps() - 1);
        Scene.Tree tree = (Scene.Tree) visualizer.currentStep().state();
        assertAvlBalanced(tree.root());
    }

    private int assertAvlBalanced(Scene.Node node) {
        if (node == null) {
            return 0;
        }
        int left = assertAvlBalanced(node.left());
        int right = assertAvlBalanced(node.right());
        assertTrue(Math.abs(left - right) <= 1,
                "AVL-инвариант нарушен в узле " + node.label() + ": " + left + " vs " + right);
        return 1 + Math.max(left, right);
    }

    @Test
    void redBlackStaysAValidBstAfterFixups() {
        assertStaysOrdered("red-black-tree");
        Visualizer visualizer = Visualizers.create("red-black-tree");
        visualizer.initialize(visualizer.defaultInput());
        visualizer.seek(visualizer.totalSteps() - 1);
        Scene.Tree tree = (Scene.Tree) visualizer.currentStep().state();
        assertTrue(tree.root().label().endsWith("B"), "Корень RB-дерева должен быть чёрным");
        assertRedBlack(tree.root());
    }

    /** @return black height of the subtree (null leaves count as 1). */
    private int assertRedBlack(Scene.Node node) {
        if (node == null) {
            return 1;
        }
        boolean red = node.label().endsWith("R");
        if (red) {
            assertTrue(node.left() == null || node.left().label().endsWith("B"),
                    "Красный узел не может иметь красного левого ребёнка: " + node.label());
            assertTrue(node.right() == null || node.right().label().endsWith("B"),
                    "Красный узел не может иметь красного правого ребёнка: " + node.label());
        }
        int left = assertRedBlack(node.left());
        int right = assertRedBlack(node.right());
        assertEquals(left, right, "Чёрная высота не совпадает в узле " + node.label());
        return left + (red ? 0 : 1);
    }

    private void assertStaysOrdered(String id) {
        Visualizer visualizer = Visualizers.create(id);
        visualizer.initialize(visualizer.defaultInput());
        visualizer.seek(visualizer.totalSteps() - 1);
        Scene scene = visualizer.currentStep().state();
        Scene.Tree tree = assertInstanceOf(Scene.Tree.class, scene);
        List<Integer> actual = new ArrayList<>();
        inorder(tree.root(), actual);
        int[] keys = Arrays.stream(visualizer.defaultInput().split(","))
                .map(String::strip)
                .filter(value -> !value.isBlank())
                .mapToInt(Integer::parseInt)
                .toArray();
        int[] expected = keys.clone();
        Arrays.sort(expected);
        assertEquals(Arrays.stream(expected).boxed().toList(), actual);
    }

    private void inorder(Scene.Node node, List<Integer> values) {
        if (node == null) {
            return;
        }
        inorder(node.left(), values);
        values.add(Integer.parseInt(node.label().split(" ")[0]));
        inorder(node.right(), values);
    }

    @Test
    void bTreeKeepsEveryKeyAfterSplits() {
        Visualizer visualizer = Visualizers.create("b-tree");
        visualizer.initialize(visualizer.defaultInput());
        visualizer.seek(visualizer.totalSteps() - 1);
        Scene.Graph graph = assertInstanceOf(Scene.Graph.class, visualizer.currentStep().state());
        Set<Integer> keys = new TreeSet<>();
        for (Scene.Vertex vertex : graph.vertices()) {
            for (String part : vertex.label().split("\\|")) {
                String value = part.strip();
                if (!value.isEmpty() && !value.equals("∅")) {
                    keys.add(Integer.parseInt(value));
                }
            }
        }
        Set<Integer> expected = new TreeSet<>();
        for (String value : visualizer.defaultInput().split(",")) {
            expected.add(Integer.parseInt(value.strip()));
        }
        assertEquals(expected, keys);
        assertTrue(graph.vertices().size() > 1, "После вставок должно быть больше одного узла");

        java.util.Map<String, List<String>> children = new java.util.HashMap<>();
        for (Scene.Edge edge : graph.edges()) {
            children.computeIfAbsent(edge.from(), key -> new ArrayList<>()).add(edge.to());
        }
        java.util.Map<String, Integer> depths = new java.util.HashMap<>();
        java.util.ArrayDeque<String> queue = new java.util.ArrayDeque<>();
        queue.add("n");
        depths.put("n", 0);
        while (!queue.isEmpty()) {
            String current = queue.poll();
            for (String child : children.getOrDefault(current, List.of())) {
                depths.put(child, depths.get(current) + 1);
                queue.add(child);
            }
        }
        int leafDepth = -1;
        for (Scene.Vertex vertex : graph.vertices()) {
            assertTrue(vertex.label().split("\\|").length <= 3,
                    "В узле больше 3 ключей: " + vertex.label());
            if (!children.containsKey(vertex.id())) {
                if (leafDepth < 0) {
                    leafDepth = depths.getOrDefault(vertex.id(), 0);
                }
                assertEquals(leafDepth, depths.getOrDefault(vertex.id(), 0),
                        "Листья B-дерева должны быть на одной глубине");
            }
        }
        assertTrue(leafDepth >= 1, "После вставок дерево должно иметь листья ниже корня");
    }
}
