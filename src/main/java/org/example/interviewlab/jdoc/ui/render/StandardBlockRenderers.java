package org.example.interviewlab.jdoc.ui.render;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextArea;
import javafx.scene.control.TitledPane;
import javafx.scene.control.ToggleGroup;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontPosture;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import org.example.interviewlab.jdoc.engine.JDocActionRegistry;
import org.example.interviewlab.jdoc.model.Block;
import org.example.interviewlab.jdoc.model.DocRef;
import org.example.interviewlab.jdoc.model.Document;
import org.example.interviewlab.jdoc.model.Inline;
import org.example.interviewlab.ui.Ui;

import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Standard renderers for every block variant in the initial schema. Each registration is
 * independent, so a new block type only needs a model variant and one registration.
 */
public final class StandardBlockRenderers {

    private StandardBlockRenderers() {
    }

    public static RendererRegistry registry() {
        RendererRegistry registry = new RendererRegistry();
        registry.register(Block.Heading.class, StandardBlockRenderers::heading);
        registry.register(Block.Paragraph.class, StandardBlockRenderers::paragraph);
        registry.register(Block.ListBlock.class, StandardBlockRenderers::list);
        registry.register(Block.TableBlock.class, StandardBlockRenderers::table);
        registry.register(Block.CodeBlock.class, StandardBlockRenderers::code);
        registry.register(Block.ImageBlock.class, StandardBlockRenderers::image);
        registry.register(Block.LinkBlock.class, StandardBlockRenderers::link);
        registry.register(Block.Callout.class, StandardBlockRenderers::callout);
        registry.register(Block.Quote.class, StandardBlockRenderers::quote);
        registry.register(Block.Collapsible.class, StandardBlockRenderers::collapsible);
        registry.register(Block.EmbeddedDocument.class, StandardBlockRenderers::embedded);
        registry.register(Block.Exercise.class, StandardBlockRenderers::exercise);
        registry.register(Block.Quiz.class, StandardBlockRenderers::quiz);
        registry.register(Block.Action.class, StandardBlockRenderers::action);
        registry.register(Block.Adapter.class, StandardBlockRenderers::adapter);
        return registry;
    }

    public static TextFlow inlineFlow(List<Inline> inlines, JDocRenderContext context) {
        TextFlow flow = new TextFlow();
        flow.setLineSpacing(2);
        for (Inline inline : inlines) {
            switch (inline) {
                case Inline.Text text -> flow.getChildren().add(text(text.text()));
                case Inline.Bold bold -> {
                    Text node = text(bold.text());
                    node.setFont(Font.font(null, FontWeight.BOLD, 13));
                    flow.getChildren().add(node);
                }
                case Inline.Italic italic -> {
                    Text node = text(italic.text());
                    node.setFont(Font.font(null, FontPosture.ITALIC, 13));
                    flow.getChildren().add(node);
                }
                case Inline.Highlight highlight -> {
                    Text node = text(highlight.text());
                    node.setStyle("-fx-fill: #f0b429;");
                    flow.getChildren().add(node);
                }
                case Inline.Code code -> {
                    Text node = new Text(code.text());
                    node.getStyleClass().add("md-inline-code");
                    flow.getChildren().add(node);
                }
                case Inline.Math math -> {
                    Text node = new Text(math.expression());
                    node.getStyleClass().add("mono");
                    flow.getChildren().add(node);
                }
                case Inline.Link link -> flow.getChildren().add(inlineLink(link, context));
            }
        }
        return flow;
    }

    private static Node inlineLink(Inline.Link link, JDocRenderContext context) {
        Hyperlink hyperlink = new Hyperlink(link.text().isBlank() ? link.url() : link.text());
        hyperlink.getStyleClass().add("term-link");
        if (link.target() != null) {
            hyperlink.setOnAction(event -> context.open(link.target()));
        } else if (link.url() != null) {
            hyperlink.setTooltip(new javafx.scene.control.Tooltip(link.url()));
            hyperlink.setOnAction(event -> external(link.url(), context));
        }
        return hyperlink;
    }

    private static Text text(String value) {
        Text text = new Text(value == null ? "" : value);
        text.getStyleClass().add("md-text");
        return text;
    }

    private static Node heading(Block.Heading block, JDocRenderContext context) {
        Label label = Ui.label(block.text(), "h" + block.level());
        label.setId("jdoc-anchor-" + (block.anchor() == null ? block.id() : block.anchor()));
        if (block.anchor() != null) {
            context.registerAnchor(block.anchor(), label);
        }
        return label;
    }

    private static Node paragraph(Block.Paragraph block, JDocRenderContext context) {
        TextFlow flow = inlineFlow(block.inlines(), context);
        flow.setPadding(new Insets(1, 0, 2, 0));
        return flow;
    }

    private static Node list(Block.ListBlock block, JDocRenderContext context) {
        VBox box = new VBox(5);
        int index = 1;
        for (Block.ListItem item : block.items()) {
            TextFlow flow = inlineFlow(org.example.interviewlab.jdoc.integration.InlineParser
                    .parse(item.text()), context);
            Label marker = Ui.label(block.ordered() ? (index++) + "." : "•", "muted", "small");
            marker.setMinWidth(block.ordered() ? 22 : 14);
            HBox row = new HBox(7, marker, flow);
            row.setAlignment(Pos.TOP_LEFT);
            HBox.setHgrow(flow, Priority.ALWAYS);
            box.getChildren().add(row);
        }
        return box;
    }

    private static Node table(Block.TableBlock block, JDocRenderContext context) {
        VBox card = Ui.card();
        if (!block.caption().isBlank()) {
            card.getChildren().add(Ui.label(block.caption(), "card-title"));
        }
        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(7);
        for (int c = 0; c < block.headers().size(); c++) {
            Label header = Ui.label(block.headers().get(c), "card-title");
            header.setWrapText(true);
            grid.add(header, c, 0);
        }
        for (int r = 0; r < block.rows().size(); r++) {
            List<String> row = block.rows().get(r);
            for (int c = 0; c < Math.max(row.size(), block.headers().size()); c++) {
                String value = c < row.size() ? row.get(c) : "";
                Label cell = Ui.label(value, "small");
                cell.setWrapText(true);
                cell.setMaxWidth(420);
                grid.add(cell, c, r + 1);
            }
        }
        card.getChildren().add(grid);
        return card;
    }

    private static Node code(Block.CodeBlock block, JDocRenderContext context) {
        VBox card = Ui.card();
        HBox header = new HBox(8, Ui.label(block.language().isBlank() ? "code" : block.language(),
                "muted", "small"), Ui.hSpacer(),
                Ui.copyButton(block::code));
        header.setAlignment(Pos.CENTER_LEFT);
        TextArea area = new TextArea(block.code());
        area.setEditable(false);
        area.setWrapText(false);
        area.getStyleClass().add("mono");
        area.setPrefRowCount(Math.min(22, Math.max(3, block.code().split("\n").length)));
        area.setMaxWidth(Double.MAX_VALUE);
        card.getChildren().addAll(header, area);
        return card;
    }

    private static Node image(Block.ImageBlock block, JDocRenderContext context) {
        VBox box = new VBox(4);
        Optional<byte[]> bytes = context.asset(block.src());
        if (bytes.isPresent()) {
            ImageView view = new ImageView(new Image(new ByteArrayInputStream(bytes.get())));
            view.setPreserveRatio(true);
            view.setFitWidth(680);
            view.setSmooth(true);
            box.getChildren().add(view);
        } else {
            box.getChildren().add(Ui.label("Изображение недоступно: " + block.src(),
                    "muted", "small"));
        }
        if (!block.caption().isBlank()) {
            box.getChildren().add(Ui.label(block.caption(), "muted", "small"));
        }
        return box;
    }

    private static Node link(Block.LinkBlock block, JDocRenderContext context) {
        Hyperlink link = new Hyperlink(block.text().isBlank() ? block.target() == null
                ? block.url() : block.target().documentId() : block.text());
        link.getStyleClass().add("term-link");
        if (block.target() != null) {
            link.setOnAction(event -> context.open(block.target()));
        } else if (block.url() != null) {
            link.setTooltip(new javafx.scene.control.Tooltip(block.url()));
            link.setOnAction(event -> external(block.url(), context));
        }
        return link;
    }

    private static Node callout(Block.Callout block, JDocRenderContext context) {
        VBox box = new VBox(5);
        box.getStyleClass().addAll("card-flat", "callout-" + block.variant());
        if (!block.title().isBlank()) {
            box.getChildren().add(Ui.label(block.title(), "card-title"));
        }
        box.getChildren().add(inlineFlow(block.body(), context));
        return box;
    }

    private static Node quote(Block.Quote block, JDocRenderContext context) {
        VBox box = new VBox(4);
        box.getStyleClass().add("jdoc-quote");
        box.getChildren().add(inlineFlow(block.body(), context));
        if (!block.attribution().isBlank()) {
            box.getChildren().add(Ui.label("— " + block.attribution(), "muted", "small"));
        }
        return box;
    }

    private static Node collapsible(Block.Collapsible block, JDocRenderContext context) {
        VBox content = new VBox(7);
        RendererRegistry registry = registry();
        for (Block child : block.blocks()) {
            content.getChildren().add(registry.render(child, context));
        }
        TitledPane pane = new TitledPane(block.title(), content);
        pane.setExpanded(block.open());
        pane.getStyleClass().add("card-flat");
        return pane;
    }

    private static Node embedded(Block.EmbeddedDocument block, JDocRenderContext context) {
        if (block.document() == null) {
            return JDocRenderer.placeholder("Встроенный документ не указан");
        }
        if (context.depth() >= 2) {
            return JDocRenderer.placeholder("Вложенность документов ограничена");
        }
        Optional<Document> document = context.engine().document(block.document().documentId());
        if (document.isEmpty()) {
            return JDocRenderer.placeholder("Документ не найден: "
                    + block.document().documentId());
        }
        Document found = document.get();
        VBox card = Ui.card();
        card.getChildren().addAll(Ui.label(found.title(), "h3"),
                Ui.label(found.metadata().summary(), "muted", "small"));
        card.getChildren().add(Ui.button("Открыть документ",
                () -> context.open(block.document())));
        return card;
    }

    private static Node exercise(Block.Exercise block, JDocRenderContext context) {
        VBox card = Ui.card();
        Optional<Document> problem = context.engine().document("problem:" + block.problemId());
        if (problem.isPresent()) {
            card.getChildren().addAll(Ui.label(problem.get().title(), "h3"),
                    Ui.label(problem.get().metadata().summary(), "muted", "small"));
        } else {
            card.getChildren().add(Ui.label("Задача не найдена: " + block.problemId(),
                    "muted", "small"));
        }
        if (!block.note().isBlank()) {
            card.getChildren().add(Ui.label(block.note(), "small"));
        }
        Button open = Ui.primary("Открыть задачу", () -> {
            JDocActionRegistry.ActionResult result = context.engine().actions()
                    .execute("app.open-problem", Map.of("id", block.problemId()));
            if (result.success()) {
                context.status(result.message());
            } else {
                context.open(DocRef.document("problem:" + block.problemId()));
            }
        });
        card.getChildren().add(open);
        return card;
    }

    private static Node quiz(Block.Quiz block, JDocRenderContext context) {
        VBox card = Ui.card();
        card.getChildren().addAll(Ui.label(block.question(), "h3"));
        ToggleGroup group = new ToggleGroup();
        for (String option : block.options()) {
            RadioButton button = new RadioButton(option);
            button.setToggleGroup(group);
            button.setWrapText(true);
            card.getChildren().add(button);
        }
        Label feedback = Ui.label("", "small");
        feedback.setWrapText(true);
        Button check = Ui.button("Проверить", () -> {
            if (!(group.getSelectedToggle() instanceof RadioButton selected)) {
                feedback.setText("Выберите вариант ответа.");
                return;
            }
            int index = block.options().indexOf(selected.getText());
            if (index == block.correctIndex()) {
                feedback.setText("Верно. " + block.explanation());
                feedback.getStyleClass().add("ok-text");
            } else {
                feedback.setText("Пока неверно. " + block.explanation());
            }
        });
        card.getChildren().addAll(check, feedback);
        return card;
    }

    private static Node action(Block.Action block, JDocRenderContext context) {
        Button button = switch (block.variant()) {
            case "ghost" -> Ui.ghost(block.label(), () -> execute(block, context));
            case "danger" -> Ui.button(block.label(), () -> execute(block, context));
            default -> Ui.primary(block.label(), () -> execute(block, context));
        };
        if (!context.engine().actions().has(block.actionId())) {
            button.setDisable(true);
            button.setTooltip(new javafx.scene.control.Tooltip(
                    "Действие не зарегистрировано: " + block.actionId()));
        }
        return button;
    }

    private static void execute(Block.Action block, JDocRenderContext context) {
        JDocActionRegistry.ActionResult result = context.engine().actions()
                .execute(block.actionId(), block.arguments());
        context.status(result.message());
    }

    private static Node adapter(Block.Adapter block, JDocRenderContext context) {
        String id = block.sourceType() + ":" + block.sourceId();
        Optional<Document> document = context.engine().document(id);
        VBox card = Ui.card();
        String title = block.title().isBlank()
                ? document.map(Document::title).orElse(block.sourceId()) : block.title();
        card.getChildren().add(Ui.label(title, "h3"));
        document.ifPresent(value -> card.getChildren().add(
                Ui.label(value.metadata().summary(), "muted", "small")));
        card.getChildren().add(Ui.button("Открыть " + block.sourceType(),
                () -> context.open(DocRef.document(id))));
        return card;
    }

    private static void external(String url, JDocRenderContext context) {
        try {
            if (java.awt.Desktop.isDesktopSupported()) {
                java.awt.Desktop.getDesktop().browse(java.net.URI.create(url));
                context.status("Открыта ссылка: " + url);
            } else {
                context.status("Внешние ссылки недоступны: " + url);
            }
        } catch (Exception e) {
            context.status("Не удалось открыть ссылку: " + e.getMessage());
        }
    }
}
