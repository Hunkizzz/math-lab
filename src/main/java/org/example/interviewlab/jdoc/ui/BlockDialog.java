package org.example.interviewlab.jdoc.ui;

import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import org.example.interviewlab.jdoc.integration.InlineParser;
import org.example.interviewlab.jdoc.model.Block;
import org.example.interviewlab.jdoc.model.DocRef;
import org.example.interviewlab.jdoc.model.Inline;
import org.example.interviewlab.ui.Ui;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Small structured editor for one block; avoids a monolithic editor screen. */
public final class BlockDialog {

    private BlockDialog() {
    }

    public static Optional<Block> edit(javafx.stage.Window owner, Block original) {
        if (original == null) {
            return Optional.empty();
        }
        Dialog<Block> dialog = new Dialog<>();
        dialog.initOwner(owner);
        dialog.setTitle("Редактирование блока");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(7);
        grid.setPadding(new Insets(12));
        TextField text = new TextField();
        TextField secondary = new TextField();
        TextArea body = new TextArea();
        body.setPrefRowCount(8);
        body.setWrapText(true);
        Map<String, TextField> fields = new LinkedHashMap<>();

        switch (original) {
            case Block.Heading heading -> {
                add(grid, 0, "Текст", text);
                text.setText(heading.text());
                add(grid, 1, "Уровень", secondary);
                secondary.setText(Integer.toString(heading.level()));
                add(grid, 2, "Anchor", fields.computeIfAbsent("anchor", key -> new TextField()));
                fields.get("anchor").setText(heading.anchor() == null ? "" : heading.anchor());
            }
            case Block.Paragraph paragraph -> {
                add(grid, 0, "Текст", body);
                body.setText(plain(paragraph.inlines()));
            }
            case Block.CodeBlock code -> {
                add(grid, 0, "Язык", text);
                text.setText(code.language());
                add(grid, 1, "Код", body);
                body.setText(code.code());
            }
            case Block.Callout callout -> {
                add(grid, 0, "Вариант", text);
                text.setText(callout.variant());
                add(grid, 1, "Заголовок", secondary);
                secondary.setText(callout.title());
                add(grid, 2, "Текст", body);
                body.setText(plain(callout.body()));
            }
            case Block.Quote quote -> {
                add(grid, 0, "Автор", text);
                text.setText(quote.attribution());
                add(grid, 1, "Текст", body);
                body.setText(plain(quote.body()));
            }
            case Block.ListBlock list -> {
                add(grid, 0, "Нумерованный (true/false)", text);
                text.setText(Boolean.toString(list.ordered()));
                add(grid, 1, "Пункты (по одному в строке)", body);
                body.setText(list.items().stream().map(Block.ListItem::text)
                        .reduce((a, b) -> a + "\n" + b).orElse(""));
            }
            case Block.TableBlock table -> {
                add(grid, 0, "Заголовок таблицы", text);
                text.setText(table.caption());
                add(grid, 1, "Заголовки колонок (через |)", secondary);
                secondary.setText(String.join(" | ", table.headers()));
                add(grid, 2, "Строки (одна строка = строка таблицы, колонки через |)", body);
                body.setText(table.rows().stream().map(row -> String.join(" | ", row))
                        .reduce((a, b) -> a + "\n" + b).orElse(""));
            }
            case Block.ImageBlock image -> {
                add(grid, 0, "Путь к ассету", text);
                text.setText(image.src());
                add(grid, 1, "Alt", secondary);
                secondary.setText(image.alt());
                add(grid, 2, "Подпись", fields.computeIfAbsent("caption", key -> new TextField()));
                fields.get("caption").setText(image.caption());
            }
            case Block.LinkBlock link -> {
                add(grid, 0, "Текст", text);
                text.setText(link.text());
                add(grid, 1, "DocRef (id или id#anchor)", secondary);
                secondary.setText(link.target() == null ? "" : link.target().uri());
                add(grid, 2, "URL", fields.computeIfAbsent("url", key -> new TextField()));
                fields.get("url").setText(link.url() == null ? "" : link.url());
            }
            case Block.EmbeddedDocument embedded -> {
                add(grid, 0, "Документ (id или id#anchor)", text);
                text.setText(embedded.document() == null ? "" : embedded.document().uri());
            }
            case Block.Exercise exercise -> {
                add(grid, 0, "ID задачи", text);
                text.setText(exercise.problemId());
                add(grid, 1, "Заметка", secondary);
                secondary.setText(exercise.note());
            }
            case Block.Quiz quiz -> {
                add(grid, 0, "Вопрос", text);
                text.setText(quiz.question());
                add(grid, 1, "Варианты (по одному в строке)", body);
                body.setText(String.join("\n", quiz.options()));
                add(grid, 2, "Номер правильного (с 0)", secondary);
                secondary.setText(Integer.toString(quiz.correctIndex()));
                add(grid, 3, "Объяснение", fields.computeIfAbsent("explanation",
                        key -> new TextField()));
                fields.get("explanation").setText(quiz.explanation());
            }
            case Block.Action action -> {
                add(grid, 0, "Подпись", text);
                text.setText(action.label());
                add(grid, 1, "Action ID", secondary);
                secondary.setText(action.actionId());
                add(grid, 2, "Аргументы key=value (по строке)", body);
                body.setText(action.arguments().entrySet().stream()
                        .map(entry -> entry.getKey() + "=" + entry.getValue())
                        .reduce((a, b) -> a + "\n" + b).orElse(""));
            }
            case Block.Adapter adapter -> {
                add(grid, 0, "sourceType", text);
                text.setText(adapter.sourceType());
                add(grid, 1, "sourceId", secondary);
                secondary.setText(adapter.sourceId());
                add(grid, 2, "Заголовок", fields.computeIfAbsent("title", key -> new TextField()));
                fields.get("title").setText(adapter.title());
            }
            case Block.Collapsible collapsible -> {
                add(grid, 0, "Заголовок", text);
                text.setText(collapsible.title());
                add(grid, 1, "Текст (абзацы через пустую строку)", body);
                body.setText(collapsible.blocks().stream()
                        .filter(Block.Paragraph.class::isInstance)
                        .map(Block.Paragraph.class::cast)
                        .map(paragraph -> plain(paragraph.inlines()))
                        .reduce((a, b) -> a + "\n\n" + b).orElse(""));
            }
        }
        dialog.getDialogPane().setContent(grid);
        dialog.setResultConverter(button -> button == ButtonType.OK
                ? apply(original, text, secondary, body, fields, owner) : null);
        return dialog.showAndWait();
    }

    private static Block apply(Block original, TextField text, TextField secondary,
                               TextArea body, Map<String, TextField> fields,
                               javafx.stage.Window owner) {
        String id = original.id();
        try {
            return switch (original) {
                case Block.Heading heading -> new Block.Heading(id, text.getText(),
                        parseInt(secondary.getText(), heading.level()),
                        blankToNull(fields.get("anchor").getText()));
                case Block.Paragraph ignored -> new Block.Paragraph(id,
                        InlineParser.parse(body.getText()));
                case Block.CodeBlock code -> new Block.CodeBlock(id, text.getText(), body.getText());
                case Block.Callout callout -> new Block.Callout(id, text.getText(),
                        secondary.getText(), InlineParser.parse(body.getText()));
                case Block.Quote quote -> new Block.Quote(id, InlineParser.parse(body.getText()),
                        text.getText());
                case Block.ListBlock list -> new Block.ListBlock(id,
                        Boolean.parseBoolean(text.getText()),
                        body.getText().lines().filter(line -> !line.isBlank())
                                .map(Block.ListItem::new).toList());
                case Block.TableBlock table -> new Block.TableBlock(id, text.getText(),
                        split(secondary.getText()), body.getText().lines()
                        .filter(line -> !line.isBlank()).map(BlockDialog::split).toList());
                case Block.ImageBlock image -> new Block.ImageBlock(id, text.getText(),
                        secondary.getText(), fields.get("caption").getText());
                case Block.LinkBlock link -> new Block.LinkBlock(id, text.getText(),
                        parseRef(secondary.getText()), blankToNull(fields.get("url").getText()));
                case Block.EmbeddedDocument ignored -> new Block.EmbeddedDocument(id,
                        parseRef(text.getText()), true);
                case Block.Exercise exercise -> new Block.Exercise(id, text.getText(),
                        secondary.getText(), false);
                case Block.Quiz quiz -> new Block.Quiz(id, text.getText(),
                        body.getText().lines().filter(line -> !line.isBlank()).toList(),
                        parseInt(secondary.getText(), quiz.correctIndex()),
                        fields.get("explanation").getText());
                case Block.Action action -> new Block.Action(id, text.getText(),
                        secondary.getText(), parseArguments(body.getText()), action.variant());
                case Block.Adapter adapter -> new Block.Adapter(id, text.getText(),
                        secondary.getText(), fields.get("title").getText());
                case Block.Collapsible collapsible -> new Block.Collapsible(id, text.getText(),
                        parseParagraphs(body.getText()), collapsible.open());
            };
        } catch (RuntimeException e) {
            return original;
        }
    }

    private static List<Block> parseParagraphs(String value) {
        List<Block> result = new ArrayList<>();
        for (String part : value.split("\\n\\s*\\n")) {
            if (!part.isBlank()) {
                result.add(new Block.Paragraph(null, InlineParser.parse(part.strip())));
            }
        }
        return result;
    }

    private static Map<String, String> parseArguments(String value) {
        Map<String, String> result = new LinkedHashMap<>();
        for (String line : value.lines().toList()) {
            int equals = line.indexOf('=');
            if (equals > 0) {
                result.put(line.substring(0, equals).strip(), line.substring(equals + 1).strip());
            }
        }
        return result;
    }

    private static List<String> split(String value) {
        List<String> result = new ArrayList<>();
        for (String part : value.split("\\|", -1)) {
            result.add(part.strip());
        }
        return result;
    }

    private static DocRef parseRef(String value) {
        return value == null || value.isBlank() ? null : DocRef.parse(value);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private static int parseInt(String value, int fallback) {
        try {
            return Integer.parseInt(value.strip());
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private static String plain(List<Inline> inlines) {
        StringBuilder builder = new StringBuilder();
        for (Inline inline : inlines) {
            switch (inline) {
                case Inline.Text value -> builder.append(value.text());
                case Inline.Bold value -> builder.append("**").append(value.text()).append("**");
                case Inline.Italic value -> builder.append("*").append(value.text()).append("*");
                case Inline.Highlight value -> builder.append(value.text());
                case Inline.Code value -> builder.append('`').append(value.text()).append('`');
                case Inline.Link value -> builder.append('[').append(value.text()).append("](")
                        .append(value.target() == null ? value.url() : value.target().uri())
                        .append(')');
                case Inline.Math value -> builder.append('$').append(value.expression()).append('$');
            }
        }
        return builder.toString();
    }

    private static void add(GridPane grid, int row, String label, Node field) {
        grid.add(Ui.label(label, "small"), 0, row);
        grid.add(field, 1, row);
        GridPane.setHgrow(field, javafx.scene.layout.Priority.ALWAYS);
    }
}
