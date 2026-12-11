package org.example.interviewlab.jdoc.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.example.interviewlab.AppContext;
import org.example.interviewlab.i18n.I18n;
import org.example.interviewlab.jdoc.JDocJson;
import org.example.interviewlab.jdoc.engine.DocumentEngine;
import org.example.interviewlab.jdoc.model.Block;
import org.example.interviewlab.jdoc.model.Document;
import org.example.interviewlab.jdoc.model.DocumentMetadata;
import org.example.interviewlab.jdoc.model.Inline;
import org.example.interviewlab.jdoc.ui.render.JDocRenderContext;
import org.example.interviewlab.jdoc.ui.render.JDocRenderer;
import org.example.interviewlab.jdoc.ui.render.StandardBlockRenderers;
import org.example.interviewlab.jdoc.validation.ValidationIssue;
import org.example.interviewlab.jdoc.validation.ValidationResult;
import org.example.interviewlab.ui.Ui;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Structured block editor with live preview and validation. It shares the same model, validator,
 * repository and renderer as the viewer; there is no second document format for editing.
 */
public final class JDocStudioView {

    private final AppContext context;
    private final DocumentEngine engine;
    private final boolean existingDocument;
    private Document draft;
    private final Consumer<Document> onSaved;
    private final TextField id = new TextField();
    private final TextField title = new TextField();
    private final TextField category = new TextField();
    private final TextField tags = new TextField();
    private final TextField summary = new TextField();
    private final TextField docStatus = new TextField();
    private final ListView<Block> blockList = new ListView<>();
    private final VBox preview = new VBox(10);
    private final Label status = Ui.label("", "muted", "small");

    public JDocStudioView(AppContext context, DocumentEngine engine, Document document,
                          Consumer<Document> onSaved) {
        this.context = context;
        this.engine = engine;
        this.existingDocument = document != null;
        this.onSaved = onSaved;
        this.draft = document != null ? document : newDraft();
    }

    public Node build() {
        BorderPane root = new BorderPane();
        root.getStyleClass().add("jdoc-studio");
        root.setTop(toolbar());
        root.setBottom(status);
        SplitPane split = new SplitPane(leftPane(), previewPane());
        split.setDividerPositions(0.48);
        split.setMinWidth(0);
        root.setCenter(split);
        fillMetadata();
        id.setEditable(!existingDocument);
        refreshBlocks();
        refreshPreview();
        return root;
    }

    private Node toolbar() {
        Button save = Ui.primary("Сохранить", this::save);
        Button validate = Ui.button("Проверить", this::validateDialog);
        Button json = Ui.button("JSON", this::rawJson);
        HBox bar = new HBox(8, Ui.label("JDoc Studio", "h2"), Ui.hSpacer(), validate, json, save);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(8, 12, 8, 12));
        bar.getStyleClass().add("jdoc-toolbar");
        return bar;
    }

    private Node leftPane() {
        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(6);
        add(form, 0, "ID", id);
        add(form, 1, "Заголовок", title);
        add(form, 2, "Категория", category);
        add(form, 3, "Теги (через запятую)", tags);
        add(form, 4, "Кратко", summary);
        add(form, 5, "Статус", docStatus);

        MenuButton add = new MenuButton("+ Блок");
        for (String type : List.of("heading", "paragraph", "list", "table", "code", "image",
                "link", "callout", "quote", "collapsible", "embedded", "exercise", "quiz",
                "action", "adapter")) {
            MenuItem item = new MenuItem(type);
            item.setOnAction(event -> addBlock(type));
            add.getItems().add(item);
        }
        Button edit = Ui.button("Изменить", this::editSelected);
        Button up = Ui.button("↑", () -> move(-1));
        Button down = Ui.button("↓", () -> move(1));
        Button remove = Ui.button("Удалить", this::removeSelected);
        FlowPane blockActions = new FlowPane(6, 6, add, edit, up, down, remove);
        blockList.setCellFactory(view -> new ListCell<>() {
            @Override
            protected void updateItem(Block item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : blockLabel(item));
            }
        });
        blockList.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                editSelected();
            }
        });
        VBox left = new VBox(8, hint(), Ui.label("Метаданные", "overline"), form,
                Ui.label("Блоки", "overline"), blockActions, blockList);
        left.setPadding(new Insets(10));
        VBox.setVgrow(blockList, Priority.ALWAYS);
        return left;
    }

    private Node previewPane() {
        preview.setPadding(new Insets(12, 18, 20, 18));
        preview.setMinWidth(0);
        ScrollPane scroll = Ui.scroll(preview);
        scroll.setFitToWidth(true);
        VBox box = new VBox(6, Ui.label("Предпросмотр", "overline"), scroll);
        box.setPadding(new Insets(10));
        VBox.setVgrow(scroll, Priority.ALWAYS);
        return box;
    }

    private Node hint() {
        Label hint = Ui.label(I18n.tr("jdoc.hint.studio"), "muted", "small");
        hint.setWrapText(true);
        hint.setMaxWidth(Double.MAX_VALUE);
        hint.setMinWidth(0);
        return hint;
    }

    private void fillMetadata() {
        id.setText(draft.id());
        title.setText(draft.title());
        category.setText(draft.category());
        tags.setText(String.join(", ", draft.tags()));
        summary.setText(draft.metadata().summary());
        docStatus.setText(draft.metadata().status());
    }

    private void addBlock(String type) {
        applyMetadata();
        List<Block> blocks = new ArrayList<>(draft.blocks());
        blocks.add(defaultBlock(type));
        draft = draft.withBlocks(blocks);
        refreshBlocks();
        blockList.getSelectionModel().selectLast();
        refreshPreview();
    }

    private void editSelected() {
        Block selected = blockList.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        javafx.stage.Window owner = blockList.getScene() == null
                ? null : blockList.getScene().getWindow();
        BlockDialog.edit(owner, selected).ifPresent(edited -> {
            List<Block> blocks = new ArrayList<>(draft.blocks());
            int index = blocks.indexOf(selected);
            if (index >= 0) {
                blocks.set(index, edited);
                draft = draft.withBlocks(blocks);
                refreshBlocks();
                blockList.getSelectionModel().select(index);
                refreshPreview();
            }
        });
    }

    private void move(int delta) {
        int index = blockList.getSelectionModel().getSelectedIndex();
        List<Block> blocks = new ArrayList<>(draft.blocks());
        int target = index + delta;
        if (index < 0 || target < 0 || target >= blocks.size()) {
            return;
        }
        Block value = blocks.remove(index);
        blocks.add(target, value);
        draft = draft.withBlocks(blocks);
        refreshBlocks();
        blockList.getSelectionModel().select(target);
        refreshPreview();
    }

    private void removeSelected() {
        int index = blockList.getSelectionModel().getSelectedIndex();
        if (index < 0) {
            return;
        }
        List<Block> blocks = new ArrayList<>(draft.blocks());
        blocks.remove(index);
        draft = draft.withBlocks(blocks);
        refreshBlocks();
        refreshPreview();
    }

    private void refreshBlocks() {
        blockList.getItems().setAll(draft.blocks());
    }

    private void refreshPreview() {
        applyMetadata();
        preview.getChildren().clear();
        preview.getChildren().add(Ui.label(draft.title(), "h1"));
        if (!draft.metadata().summary().isBlank()) {
            preview.getChildren().add(Ui.label(draft.metadata().summary(), "muted"));
        }
        JDocRenderContext renderContext = new JDocRenderContext(engine, ref -> status.setText(
                "Ссылка: " + ref.uri()), status::setText, 0);
        JDocRenderer renderer = new JDocRenderer(StandardBlockRenderers.registry(), renderContext);
        preview.getChildren().add(renderer.render(draft));
    }

    private void save() {
        applyMetadata();
        try {
            Document saved = engine.save(draft);
            status.setText("Сохранено: " + saved.id());
            if (onSaved != null) {
                onSaved.accept(saved);
            }
        } catch (DocumentEngine.InvalidDocumentException e) {
            showIssues(e.result());
        } catch (IOException | RuntimeException e) {
            status.setText("Ошибка сохранения: " + e.getMessage());
        }
    }

    private void validateDialog() {
        applyMetadata();
        showIssues(engine.validate(draft));
    }

    private void showIssues(ValidationResult result) {
        Alert alert = new Alert(result.hasErrors() ? Alert.AlertType.ERROR
                : Alert.AlertType.INFORMATION);
        alert.setTitle("Валидация JDoc");
        alert.setHeaderText(result.hasErrors() ? "Найдены ошибки" : "Документ корректен");
        StringBuilder text = new StringBuilder();
        for (ValidationIssue issue : result.issues()) {
            text.append(issue).append('\n');
        }
        if (text.isEmpty()) {
            text.append("Ошибок и предупреждений нет.");
        }
        TextArea area = new TextArea(text.toString());
        area.setEditable(false);
        area.setWrapText(true);
        area.setPrefRowCount(12);
        alert.getDialogPane().setContent(area);
        alert.showAndWait();
    }

    private void rawJson() {
        applyMetadata();
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Сырой JSON");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        TextArea area = new TextArea();
        try {
            area.setText(JDocJson.write(draft));
        } catch (IOException e) {
            area.setText("{}");
        }
        area.setPrefRowCount(24);
        area.setPrefColumnCount(90);
        area.setWrapText(false);
        dialog.getDialogPane().setContent(area);
        dialog.showAndWait().filter(button -> button == ButtonType.OK).ifPresent(button -> {
            try {
                draft = JDocJson.read(area.getText());
                fillMetadata();
                refreshBlocks();
                refreshPreview();
                status.setText("JSON применён");
            } catch (IOException | RuntimeException e) {
                status.setText("Ошибка JSON: " + e.getMessage());
            }
        });
    }

    private void applyMetadata() {
        List<String> parsedTags = tags.getText() == null ? List.of()
                : java.util.Arrays.stream(tags.getText().split(","))
                .map(String::strip).filter(value -> !value.isBlank()).toList();
        DocumentMetadata metadata = new DocumentMetadata(summary.getText(),
                draft.metadata().locale(), docStatus.getText(), "user", Map.of());
        draft = new Document(id.getText(), title.getText(), Document.CURRENT_SCHEMA, metadata,
                parsedTags, category.getText(), draft.blocks());
    }

    private Block defaultBlock(String type) {
        return switch (type) {
            case "heading" -> new Block.Heading(null, "Новый заголовок", 2, "");
            case "list" -> new Block.ListBlock(null, false,
                    List.of(new Block.ListItem("Первый пункт")));
            case "table" -> new Block.TableBlock(null, "", List.of("Колонка 1", "Колонка 2"),
                    List.of(List.of("", "")));
            case "code" -> new Block.CodeBlock(null, "java", "// код");
            case "image" -> new Block.ImageBlock(null, "", "", "");
            case "link" -> new Block.LinkBlock(null, "Ссылка", null, "https://example.com");
            case "callout" -> new Block.Callout(null, "info", "Заметка",
                    List.of(new Inline.Text("Текст")));
            case "quote" -> new Block.Quote(null, List.of(new Inline.Text("Цитата")), "");
            case "collapsible" -> new Block.Collapsible(null, "Подробнее",
                    List.of(Block.paragraph("Содержимое")), false);
            case "embedded" -> new Block.EmbeddedDocument(null, new org.example.interviewlab.jdoc.model.DocRef("jdoc", null), true);
            case "exercise" -> new Block.Exercise(null, "two-sum", "", false);
            case "quiz" -> new Block.Quiz(null, "Вопрос?", List.of("Да", "Нет"), 0, "");
            case "action" -> new Block.Action(null, "Открыть JDoc", "jdoc.open-document",
                    Map.of("id", "jdoc"), "primary");
            case "adapter" -> new Block.Adapter(null, "topic", "java-core-oop", "");
            default -> new Block.Paragraph(null, List.of(new Inline.Text("Новый абзац")));
        };
    }

    private static String blockLabel(Block block) {
        return switch (block) {
            case Block.Heading heading -> "H" + heading.level() + " · " + heading.text();
            case Block.Paragraph paragraph -> "Абзац · " + first(paragraph.inlines());
            case Block.ListBlock list -> "Список · " + list.items().size() + " п.";
            case Block.TableBlock table -> "Таблица · " + table.rows().size() + " стр.";
            case Block.CodeBlock code -> "Код · " + code.language();
            case Block.ImageBlock image -> "Изображение · " + image.src();
            case Block.LinkBlock link -> "Ссылка · " + link.text();
            case Block.Callout callout -> "Callout · " + callout.title();
            case Block.Quote quote -> "Цитата";
            case Block.Collapsible collapsible -> "Сворачиваемый · " + collapsible.title();
            case Block.EmbeddedDocument embedded -> "Встроенный документ";
            case Block.Exercise exercise -> "Задача · " + exercise.problemId();
            case Block.Quiz quiz -> "Квиз · " + quiz.question();
            case Block.Action action -> "Действие · " + action.label();
            case Block.Adapter adapter -> "Адаптер · " + adapter.sourceId();
        };
    }

    private static String first(List<Inline> inlines) {
        for (Inline inline : inlines) {
            return switch (inline) {
                case Inline.Text value -> value.text();
                case Inline.Bold value -> value.text();
                case Inline.Italic value -> value.text();
                case Inline.Highlight value -> value.text();
                case Inline.Code value -> value.text();
                case Inline.Link value -> value.text();
                case Inline.Math value -> value.expression();
            };
        }
        return "";
    }

    private static void add(GridPane grid, int row, String label, Node field) {
        grid.add(Ui.label(label, "small"), 0, row);
        grid.add(field, 1, row);
        GridPane.setHgrow(field, Priority.ALWAYS);
        field.setStyle("-fx-min-width: 240px;");
    }

    private static Document newDraft() {
        return new Document("draft-" + UUID.randomUUID().toString().substring(0, 8),
                "Новый документ", Document.CURRENT_SCHEMA,
                new DocumentMetadata("", "ru", "draft", "user", Map.of()), List.of(),
                "Документы", List.of(Block.paragraph("Начните с заголовка и абзаца.")));
    }
}
