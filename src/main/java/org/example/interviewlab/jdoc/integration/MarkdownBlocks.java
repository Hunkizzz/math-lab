package org.example.interviewlab.jdoc.integration;

import org.example.interviewlab.jdoc.model.Block;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Converts the Markdown-ish bodies already used by topics into typed blocks. The adapter keeps
 * the original content and does not rewrite the source JSON.
 */
public final class MarkdownBlocks {

    private MarkdownBlocks() {
    }

    public static List<Block> parse(String markdown, String prefix) {
        String source = markdown == null ? "" : markdown.replace("\r\n", "\n");
        String[] lines = source.split("\n", -1);
        List<Block> blocks = new ArrayList<>();
        AtomicInteger sequence = new AtomicInteger();
        String idPrefix = prefix == null || prefix.isBlank() ? "b" : prefix;
        int index = 0;
        while (index < lines.length) {
            String line = lines[index];
            if (line.isBlank()) {
                index++;
                continue;
            }
            if (line.startsWith("```")) {
                String language = line.substring(3).strip();
                StringBuilder code = new StringBuilder();
                index++;
                while (index < lines.length && !lines[index].startsWith("```")) {
                    if (!code.isEmpty()) {
                        code.append('\n');
                    }
                    code.append(lines[index]);
                    index++;
                }
                if (index < lines.length) {
                    index++;
                }
                blocks.add(new Block.CodeBlock(nextId(idPrefix, sequence), language,
                        code.toString()));
                continue;
            }
            if (line.startsWith("#")) {
                int level = 1;
                while (level < line.length() && line.charAt(level) == '#') {
                    level++;
                }
                String text = line.substring(Math.min(level, line.length())).strip();
                blocks.add(new Block.Heading(nextId(idPrefix, sequence), text,
                        Math.min(4, level), "h-" + sequence.get()));
                index++;
                continue;
            }
            if (line.startsWith("> ")) {
                StringBuilder quote = new StringBuilder();
                while (index < lines.length && lines[index].startsWith("> ")) {
                    if (!quote.isEmpty()) {
                        quote.append('\n');
                    }
                    quote.append(lines[index].substring(2));
                    index++;
                }
                blocks.add(new Block.Quote(nextId(idPrefix, sequence),
                        InlineParser.parse(quote.toString()), ""));
                continue;
            }
            if (isList(line)) {
                boolean ordered = line.matches("^\\d+\\.\\s+.*");
                List<Block.ListItem> items = new ArrayList<>();
                while (index < lines.length && isList(lines[index])) {
                    String item = lines[index].replaceFirst("^\\s*(?:[-*]|\\d+\\.)\\s+", "");
                    items.add(new Block.ListItem(item.strip()));
                    index++;
                }
                blocks.add(new Block.ListBlock(nextId(idPrefix, sequence), ordered, items));
                continue;
            }
            if (line.trim().startsWith("|") && index + 1 < lines.length
                    && lines[index + 1].contains("---")) {
                List<String> headers = cells(line);
                index += 2;
                List<List<String>> rows = new ArrayList<>();
                while (index < lines.length && lines[index].trim().startsWith("|")) {
                    rows.add(cells(lines[index]));
                    index++;
                }
                blocks.add(new Block.TableBlock(nextId(idPrefix, sequence), "", headers, rows));
                continue;
            }
            StringBuilder paragraph = new StringBuilder();
            while (index < lines.length && !lines[index].isBlank()
                    && !isBlockStart(lines[index])) {
                if (!paragraph.isEmpty()) {
                    paragraph.append('\n');
                }
                paragraph.append(lines[index].strip());
                index++;
            }
            if (!paragraph.isEmpty()) {
                blocks.add(new Block.Paragraph(nextId(idPrefix, sequence),
                        InlineParser.parse(paragraph.toString())));
            } else {
                index++;
            }
        }
        return List.copyOf(blocks);
    }

    private static boolean isBlockStart(String line) {
        return line.startsWith("#") || line.startsWith("```") || line.startsWith("> ")
                || isList(line) || line.trim().startsWith("|");
    }

    private static boolean isList(String line) {
        String value = line.stripLeading();
        return value.startsWith("- ") || value.startsWith("* ") || value.matches("^\\d+\\.\\s+.*");
    }

    private static List<String> cells(String line) {
        String value = line.strip();
        if (value.startsWith("|")) {
            value = value.substring(1);
        }
        if (value.endsWith("|")) {
            value = value.substring(0, value.length() - 1);
        }
        String[] parts = value.split("\\|", -1);
        List<String> result = new ArrayList<>();
        for (String part : parts) {
            result.add(part.strip());
        }
        return result;
    }

    private static String nextId(String prefix, AtomicInteger sequence) {
        return prefix + "-" + sequence.incrementAndGet();
    }

    public static String slug(String value) {
        String normalized = value == null ? "" : value.strip().toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]+", "-")
                .replaceAll("^-|-$", "");
        return normalized.isBlank() ? "section" : normalized;
    }
}
