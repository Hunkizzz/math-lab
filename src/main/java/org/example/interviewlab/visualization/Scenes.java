package org.example.interviewlab.visualization;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Concise factories for {@link Scene} values, used by the algorithm implementations.
 */
public final class Scenes {

    private Scenes() {
    }

    public static Scene.Array array(int[] values, String caption, Scene.Pointer... pointers) {
        return new Scene.Array(values, null, List.of(pointers), Set.of(), Set.of(), Set.of(), List.of(), caption);
    }

    public static Scene.Array array(int[] values, String caption) {
        return new Scene.Array(values, null, List.of(), Set.of(), Set.of(), Set.of(), List.of(), caption);
    }

    /**
     * String as a row of character cells; each cell keeps its character index as the numeric value.
     */
    public static Scene.Array chars(String text, String caption, Scene.Pointer... pointers) {
        int[] values = new int[text.length()];
        String[] texts = new String[text.length()];
        for (int i = 0; i < text.length(); i++) {
            values[i] = text.charAt(i);
            texts[i] = text.substring(i, i + 1);
        }
        return new Scene.Array(values, texts, List.of(pointers), Set.of(), Set.of(), Set.of(), List.of(), caption);
    }

    public static Scene.Array chars(String text, String caption, List<Scene.Pointer> pointers,
                                    Set<Integer> active, Set<Integer> secondary, Set<Integer> muted,
                                    List<Scene.Span> spans) {
        int[] values = new int[text.length()];
        String[] texts = new String[text.length()];
        for (int i = 0; i < text.length(); i++) {
            values[i] = text.charAt(i);
            texts[i] = text.substring(i, i + 1);
        }
        return new Scene.Array(values, texts, pointers, active, secondary, muted, spans, caption);
    }

    public static Scene.Pointer ptr(String label, int index) {
        return new Scene.Pointer(label, index, Scene.Style.ACTIVE);
    }

    public static Scene.Pointer ptr(String label, int index, Scene.Style style) {
        return new Scene.Pointer(label, index, style);
    }

    public static Scene.Span span(int from, int to, String label, Scene.Style style) {
        return new Scene.Span(from, to, label, style);
    }

    public static Scene.Array highlight(Scene.Array base, int... indexes) {
        Set<Integer> active = new LinkedHashSet<>();
        for (int index : indexes) {
            active.add(index);
        }
        return new Scene.Array(base.values(), base.texts(), base.pointers(), active, base.secondary(), base.muted(),
                base.spans(), base.caption());
    }

    /**
     * A dashed marker used for "not present" pointers (e.g. prev = null).
     */
    public static Scene.Pointer nullPtr(String label, int index) {
        return new Scene.Pointer(label, index, Scene.Style.MUTED);
    }

    public static Scene.Text text(String text) {
        return new Scene.Text(text, "");
    }

    public static Scene.Text text(String text, String caption) {
        return new Scene.Text(text, caption);
    }

    public static Scene.Table table(List<String> headers, List<List<String>> rows, String caption) {
        return new Scene.Table(headers, rows, Set.of(), caption);
    }

    public static List<Scene.Item> items(String... labels) {
        List<Scene.Item> items = new ArrayList<>(labels.length);
        for (String label : labels) {
            items.add(new Scene.Item(label, ""));
        }
        return items;
    }

    public static Scene.Cell cell(int row, int col) {
        return new Scene.Cell(row, col);
    }
}
