package org.example.interviewlab.visualization;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Immutable visual states produced by algorithms.
 *
 * <p>Each variant maps to a specialised renderer. This is intentionally not one universal
 * canvas: an array with pointers, a hash table with buckets and a graph need different layouts
 * and different affordances.</p>
 */
public sealed interface Scene {

    String caption();

    // --------------------------------------------------------------- arrays

    enum Style {
        ACTIVE, SECONDARY, MUTED, SUCCESS
    }

    record Array(
            int[] values,
            String[] texts,
            List<Pointer> pointers,
            Set<Integer> active,
            Set<Integer> secondary,
            Set<Integer> muted,
            List<Span> spans,
            String caption) implements Scene {

        public Array {
            values = values == null ? new int[0] : values.clone();
            texts = texts == null ? null : texts.clone();
            pointers = pointers == null ? List.of() : List.copyOf(pointers);
            active = active == null ? Set.of() : Set.copyOf(active);
            secondary = secondary == null ? Set.of() : Set.copyOf(secondary);
            muted = muted == null ? Set.of() : Set.copyOf(muted);
            spans = spans == null ? List.of() : List.copyOf(spans);
        }
    }

    record Pointer(String label, int index, Style style) {
        public Pointer {
            style = style == null ? Style.ACTIVE : style;
        }
    }

    record Span(int from, int to, String label, Style style) {
        public Span {
            style = style == null ? Style.ACTIVE : style;
        }
    }

    // --------------------------------------------------------------- linked lists

    record ListNodes(
            List<Item> items,
            Set<Integer> active,
            Set<Integer> visited,
            Integer cycleTo,
            String caption) implements Scene {

        public ListNodes {
            items = items == null ? List.of() : List.copyOf(items);
            active = active == null ? Set.of() : Set.copyOf(active);
            visited = visited == null ? Set.of() : Set.copyOf(visited);
        }
    }

    record Item(String label, String sublabel) {
    }

    // --------------------------------------------------------------- stack / queue

    record StackQueue(
            List<String> stack,
            List<String> queue,
            Integer stackTop,
            Integer queueFront,
            String stackTitle,
            String queueTitle,
            String caption) implements Scene {

        public StackQueue {
            stack = stack == null ? List.of() : List.copyOf(stack);
            queue = queue == null ? List.of() : List.copyOf(queue);
            stackTitle = stackTitle == null ? "Стек" : stackTitle;
            queueTitle = queueTitle == null ? "Очередь" : queueTitle;
        }
    }

    // --------------------------------------------------------------- hash table

    record HashTable(
            List<Bucket> buckets,
            double loadFactor,
            int size,
            String hashNote,
            Set<Integer> activeBuckets,
            String caption) implements Scene {

        public HashTable {
            buckets = buckets == null ? List.of() : List.copyOf(buckets);
            activeBuckets = activeBuckets == null ? Set.of() : Set.copyOf(activeBuckets);
        }
    }

    record Bucket(int index, List<Entry> entries) {
        public Bucket {
            entries = entries == null ? List.of() : List.copyOf(entries);
        }
    }

    record Entry(String key, String value, boolean active) {
    }

    // --------------------------------------------------------------- trees

    record Tree(
            Node root,
            Set<String> active,
            Set<String> visited,
            String caption,
            List<String> annotations) implements Scene {

        public Tree {
            active = active == null ? Set.of() : Set.copyOf(active);
            visited = visited == null ? Set.of() : Set.copyOf(visited);
            annotations = annotations == null ? List.of() : List.copyOf(annotations);
        }
    }

    record Node(String id, String label, Node left, Node right) {
        public static Node leaf(String label) {
            return new Node(label, label, null, null);
        }

        public static Node of(String label, Node left, Node right) {
            return new Node(label, label, left, right);
        }
    }

    // --------------------------------------------------------------- graphs

    record Graph(
            List<Vertex> vertices,
            List<Edge> edges,
            Set<String> active,
            Set<String> visited,
            String caption) implements Scene {

        public Graph {
            vertices = vertices == null ? List.of() : List.copyOf(vertices);
            edges = edges == null ? List.of() : List.copyOf(edges);
            active = active == null ? Set.of() : Set.copyOf(active);
            visited = visited == null ? Set.of() : Set.copyOf(visited);
        }
    }

    record Vertex(String id, String label, double x, double y, String sublabel) {
    }

    record Edge(String from, String to, String label, boolean directed, boolean active) {
    }

    // --------------------------------------------------------------- matrix / DP

    record Matrix(
            int[][] values,
            Set<Cell> active,
            Set<Cell> secondary,
            String[] rowLabels,
            String[] colLabels,
            Map<Cell, String> labels,
            String caption) implements Scene {

        public Matrix {
            if (values == null) {
                values = new int[0][];
            } else {
                int[][] copy = new int[values.length][];
                for (int i = 0; i < values.length; i++) {
                    copy[i] = values[i] == null ? new int[0] : values[i].clone();
                }
                values = copy;
            }
            active = active == null ? Set.of() : Set.copyOf(active);
            secondary = secondary == null ? Set.of() : Set.copyOf(secondary);
            labels = labels == null ? Map.of() : Map.copyOf(labels);
        }
    }

    record Cell(int row, int col) {
    }

    // --------------------------------------------------------------- heap

    record Heap(int[] values, Set<Integer> active, String caption) implements Scene {
        public Heap {
            values = values == null ? new int[0] : values.clone();
            active = active == null ? Set.of() : Set.copyOf(active);
        }
    }

    // --------------------------------------------------------------- sorting bars

    record Bars(
            double[] values,
            String[] labels,
            Set<Integer> active,
            Set<Integer> secondary,
            String unit,
            String caption) implements Scene {

        public Bars {
            values = values == null ? new double[0] : values.clone();
            labels = labels == null ? new String[0] : labels.clone();
            active = active == null ? Set.of() : Set.copyOf(active);
            secondary = secondary == null ? Set.of() : Set.copyOf(secondary);
        }
    }

    // --------------------------------------------------------------- tables / code / text

    /**
     * Gantt-style timeline used for interval problems.
     */
    record Timeline(
            List<Bar> bars,
            long axisStart,
            long axisEnd,
            Set<String> active,
            String caption) implements Scene {

        public Timeline {
            bars = bars == null ? List.of() : List.copyOf(bars);
            active = active == null ? Set.of() : Set.copyOf(active);
        }
    }

    record Bar(String label, long start, long end, boolean merged) {
        public Bar {
            label = label == null ? "" : label;
        }
    }

    record Table(
            List<String> headers,
            List<List<String>> rows,
            Set<Integer> activeRows,
            String caption) implements Scene {

        public Table {
            headers = headers == null ? List.of() : List.copyOf(headers);
            rows = rows == null ? List.of() : rows.stream().map(List::copyOf).toList();
            activeRows = activeRows == null ? Set.of() : Set.copyOf(activeRows);
        }
    }

    record CodeText(String code, int activeLine, String caption) implements Scene {
    }

    record Text(String text, String caption) implements Scene {
    }

    record Composite(List<Scene> parts, String caption) implements Scene {
        public Composite {
            parts = parts == null ? List.of() : List.copyOf(parts);
        }
    }
}
