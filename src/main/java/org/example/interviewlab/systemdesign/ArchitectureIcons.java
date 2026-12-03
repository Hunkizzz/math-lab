package org.example.interviewlab.systemdesign;

import javafx.scene.Node;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

import java.util.Map;

/**
 * Small monochrome SVG icons for architecture components (24×24 viewBox).
 */
public final class ArchitectureIcons {

    private static final Map<String, String> PATHS = Map.ofEntries(
            Map.entry("Client", "M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8zm-8 8c0-4 3.6-6 8-6s8 2 8 6v1H4z"),
            Map.entry("Gateway", "M4 12h13m0 0-4-4m4 4-4 4M4 6h6M4 18h6"),
            Map.entry("Service", "M12 3l7 4v10l-7 4-7-4V7z M9 12h6 M12 9v6"),
            Map.entry("Database", "M4 6c0-2 3.6-3 8-3s8 1 8 3-3.6 3-8 3-8-1-8-3zm0 0v12c0 2 3.6 3 8 3s8-1 8-3V6M4 12c0 2 3.6 3 8 3s8-1 8-3"),
            Map.entry("Cache", "M13 2 4 14h6l-1 8 9-12h-6z"),
            Map.entry("Broker", "M4 5h16v4H4zM4 15h16v4H4zM8 9v6M16 9v6"),
            Map.entry("Worker", "M12 8a3 3 0 1 0 0 6 3 3 0 0 0 0-6zm0-5v3m0 12v3M3 12h3m12 0h3M5.6 5.6l2.1 2.1m8.6 8.6 2.1 2.1m0-12.8-2.1 2.1M7.7 16.3l-2.1 2.1"),
            Map.entry("External", "M6 18a4 4 0 0 1 0-8 6 6 0 0 1 11-2 4 4 0 0 1 1 8z"),
            Map.entry("Monitoring", "M4 19V5m0 14h16M7 15l3-4 3 2 5-7")
    );

    private ArchitectureIcons() {
    }

    public static Node icon(String type, String color, double size) {
        SVGPath path = new SVGPath();
        path.setContent(PATHS.getOrDefault(type,
                "M4 4h16v16H4z M8 8h8v8H8z"));
        path.setFill(Color.TRANSPARENT);
        path.setStroke(Color.web(color));
        path.setStrokeWidth(1.7);
        path.setStrokeLineCap(StrokeLineCap.ROUND);
        path.setStrokeLineJoin(StrokeLineJoin.ROUND);
        path.setScaleX(size / 24.0);
        path.setScaleY(size / 24.0);
        StackPane holder = new StackPane(path);
        holder.setPrefSize(size, size);
        holder.setMinSize(size, size);
        holder.setMaxSize(size, size);
        return holder;
    }
}
