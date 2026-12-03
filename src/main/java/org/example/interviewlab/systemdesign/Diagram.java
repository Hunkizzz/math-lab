package org.example.interviewlab.systemdesign;

import java.util.ArrayList;
import java.util.List;

/**
 * Serializable architecture diagram used by the studio and stored in progress.
 */
public record Diagram(List<Node> nodes, List<Edge> edges) {

    public Diagram {
        nodes = nodes == null ? List.of() : List.copyOf(nodes);
        edges = edges == null ? List.of() : List.copyOf(edges);
    }

    public static Diagram empty() {
        return new Diagram(List.of(), List.of());
    }

    public Diagram withNode(Node node) {
        List<Node> copy = new ArrayList<>(nodes);
        copy.add(node);
        return new Diagram(copy, edges);
    }

    public Diagram withoutNode(String id) {
        List<Node> copy = new ArrayList<>(nodes.stream().filter(node -> !node.id().equals(id)).toList());
        List<Edge> edgeCopy = edges.stream()
                .filter(edge -> !edge.from().equals(id) && !edge.to().equals(id)).toList();
        return new Diagram(copy, edgeCopy);
    }

    public Diagram moveNode(String id, double x, double y) {
        List<Node> copy = new ArrayList<>();
        for (Node node : nodes) {
            copy.add(node.id().equals(id) ? new Node(node.id(), node.type(), node.label(), x, y) : node);
        }
        return new Diagram(copy, edges);
    }

    public Diagram withEdge(Edge edge) {
        List<Edge> copy = new ArrayList<>(edges);
        copy.add(edge);
        return new Diagram(nodes, copy);
    }

    public Diagram withoutEdge(Edge edge) {
        List<Edge> copy = new ArrayList<>(edges);
        copy.remove(edge);
        return new Diagram(nodes, copy);
    }

    public Diagram withEdgeLabel(Edge edge, String label) {
        List<Edge> copy = new ArrayList<>();
        boolean replaced = false;
        for (Edge current : edges) {
            if (!replaced && current.equals(edge)) {
                copy.add(new Edge(current.from(), current.to(), label));
                replaced = true;
            } else {
                copy.add(current);
            }
        }
        return new Diagram(nodes, copy);
    }

    public Diagram renameNode(String id, String label) {
        List<Node> copy = new ArrayList<>();
        for (Node node : nodes) {
            copy.add(node.id().equals(id) ? new Node(node.id(), node.type(), label, node.x(), node.y()) : node);
        }
        return new Diagram(copy, edges);
    }

    public Diagram withNodeType(String id, String type) {
        List<Node> copy = new ArrayList<>();
        for (Node node : nodes) {
            copy.add(node.id().equals(id) ? new Node(node.id(), type, node.label(), node.x(), node.y()) : node);
        }
        return new Diagram(copy, edges);
    }

    public Node node(String id) {
        return nodes.stream().filter(node -> node.id().equals(id)).findFirst().orElse(null);
    }

    public record Node(String id, String type, String label, double x, double y) {
    }

    public record Edge(String from, String to, String label) {
    }
}
