package org.example.interviewlab.jdoc.model;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

import java.util.List;

/**
 * Inline text runs. A paragraph/quote/callout stores a list of these instead of HTML or
 * untyped maps, so renderers and validators work with a known finite set of variants.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = Inline.Text.class, name = "text"),
        @JsonSubTypes.Type(value = Inline.Bold.class, name = "bold"),
        @JsonSubTypes.Type(value = Inline.Italic.class, name = "italic"),
        @JsonSubTypes.Type(value = Inline.Highlight.class, name = "highlight"),
        @JsonSubTypes.Type(value = Inline.Code.class, name = "code"),
        @JsonSubTypes.Type(value = Inline.Link.class, name = "link"),
        @JsonSubTypes.Type(value = Inline.Math.class, name = "math")
})
public sealed interface Inline permits Inline.Text, Inline.Bold, Inline.Italic,
        Inline.Highlight, Inline.Code, Inline.Link, Inline.Math {

    record Text(String text) implements Inline {
        public Text {
            text = text == null ? "" : text;
        }
    }

    record Bold(String text) implements Inline {
        public Bold {
            text = text == null ? "" : text;
        }
    }

    record Italic(String text) implements Inline {
        public Italic {
            text = text == null ? "" : text;
        }
    }

    record Highlight(String text) implements Inline {
        public Highlight {
            text = text == null ? "" : text;
        }
    }

    record Code(String text) implements Inline {
        public Code {
            text = text == null ? "" : text;
        }
    }

    /** A checked external link; document references are represented by DocRef. */
    record Link(String text, DocRef target, String url) implements Inline {
        public Link {
            text = text == null ? "" : text;
            url = url == null || url.isBlank() ? null : url.strip();
        }
    }

    record Math(String expression) implements Inline {
        public Math {
            expression = expression == null ? "" : expression;
        }
    }

    static List<Inline> plain(String value) {
        return value == null || value.isBlank() ? List.of() : List.of(new Text(value));
    }
}
