package org.example.interviewlab.ui;

import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.text.*;
import org.example.interviewlab.glossary.Glossary;
import org.example.interviewlab.glossary.TermDialog;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Minimal Markdown renderer for the built-in study content.
 *
 * <p>Supported: headings ({@code #}, {@code ##}, {@code ###}), paragraphs, unordered and
 * ordered lists, fenced code blocks, block quotes, inline code, bold and italic. This is a
 * deliberate subset: the content format is ours, so a full CommonMark parser is unnecessary
 * weight.</p>
 */
public final class MarkdownView extends VBox {

    private static final Pattern ORDERED = Pattern.compile("^(\\d+)\\.\\s+(.*)$");

    private final String source;

    public MarkdownView(String markdown) {
        this.source = markdown == null ? "" : markdown;
        getStyleClass().add("markdown");
        installCopyMenu();
        render(this.source);
    }

    public static MarkdownView of(String markdown) {
        return new MarkdownView(markdown);
    }

    private static boolean isBlockStart(String line) {
        return line.startsWith("#") || line.startsWith("```") || line.startsWith("> ")
                || line.startsWith("- ") || line.startsWith("* ") || ORDERED.matcher(line).matches();
    }

    private static Label label(String text, String styleClass) {
        Label label = new Label(text);
        label.getStyleClass().add(styleClass);
        label.setWrapText(true);
        return label;
    }

    /**
     * Parses inline markup into styled {@link Text} runs. Also used by {@link Ui#textFlow}.
     */
    public static void fillInline(TextFlow flow, String text) {
        int index = 0;
        StringBuilder buffer = new StringBuilder();
        while (index < text.length()) {
            char ch = text.charAt(index);
            if (ch == '`') {
                int end = text.indexOf('`', index + 1);
                if (end > index) {
                    flush(flow, buffer);
                    Text code = new Text(text.substring(index + 1, end));
                    code.getStyleClass().add("md-inline-code");
                    flow.getChildren().add(code);
                    index = end + 1;
                    continue;
                }
            } else if (text.startsWith("**", index)) {
                int end = text.indexOf("**", index + 2);
                if (end > index) {
                    flush(flow, buffer);
                    Text bold = new Text(text.substring(index + 2, end));
                    bold.getStyleClass().add("md-text");
                    bold.setFont(Font.font(null, FontWeight.BOLD, 13));
                    flow.getChildren().add(bold);
                    index = end + 2;
                    continue;
                }
            } else if (ch == '*') {
                int end = text.indexOf('*', index + 1);
                if (end > index) {
                    flush(flow, buffer);
                    Text italic = new Text(text.substring(index + 1, end));
                    italic.getStyleClass().add("md-text");
                    italic.setFont(Font.font(null, FontPosture.ITALIC, 13));
                    flow.getChildren().add(italic);
                    index = end + 1;
                    continue;
                }
            }
            buffer.append(ch);
            index++;
        }
        flush(flow, buffer);
    }

    private static void flush(TextFlow flow, StringBuilder buffer) {
        if (buffer.isEmpty()) {
            return;
        }
        appendPlain(flow, buffer.toString());
        buffer.setLength(0);
    }

    /**
     * Adds plain text, turning known glossary terms into clickable definition links.
     */
    private static void appendPlain(TextFlow flow, String text) {
        if (text.isEmpty()) {
            return;
        }
        Matcher matcher = Glossary.pattern().matcher(text);
        int last = 0;
        while (matcher.find()) {
            if (matcher.start() > last) {
                flow.getChildren().add(plainText(text.substring(last, matcher.start())));
            }
            String word = matcher.group(1);
            Glossary.Entry entry = Glossary.find(word).orElse(null);
            if (entry == null) {
                flow.getChildren().add(plainText(word));
            } else {
                Hyperlink link = new Hyperlink(word);
                link.getStyleClass().add("term-link");
                link.setTooltip(new Tooltip(entry.definition()));
                link.setOnAction(event -> TermDialog.show(entry));
                flow.getChildren().add(link);
            }
            last = matcher.end();
        }
        if (last < text.length()) {
            flow.getChildren().add(plainText(text.substring(last)));
        }
    }

    private static Text plainText(String value) {
        Text text = new Text(value);
        text.getStyleClass().add("md-text");
        return text;
    }

    private void installCopyMenu() {
        MenuItem copy = new MenuItem("Копировать текст");
        copy.setOnAction(event -> {
            ClipboardContent content = new ClipboardContent();
            content.putString(source);
            Clipboard.getSystemClipboard().setContent(content);
        });
        ContextMenu menu = new ContextMenu(copy);
        addEventHandler(javafx.scene.input.ContextMenuEvent.CONTEXT_MENU_REQUESTED, event -> {
            menu.show(this, event.getScreenX(), event.getScreenY());
            event.consume();
        });
    }

    private void render(String markdown) {
        List<String> lines = markdown.lines().toList();
        int index = 0;
        while (index < lines.size()) {
            String raw = lines.get(index);
            String line = raw.stripTrailing();

            if (line.isBlank()) {
                index++;
                continue;
            }
            if (line.startsWith("```")) {
                String language = line.substring(3).strip();
                List<String> code = new ArrayList<>();
                index++;
                while (index < lines.size() && !lines.get(index).startsWith("```")) {
                    code.add(lines.get(index));
                    index++;
                }
                index++; // closing fence
                getChildren().add(codeBlock(String.join("\n", code), language));
                continue;
            }
            if (line.startsWith("# ")) {
                getChildren().add(label(line.substring(2).strip(), "md-h1"));
                index++;
                continue;
            }
            if (line.startsWith("## ")) {
                getChildren().add(label(line.substring(3).strip(), "md-h2"));
                index++;
                continue;
            }
            if (line.startsWith("### ")) {
                getChildren().add(label(line.substring(4).strip(), "md-h3"));
                index++;
                continue;
            }
            if (line.startsWith("> ")) {
                List<String> quote = new ArrayList<>();
                while (index < lines.size() && lines.get(index).startsWith("> ")) {
                    quote.add(lines.get(index).substring(2));
                    index++;
                }
                TextFlow flow = new TextFlow();
                fillInline(flow, String.join(" ", quote));
                VBox box = new VBox(flow);
                box.getStyleClass().add("md-quote");
                getChildren().add(box);
                continue;
            }
            if (line.startsWith("- ") || line.startsWith("* ")) {
                List<Node> items = new ArrayList<>();
                while (index < lines.size()) {
                    String current = lines.get(index).stripTrailing();
                    if (current.startsWith("- ") || current.startsWith("* ")) {
                        items.add(bullet(current.substring(2).strip()));
                        index++;
                    } else if (current.isBlank()) {
                        break;
                    } else {
                        break;
                    }
                }
                VBox list = new VBox(4);
                list.getChildren().addAll(items);
                getChildren().add(list);
                continue;
            }
            var orderedMatcher = ORDERED.matcher(line);
            if (orderedMatcher.matches()) {
                List<Node> items = new ArrayList<>();
                while (index < lines.size()) {
                    var matcher = ORDERED.matcher(lines.get(index).stripTrailing());
                    if (matcher.matches()) {
                        items.add(numbered(matcher.group(1), matcher.group(2).strip()));
                        index++;
                    } else {
                        break;
                    }
                }
                VBox list = new VBox(4);
                list.getChildren().addAll(items);
                getChildren().add(list);
                continue;
            }

            // paragraph: consume until blank line or a block starter
            List<String> paragraph = new ArrayList<>();
            while (index < lines.size()) {
                String current = lines.get(index).stripTrailing();
                if (current.isBlank() || isBlockStart(current)) {
                    break;
                }
                paragraph.add(current.strip());
                index++;
            }
            if (!paragraph.isEmpty()) {
                // Preserve authored line breaks: answers and explanations often use one line per
                // point, and joining them with spaces made everything look like a single line.
                VBox paragraphBox = new VBox(2);
                for (String linePart : String.join("\n", paragraph).split("\n", -1)) {
                    if (linePart.isBlank()) {
                        continue;
                    }
                    TextFlow flow = new TextFlow();
                    fillInline(flow, linePart);
                    paragraphBox.getChildren().add(flow);
                }
                getChildren().add(paragraphBox);
            }
        }
    }

    private Node bullet(String text) {
        Label dot = new Label("•");
        dot.getStyleClass().add("md-bullet");
        TextFlow flow = new TextFlow();
        fillInline(flow, text);
        HBox.setHgrow(flow, Priority.ALWAYS);
        HBox box = new HBox(7, dot, flow);
        box.setAlignment(javafx.geometry.Pos.TOP_LEFT);
        box.setPadding(new javafx.geometry.Insets(0, 0, 0, 4));
        return box;
    }

    private Node numbered(String number, String text) {
        Label num = new Label(number + ".");
        num.getStyleClass().add("md-dim");
        num.setMinWidth(18);
        TextFlow flow = new TextFlow();
        fillInline(flow, text);
        HBox.setHgrow(flow, Priority.ALWAYS);
        HBox box = new HBox(7, num, flow);
        box.setAlignment(javafx.geometry.Pos.TOP_LEFT);
        box.setPadding(new javafx.geometry.Insets(0, 0, 0, 4));
        return box;
    }

    private Node codeBlock(String code, String language) {
        Label label = new Label(code);
        label.getStyleClass().add("md-code-block");
        label.setMaxWidth(Double.MAX_VALUE);
        label.setWrapText(false);
        label.setFont(Font.font("Cascadia Mono", 12));
        VBox box = new VBox();
        if (!language.isBlank()) {
            Label lang = new Label(language);
            lang.getStyleClass().add("muted");
            lang.setStyle("-fx-font-size: 10px;");
            box.getChildren().add(lang);
        }
        box.getChildren().add(label);
        box.setFillWidth(true);
        return box;
    }
}
