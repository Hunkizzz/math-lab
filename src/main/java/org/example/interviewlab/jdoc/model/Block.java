package org.example.interviewlab.jdoc.model;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

import java.util.List;
import java.util.Map;

/**
 * Structured document content. Every variant is a small record with explicit fields; the
 * renderer registry handles each type independently, so adding a block does not change a
 * monolithic switch in the viewer.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = Block.Heading.class, name = "heading"),
        @JsonSubTypes.Type(value = Block.Paragraph.class, name = "paragraph"),
        @JsonSubTypes.Type(value = Block.ListBlock.class, name = "list"),
        @JsonSubTypes.Type(value = Block.TableBlock.class, name = "table"),
        @JsonSubTypes.Type(value = Block.CodeBlock.class, name = "code"),
        @JsonSubTypes.Type(value = Block.ImageBlock.class, name = "image"),
        @JsonSubTypes.Type(value = Block.LinkBlock.class, name = "link"),
        @JsonSubTypes.Type(value = Block.Callout.class, name = "callout"),
        @JsonSubTypes.Type(value = Block.Quote.class, name = "quote"),
        @JsonSubTypes.Type(value = Block.Collapsible.class, name = "collapsible"),
        @JsonSubTypes.Type(value = Block.EmbeddedDocument.class, name = "embedded"),
        @JsonSubTypes.Type(value = Block.Exercise.class, name = "exercise"),
        @JsonSubTypes.Type(value = Block.Quiz.class, name = "quiz"),
        @JsonSubTypes.Type(value = Block.Action.class, name = "action"),
        @JsonSubTypes.Type(value = Block.Adapter.class, name = "adapter")
})
public sealed interface Block permits Block.Heading, Block.Paragraph, Block.ListBlock,
        Block.TableBlock, Block.CodeBlock, Block.ImageBlock, Block.LinkBlock, Block.Callout,
        Block.Quote, Block.Collapsible, Block.EmbeddedDocument, Block.Exercise, Block.Quiz,
        Block.Action, Block.Adapter {

    String id();

    record Heading(String id, String text, int level, String anchor) implements Block {
        public Heading {
            text = text == null ? "" : text;
            level = Math.max(1, Math.min(4, level));
            anchor = anchor == null || anchor.isBlank() ? null : anchor.strip();
        }
    }

    record Paragraph(String id, List<Inline> inlines) implements Block {
        public Paragraph {
            inlines = inlines == null ? List.of() : List.copyOf(inlines);
        }

        public static Paragraph of(String id, String text) {
            return new Paragraph(id, Inline.plain(text));
        }
    }

    record ListBlock(String id, boolean ordered, List<ListItem> items) implements Block {
        public ListBlock {
            items = items == null ? List.of() : List.copyOf(items);
        }
    }

    record ListItem(String text) {
        public ListItem {
            text = text == null ? "" : text;
        }
    }

    record TableBlock(String id, String caption, List<String> headers,
                      List<List<String>> rows) implements Block {
        public TableBlock {
            caption = caption == null ? "" : caption;
            headers = headers == null ? List.of() : List.copyOf(headers);
            rows = rows == null ? List.of() : rows.stream()
                    .map(row -> row == null ? List.<String>of() : List.copyOf(row)).toList();
        }
    }

    record CodeBlock(String id, String language, String code) implements Block {
        public CodeBlock {
            language = language == null ? "" : language;
            code = code == null ? "" : code;
        }
    }

    record ImageBlock(String id, String src, String alt, String caption) implements Block {
        public ImageBlock {
            src = src == null ? "" : src.strip();
            alt = alt == null ? "" : alt;
            caption = caption == null ? "" : caption;
        }
    }

    record LinkBlock(String id, String text, DocRef target, String url) implements Block {
        public LinkBlock {
            text = text == null ? "" : text;
            url = url == null || url.isBlank() ? null : url.strip();
        }
    }

    record Callout(String id, String variant, String title, List<Inline> body) implements Block {
        public Callout {
            variant = variant == null || variant.isBlank() ? "info" : variant;
            title = title == null ? "" : title;
            body = body == null ? List.of() : List.copyOf(body);
        }
    }

    record Quote(String id, List<Inline> body, String attribution) implements Block {
        public Quote {
            body = body == null ? List.of() : List.copyOf(body);
            attribution = attribution == null ? "" : attribution;
        }
    }

    record Collapsible(String id, String title, List<Block> blocks, boolean open) implements Block {
        public Collapsible {
            title = title == null ? "" : title;
            blocks = blocks == null ? List.of() : List.copyOf(blocks);
        }
    }

    record EmbeddedDocument(String id, DocRef document, boolean compact) implements Block {
    }

    record Exercise(String id, String problemId, String note, boolean showHints) implements Block {
        public Exercise {
            problemId = problemId == null ? "" : problemId.strip();
            note = note == null ? "" : note;
        }
    }

    record Quiz(String id, String question, List<String> options,
                int correctIndex, String explanation) implements Block {
        public Quiz {
            question = question == null ? "" : question;
            options = options == null ? List.of() : List.copyOf(options);
            explanation = explanation == null ? "" : explanation;
        }
    }

    record Action(String id, String label, String actionId,
                  Map<String, String> arguments, String variant) implements Block {
        public Action {
            label = label == null ? "" : label;
            actionId = actionId == null ? "" : actionId.strip();
            arguments = arguments == null ? Map.of() : Map.copyOf(arguments);
            variant = variant == null || variant.isBlank() ? "primary" : variant;
        }
    }

    /**
     * Adapter block for an entity that already has a domain model and service. The renderer
     * delegates to that entity rather than forcing it into a generic document shape.
     */
    record Adapter(String id, String sourceType, String sourceId, String title) implements Block {
        public Adapter {
            sourceType = sourceType == null ? "" : sourceType.strip();
            sourceId = sourceId == null ? "" : sourceId.strip();
            title = title == null ? "" : title;
        }
    }

    static Paragraph paragraph(String text) {
        return Paragraph.of(null, text);
    }
}
