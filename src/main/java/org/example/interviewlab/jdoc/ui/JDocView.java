package org.example.interviewlab.jdoc.ui;

import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.example.interviewlab.AppContext;
import org.example.interviewlab.i18n.I18n;
import org.example.interviewlab.jdoc.JDocRepositories;
import org.example.interviewlab.jdoc.engine.DocumentEngine;
import org.example.interviewlab.jdoc.engine.JDocActionRegistry;
import org.example.interviewlab.jdoc.engine.JDocActions;
import org.example.interviewlab.jdoc.model.DocRef;
import org.example.interviewlab.jdoc.model.Document;
import org.example.interviewlab.jdoc.model.DocumentDescriptor;
import org.example.interviewlab.jdoc.model.SearchHit;
import org.example.interviewlab.jdoc.ui.render.JDocRenderContext;
import org.example.interviewlab.jdoc.ui.render.JDocRenderer;
import org.example.interviewlab.jdoc.ui.render.StandardBlockRenderers;
import org.example.interviewlab.navigation.Navigator;
import org.example.interviewlab.ui.Ui;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Native JavaFX knowledge workspace: explorer + tabs + document reader + TOC/backlinks.
 *
 * <p>The viewer is deliberately only a consumer of {@link DocumentEngine}; navigation, search,
 * validation and storage remain independent of JavaFX.</p>
 */
public final class JDocView {

    private final AppContext context;
    private final Navigator navigator;
    private final JDocActionRegistry actions;
    private final DocumentEngine engine;
    private final BorderPane root = new BorderPane();
    private final TabPane tabs = new TabPane();
    private final Map<String, TabState> states = new LinkedHashMap<>();
    private final VBox explorer = new VBox(8);
    private final VBox inspector = new VBox(9);
    private final Label status = Ui.label("", "muted", "small");
    private final Label viewerHint = Ui.label(I18n.tr("jdoc.hint.viewer"), "muted", "small");
    private final TextField search = new TextField();
    private final TextField explorerFilter = new TextField();
    private final List<String> history = new ArrayList<>();
    private int historyIndex = -1;
    private boolean historyNavigation;
    private TreeView<ExplorerEntry> tree;

    public JDocView(AppContext context, Navigator navigator) {
        this.context = context;
        this.navigator = navigator;
        this.actions = JDocActions.standard(context, navigator, this::openReference);
        this.engine = new DocumentEngine(JDocRepositories.create(context), actions);
    }

    public Node build() {
        root.getStyleClass().add("jdoc-workspace");
        root.setId("jdoc-root");
        root.setMinWidth(0);
        // Shell content is a StackPane; without this the workspace would be centered.
        StackPane.setAlignment(root, Pos.TOP_LEFT);
        root.sceneProperty().addListener((observable, oldScene, scene) -> {
            root.maxWidthProperty().unbind();
            root.prefWidthProperty().unbind();
            if (scene != null) {
                javafx.beans.binding.DoubleBinding width =
                        javafx.beans.binding.Bindings.createDoubleBinding(
                                () -> Math.max(0, scene.getWidth() - 250),
                                scene.widthProperty());
                root.maxWidthProperty().bind(width);
                root.prefWidthProperty().bind(width);
            }
        });
        root.setTop(toolbar());
        root.setBottom(statusBar());
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.ALL_TABS);
        tabs.setId("jdoc-tabs");
        tabs.setMinWidth(0);
        tabs.setPrefWidth(0);
        tabs.setMaxWidth(Double.MAX_VALUE);
        tabs.getSelectionModel().selectedItemProperty().addListener(
                (observable, old, value) -> inspectorFor(value));
        VBox leftColumn = new VBox(8, explorerPane(), inspectorPane());
        leftColumn.setMinWidth(220);
        leftColumn.setPrefWidth(260);
        leftColumn.setMaxWidth(280);
        VBox.setVgrow(explorer, Priority.ALWAYS);
        HBox columns = new HBox(leftColumn, tabs);
        columns.setMinWidth(0);
        HBox.setHgrow(tabs, Priority.ALWAYS);
        root.setCenter(columns);
        setStatus("JDoc загружает каталог…");
        buildExplorer();
        openInitial();
        return root;
    }

    public DocumentEngine engine() {
        return engine;
    }

    private Node toolbar() {
        Button back = Ui.ghost("←", this::back);
        Button forward = Ui.ghost("→", this::forward);
        Button home = Ui.ghost("⌂", () -> openReference(DocRef.document("jdoc")));
        Button newDocument = Ui.button("+ Документ", () -> openStudio(null));
        search.setPromptText("Поиск по документам, темам и задачам…");
        search.setMinWidth(180);
        search.setMaxWidth(440);
        HBox.setHgrow(search, Priority.ALWAYS);
        search.setOnAction(event -> performSearch());
        search.textProperty().addListener((observable, old, value) -> {
            if (value == null || value.isBlank()) {
                showExplorer();
            }
        });
        Label title = Ui.label("JDoc", "h2");
        HBox bar = new HBox(8, back, forward, home, title, search, newDocument);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(8, 12, 8, 12));
        bar.getStyleClass().add("jdoc-toolbar");
        return bar;
    }

    private Node statusBar() {
        HBox box = new HBox(8, status);
        box.setPadding(new Insets(4, 12, 6, 12));
        box.getStyleClass().add("jdoc-status");
        HBox.setHgrow(status, Priority.ALWAYS);
        return box;
    }

    private Node explorerPane() {
        explorer.setMinWidth(180);
        explorer.setPrefWidth(220);
        explorer.setMaxWidth(240);
        explorer.setId("jdoc-explorer");
        explorer.setPadding(new Insets(8));
        Label heading = Ui.label("Документы", "overline");
        viewerHint.setWrapText(true);
        viewerHint.setMaxWidth(Double.MAX_VALUE);
        viewerHint.setMinWidth(0);
        explorerFilter.setPromptText("Фильтр каталога");
        explorerFilter.textProperty().addListener((observable, old, value) -> buildExplorer(value));
        tree = new TreeView<>();
        tree.setShowRoot(false);
        tree.setCellFactory(view -> new TreeCell<>() {
            @Override
            protected void updateItem(ExplorerEntry item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : item.label());
                setTooltip(empty || item == null || item.id() == null
                        ? null : new javafx.scene.control.Tooltip(item.category()));
            }
        });
        tree.setOnMouseClicked(event -> {
            if (event.getClickCount() >= 1 && tree.getSelectionModel().getSelectedItem() != null) {
                ExplorerEntry selected = tree.getSelectionModel().getSelectedItem().getValue();
                if (selected != null && selected.id() != null) {
                    openReference(DocRef.document(selected.id()));
                }
            }
        });
        explorer.getChildren().addAll(heading, viewerHint, explorerFilter, tree);
        VBox.setVgrow(tree, Priority.ALWAYS);
        return explorer;
    }

    private Node inspectorPane() {
        inspector.setMinWidth(210);
        inspector.setPrefWidth(250);
        inspector.setPadding(new Insets(10));
        ScrollPane scroll = Ui.scroll(inspector);
        scroll.setId("jdoc-inspector");
        scroll.setMinWidth(180);
        scroll.setPrefWidth(250);
        scroll.setMaxWidth(270);
        scroll.setPrefHeight(240);
        scroll.setMaxHeight(280);
        return scroll;
    }

    private void buildExplorer() {
        buildExplorer("");
    }

    private void buildExplorer(String query) {
        String normalized = query == null ? "" : query.strip().toLowerCase(java.util.Locale.ROOT);
        TreeItem<ExplorerEntry> rootItem = new TreeItem<>(new ExplorerEntry("", null, ""));
        Map<String, TreeItem<ExplorerEntry>> groups = new LinkedHashMap<>();
        for (DocumentDescriptor descriptor : engine.documents()) {
            if (!normalized.isBlank()
                    && !(descriptor.title().toLowerCase(java.util.Locale.ROOT).contains(normalized)
                    || descriptor.category().toLowerCase(java.util.Locale.ROOT).contains(normalized)
                    || descriptor.tags().stream().anyMatch(tag -> tag.toLowerCase(
                            java.util.Locale.ROOT).contains(normalized)))) {
                continue;
            }
            TreeItem<ExplorerEntry> group = groups.computeIfAbsent(descriptor.category(),
                    category -> {
                        TreeItem<ExplorerEntry> item = new TreeItem<>(
                                new ExplorerEntry(category, null, category));
                        item.setExpanded(true);
                        rootItem.getChildren().add(item);
                        return item;
                    });
            group.getChildren().add(new TreeItem<>(new ExplorerEntry(descriptor.title(),
                    descriptor.id(), descriptor.category())));
        }
        if (tree != null) {
            tree.setRoot(rootItem);
            if (rootItem.getChildren().size() == 1) {
                rootItem.getChildren().get(0).setExpanded(true);
            }
        }
    }

    private void showExplorer() {
        if (tree == null) {
            return;
        }
        explorer.getChildren().setAll(Ui.label("Документы", "overline"), viewerHint,
                explorerFilter, tree);
        VBox.setVgrow(tree, Priority.ALWAYS);
        buildExplorer(explorerFilter.getText());
    }

    private void openInitial() {
        Optional<DocumentDescriptor> initial = engine.descriptor("jdoc");
        if (initial.isEmpty() && !engine.documents().isEmpty()) {
            initial = Optional.of(engine.documents().get(0));
        }
        initial.ifPresent(descriptor -> openReference(DocRef.document(descriptor.id())));
    }

    private void openReference(DocRef reference) {
        if (reference == null) {
            return;
        }
        Optional<Document> loaded = engine.document(reference.documentId());
        if (loaded.isEmpty()) {
            setStatus("Документ не найден: " + reference.documentId()
                    + (engine.lastError().isBlank() ? "" : " · " + engine.lastError()));
            return;
        }
        Document document = loaded.get();
        if (!historyNavigation) {
            recordHistory(reference);
        }
        TabState state = states.get(document.id());
        if (state == null) {
            state = createTab(document);
            states.put(document.id(), state);
            tabs.getTabs().add(state.tab());
        }
        tabs.getSelectionModel().select(state.tab());
        refreshInspector(state);
        if (reference.anchor() != null) {
            scrollToAnchor(state, reference.anchor());
        }
        setStatus(document.title() + " · " + document.category());
    }

    private TabState createTab(Document document) {
        JDocRenderContext renderContext = new JDocRenderContext(engine, this::openReference,
                this::setStatus, 0);
        JDocRenderer renderer = new JDocRenderer(StandardBlockRenderers.registry(), renderContext);
        VBox content = new VBox(10, documentHeader(document), renderer.render(document));
        content.setPadding(new Insets(12, 18, 20, 18));
        content.setMinWidth(0);
        ScrollPane scroll = Ui.scroll(content);
        scroll.setFitToWidth(true);
        scroll.setMinWidth(0);
        content.maxWidthProperty().bind(javafx.beans.binding.Bindings.createDoubleBinding(
                () -> Math.max(0, scroll.getViewportBounds().getWidth() - 20),
                scroll.viewportBoundsProperty()));
        content.prefWidthProperty().bind(javafx.beans.binding.Bindings.createDoubleBinding(
                () -> Math.max(0, scroll.getViewportBounds().getWidth() - 20),
                scroll.viewportBoundsProperty()));
        Tab tab = new Tab(document.title());
        tab.setClosable(true);
        tab.setContent(scroll);
        tab.setUserData(document.id());
        tab.setOnClosed(event -> states.remove(document.id()));
        return new TabState(document, tab, scroll, renderContext);
    }

    private Node documentHeader(Document document) {
        VBox header = new VBox(5);
        Label breadcrumb = Ui.label("JDoc / " + document.category() + " / " + document.title(),
                "muted", "small");
        Label title = Ui.label(document.title(), "h1");
        Label summary = Ui.label(document.metadata().summary(), "muted");
        summary.setWrapText(true);
        summary.setMaxWidth(Double.MAX_VALUE);
        FlowPane chips = new FlowPane(5, 4);
        chips.getChildren().add(Ui.chip(document.category()));
        for (String tag : document.tags()) {
            chips.getChildren().add(Ui.chip(tag));
        }
        HBox actions = new HBox(7);
        if (!engine.descriptor(document.id()).map(DocumentDescriptor::readOnly)
                .orElse(true)) {
            actions.getChildren().add(Ui.button("Редактировать", () -> openStudio(document)));
        }
        actions.getChildren().add(Ui.button("Скопировать ссылку", () ->
                Ui.copyToClipboard("jdoc:" + document.id())));
        header.getChildren().addAll(breadcrumb, title, summary, chips, actions);
        return header;
    }

    private void scrollToAnchor(TabState state, String anchor) {
        Node node = state.context().anchors().get(anchor);
        if (node == null) {
            return;
        }
        Platform.runLater(() -> {
            double height = state.scroll().getContent().getBoundsInLocal().getHeight();
            double viewport = state.scroll().getViewportBounds().getHeight();
            if (height <= viewport) {
                return;
            }
            double y = node.localToScene(node.getBoundsInLocal()).getMinY()
                    - state.scroll().localToScene(0, 0).getY();
            state.scroll().setVvalue(Math.max(0, Math.min(1, y / (height - viewport))));
        });
    }

    private void refreshInspector(TabState state) {
        inspector.getChildren().clear();
        if (state == null) {
            inspector.getChildren().add(Ui.label("Откройте документ из проводника.",
                    "muted", "small"));
            return;
        }
        Document document = state.document();
        inspector.getChildren().add(Ui.label("Содержание", "overline"));
        List<org.example.interviewlab.jdoc.model.Block.Heading> headings =
                engine.headings(document);
        if (headings.isEmpty()) {
            inspector.getChildren().add(Ui.label("Нет заголовков", "muted", "small"));
        } else {
            for (var heading : headings) {
                Button link = Ui.button(heading.text());
                link.getStyleClass().add("jdoc-toc-link");
                link.setMaxWidth(Double.MAX_VALUE);
                link.setAlignment(Pos.CENTER_LEFT);
                link.setOnAction(event -> scrollToAnchor(state, heading.anchor()));
                inspector.getChildren().add(link);
            }
        }
        inspector.getChildren().add(Ui.label("Ссылаются сюда", "overline"));
        List<DocumentDescriptor> backlinks = engine.backlinks(document.id());
        if (backlinks.isEmpty()) {
            inspector.getChildren().add(Ui.label("Пока нет обратных ссылок", "muted", "small"));
        } else {
            for (DocumentDescriptor descriptor : backlinks) {
                Button link = Ui.button(descriptor.title());
                link.setMaxWidth(Double.MAX_VALUE);
                link.setAlignment(Pos.CENTER_LEFT);
                link.setOnAction(event -> openReference(DocRef.document(descriptor.id())));
                inspector.getChildren().add(link);
            }
        }
        inspector.getChildren().add(Ui.label("Метаданные", "overline"));
        inspector.getChildren().addAll(
                Ui.label("ID: " + document.id(), "muted", "small"),
                Ui.label("Категория: " + document.category(), "muted", "small"),
                Ui.label("Источник: " + (document.metadata().source().isBlank()
                        ? "user" : document.metadata().source()), "muted", "small"),
                Ui.label("Схема: " + document.schemaVersion(), "muted", "small"));
    }

    private void performSearch() {
        String query = search.getText();
        if (query == null || query.isBlank()) {
            showExplorer();
            return;
        }
        setStatus("Ищу…");
        Task<List<SearchHit>> task = new Task<>() {
            @Override
            protected List<SearchHit> call() {
                return engine.search(query);
            }
        };
        task.setOnSucceeded(event -> showSearchResults(query, task.getValue()));
        task.setOnFailed(event -> setStatus("Ошибка поиска: "
                + (task.getException() == null ? "неизвестно" : task.getException().getMessage())));
        Thread thread = new Thread(task, "jdoc-search");
        thread.setDaemon(true);
        thread.start();
    }

    private void showSearchResults(String query, List<SearchHit> hits) {
        ListView<SearchHit> results = new ListView<>();
        results.getItems().setAll(hits);
        results.setCellFactory(view -> new ListCell<>() {
            @Override
            protected void updateItem(SearchHit item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                VBox box = new VBox(2, Ui.label(item.title(), "small"),
                        Ui.label(item.category(), "muted", "small"));
                if (!item.snippet().isBlank()) {
                    Label snippet = Ui.label(item.snippet(), "muted", "small");
                    snippet.setWrapText(true);
                    box.getChildren().add(snippet);
                }
                setGraphic(box);
            }
        });
        results.setOnMouseClicked(event -> {
            SearchHit selected = results.getSelectionModel().getSelectedItem();
            if (selected != null) {
                openReference(DocRef.document(selected.documentId()));
            }
        });
        VBox box = new VBox(6, Ui.label("Результаты: " + query, "overline"), results);
        box.setPadding(new Insets(8));
        StackPane host = new StackPane(box);
        explorer.getChildren().setAll(box);
        VBox.setVgrow(results, Priority.ALWAYS);
        setStatus("Найдено: " + hits.size());
    }

    private void recordHistory(DocRef reference) {
        while (history.size() > historyIndex + 1) {
            history.remove(history.size() - 1);
        }
        history.add(reference.uri());
        historyIndex = history.size() - 1;
    }

    private void back() {
        if (historyIndex <= 0) {
            return;
        }
        historyIndex--;
        navigateHistory(history.get(historyIndex));
    }

    private void forward() {
        if (historyIndex < 0 || historyIndex >= history.size() - 1) {
            return;
        }
        historyIndex++;
        navigateHistory(history.get(historyIndex));
    }

    private void navigateHistory(String uri) {
        historyNavigation = true;
        try {
            openReference(DocRef.parse(uri));
        } finally {
            historyNavigation = false;
        }
    }

    private void openStudio(Document document) {
        JDocStudioView studio = new JDocStudioView(context, engine, document, saved -> {
            engine.refresh();
            buildExplorer();
            if (saved != null) {
                TabState state = states.remove(saved.id());
                if (state != null) {
                    tabs.getTabs().remove(state.tab());
                }
                openReference(DocRef.document(saved.id()));
            }
        });
        Tab tab = new Tab(document == null ? "Новый документ" : "Редактор: " + document.title());
        tab.setClosable(true);
        tab.setContent(studio.build());
        tabs.getTabs().add(tab);
        tabs.getSelectionModel().select(tab);
        tab.setOnClosed(event -> inspectorFor(tabs.getSelectionModel().getSelectedItem()));
    }

    private void inspectorFor(Tab tab) {
        if (tab == null || !(tab.getUserData() instanceof String id)) {
            refreshInspector(null);
            return;
        }
        TabState state = states.get(id);
        refreshInspector(state);
    }

    private void setStatus(String message) {
        status.setText(message == null ? "" : message);
    }

    private record ExplorerEntry(String label, String id, String category) {
    }

    private record TabState(Document document, Tab tab, ScrollPane scroll,
                            JDocRenderContext context) {
    }
}
