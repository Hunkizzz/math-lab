package org.example.interviewlab.jdoc.integration;

import org.example.interviewlab.jdoc.model.DocRef;
import org.example.interviewlab.jdoc.model.Inline;

import java.util.ArrayList;
import java.util.List;

/**
 * Minimal inline parser for the established study content. It understands the formatting used
 * by the existing JSON ({@code **bold**}, {@code *italic*}, backtick code, markdown links) and
 * JDoc's {@code $math$} extension. This is intentionally not a full Markdown implementation.
 */
public final class InlineParser {

    private InlineParser() {
    }

    public static List<Inline> parse(String value) {
        String text = value == null ? "" : value;
        List<Inline> result = new ArrayList<>();
        StringBuilder plain = new StringBuilder();
        int index = 0;
        while (index < text.length()) {
            char ch = text.charAt(index);
            if (ch == '`') {
                int end = text.indexOf('`', index + 1);
                if (end > index) {
                    flush(result, plain);
                    result.add(new Inline.Code(text.substring(index + 1, end)));
                    index = end + 1;
                    continue;
                }
            } else if (text.startsWith("**", index)) {
                int end = text.indexOf("**", index + 2);
                if (end > index) {
                    flush(result, plain);
                    result.add(new Inline.Bold(text.substring(index + 2, end)));
                    index = end + 2;
                    continue;
                }
            } else if (ch == '*') {
                int end = text.indexOf('*', index + 1);
                if (end > index) {
                    flush(result, plain);
                    result.add(new Inline.Italic(text.substring(index + 1, end)));
                    index = end + 1;
                    continue;
                }
            } else if (ch == '[') {
                int close = text.indexOf(']', index + 1);
                int open = close < 0 ? -1 : text.indexOf('(', close + 1);
                int end = open < 0 ? -1 : text.indexOf(')', open + 1);
                if (close > index && open == close + 1 && end > open) {
                    flush(result, plain);
                    String label = text.substring(index + 1, close);
                    String target = text.substring(open + 1, end).strip();
                    try {
                        if (target.startsWith("http://") || target.startsWith("https://")) {
                            result.add(new Inline.Link(label, null, target));
                        } else {
                            result.add(new Inline.Link(label, DocRef.parse(target), null));
                        }
                    } catch (RuntimeException e) {
                        result.add(new Inline.Text(text.substring(index, end + 1)));
                    }
                    index = end + 1;
                    continue;
                }
            } else if (ch == '$') {
                int end = text.indexOf('$', index + 1);
                if (end > index) {
                    flush(result, plain);
                    result.add(new Inline.Math(text.substring(index + 1, end)));
                    index = end + 1;
                    continue;
                }
            }
            plain.append(ch);
            index++;
        }
        flush(result, plain);
        return result.isEmpty() ? List.of(new Inline.Text("")) : result;
    }

    private static void flush(List<Inline> result, StringBuilder plain) {
        if (!plain.isEmpty()) {
            result.add(new Inline.Text(plain.toString()));
            plain.setLength(0);
        }
    }
}
