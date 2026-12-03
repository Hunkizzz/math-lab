package org.example.interviewlab.systemdesign;

import com.fasterxml.jackson.databind.ObjectMapper;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.embed.swing.SwingFXUtils;
import javafx.geometry.Insets;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.image.WritableImage;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.KeyCode;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.CubicCurve;
import javafx.scene.shape.Polygon;
import javafx.scene.transform.Scale;
import javafx.stage.FileChooser;
import org.example.interviewlab.AppContext;
import org.example.interviewlab.content.SystemDesignTask;
import org.example.interviewlab.navigation.Navigator;
import org.example.interviewlab.ui.Dialogs;
import org.example.interviewlab.ui.Ui;

import javax.imageio.ImageIO;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;

/**
 * Local architecture diagram editor: palette, drag & drop, editable inspector, curved connections,
 * labels, auto-layout, JSON import/export and persistence in the learner's progress file.
 */
public final class ArchitectureStudio {

    private static final Map<String, String> TYPES = new LinkedHashMap<>();
    private static final Map<String, List<String>> GROUPS = new LinkedHashMap<>();
    private static final double NODE_WIDTH = 172;
    private static final double NODE_HEIGHT = 68;
    private static final double GRID_STEP = 26;
    private static final double CANVAS_WIDTH = 1040;
    private static final double CANVAS_HEIGHT = 640;

    static {
        TYPES.put("Client", "#4cc2ff");
        TYPES.put("Gateway", "#b18cff");
        TYPES.put("Service", "#4ad08a");
        TYPES.put("Database", "#f0b429");
        TYPES.put("Cache", "#ff9f43");
        TYPES.put("Broker", "#ff6b6b");
        TYPES.put("Worker", "#8e9bb3");
        TYPES.put("External", "#7d8798");
        TYPES.put("Monitoring", "#00c2a8");

        GROUPS.put("Клиенты", List.of("Client"));
        GROUPS.put("Инфраструктура", List.of("Gateway", "External", "Monitoring"));
        GROUPS.put("Сервисы", List.of("Service", "Worker"));
        GROUPS.put("Данные", List.of("Database", "Cache", "Broker"));
    }

    private final AppContext context;
    private final Navigator navigator;
    private final SystemDesignTask task;
    private final String designId;
    private final ObjectMapper mapper = new ObjectMapper();
    private final Pane canvasPane = new Pane();
    private final Group canvasGroup = new Group();
    private final Pane edgeLayer = new Pane();
    private final Canvas grid = new Canvas(CANVAS_WIDTH, CANVAS_HEIGHT);
    private final Label status = new Label();
    private final Label zoomLabel = new Label("70%");
    private final ToggleButton connectMode = new ToggleButton("Связать");
    private final CheckBox snapToGrid = new CheckBox("Сетка");
    private final CheckBox snapEnabled = new CheckBox("Привязка");
    private final VBox inspectorBody = new VBox(8);
    private final Map<String, VBox> nodeViews = new LinkedHashMap<>();
    private final Deque<Diagram> undoStack = new ArrayDeque<>();
    private final Deque<Diagram> redoStack = new ArrayDeque<>();
    private final Label emptyHint = Ui.label("Перетащите компонент из палитры или выберите готовый шаблон",
            "muted");
    private Diagram diagram = Diagram.empty();
    private ScrollPane canvasScroll;
    private ScrollPane paletteScroll;
    private ScrollPane inspectorScroll;
    private double zoom = 0.7;
    private boolean initialFitApplied;

    private String selectedNodeId;
    private String connectSource;
    private Diagram.Edge selectedEdge;
    private int nodeCounter;
    private double lastSceneX;
    private double lastSceneY;
    private boolean dragMoved;

    public ArchitectureStudio(AppContext context, Navigator navigator, SystemDesignTask task) {
        this.context = context;
        this.navigator = navigator;
        this.task = task;
        this.designId = task == null ? "studio" : task.id();
    }

    private static Point2D center(Diagram.Node node) {
        return new Point2D(node.x() + NODE_WIDTH / 2, node.y() + NODE_HEIGHT / 2);
    }

    // ------------------------------------------------------------------ chrome

    private static Point2D boundary(Diagram.Node node, Point2D toward) {
        double cx = node.x() + NODE_WIDTH / 2;
        double cy = node.y() + NODE_HEIGHT / 2;
        double dx = toward.getX() - cx;
        double dy = toward.getY() - cy;
        if (Math.abs(dx) < 0.001 && Math.abs(dy) < 0.001) {
            return new Point2D(cx, cy - NODE_HEIGHT / 2);
        }
        double scale = 1.0 / Math.max(Math.abs(dx) / (NODE_WIDTH / 2), Math.abs(dy) / (NODE_HEIGHT / 2));
        scale = Math.min(1.0, scale);
        return new Point2D(cx + dx * scale, cy + dy * scale);
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    public Node build() {
        loadDiagram();
        drawGrid();

        canvasPane.setPrefSize(CANVAS_WIDTH, CANVAS_HEIGHT);
        canvasPane.setMinSize(CANVAS_WIDTH, CANVAS_HEIGHT);
        canvasPane.getStyleClass().add("viz-scene");
        canvasPane.setFocusTraversable(true);
        canvasPane.getChildren().addAll(grid, edgeLayer);

        canvasPane.setOnMouseClicked(event -> {
            canvasPane.requestFocus();
            if (event.getTarget() == canvasPane || event.getTarget() == grid) {
                clearSelection();
            }
        });
        edgeLayer.setOnMouseClicked(event -> {
            if (event.getTarget() == edgeLayer) {
                clearSelection();
            }
        });
        canvasPane.setOnDragOver(event -> {
            if (event.getDragboard().hasString()
                    && TYPES.containsKey(event.getDragboard().getString())) {
                event.acceptTransferModes(TransferMode.COPY);
            }
            event.consume();
        });
        canvasPane.setOnDragDropped(event -> {
            String type = event.getDragboard().hasString() ? event.getDragboard().getString() : null;
            if (type != null && TYPES.containsKey(type)) {
                addNodeAt(type, event.getX() - NODE_WIDTH / 2, event.getY() - NODE_HEIGHT / 2);
                event.setDropCompleted(true);
            }
            event.consume();
        });
        canvasPane.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.DELETE) {
                deleteSelection();
            } else if (event.getCode() == KeyCode.F2 && selectedNodeId != null) {
                promptRename(selectedNodeId);
            } else if (event.isControlDown() && event.getCode() == KeyCode.S) {
                save();
            }
            event.consume();
        });

        renderNodes();
        renderEdges();
        refreshInspector();

        BorderPane root = new BorderPane();
        root.setTop(header());
        canvasGroup.getChildren().setAll(canvasPane);
        applyZoom(zoom);
        canvasScroll = new ScrollPane(canvasGroup);
        canvasScroll.setId("studio-canvas-scroll");
        canvasScroll.setPannable(true);
        canvasScroll.setFitToWidth(false);
        canvasScroll.setFitToHeight(false);
        canvasScroll.setMinWidth(0);
        canvasScroll.setPrefWidth(380);
        canvasScroll.setMinHeight(0);
        canvasScroll.viewportBoundsProperty().addListener((observable, oldBounds, bounds) -> {
            if (!initialFitApplied && bounds.getWidth() > 50 && bounds.getHeight() > 50) {
                initialFitApplied = true;
                fitToViewport();
            }
        });
        root.setLeft(palette());
        root.setCenter(canvasScroll);
        root.setRight(inspector());
        root.setBottom(statusBar());
        root.setId("architecture-studio");
        root.setMinWidth(0);
        Platform.runLater(() -> {
            if (paletteScroll != null) {
                paletteScroll.setVvalue(0);
            }
            if (inspectorScroll != null) {
                inspectorScroll.setVvalue(0);
            }
        });
        return root;
    }

    private Node header() {
        Label title = Ui.label(task == null ? "Architecture Studio" : task.title(), "h1");
        Label subtitle = Ui.label("Соберите диаграмму: перетаскивайте компоненты из палитры, "
                        + "меняйте названия и типы в инспекторе, подписывайте связи. Всё сохраняется локально.",
                "muted");
        subtitle.setWrapText(true);
        FlowPane files = new FlowPane(8, 6,
                Ui.primary("Сохранить", this::save),
                Ui.button("Загрузить", () -> {
                    remember();
                    loadDiagram();
                    afterDiagramChange();
                }),
                Ui.button("Экспорт JSON", this::exportJson),
                Ui.button("Импорт JSON", this::importJson),
                Ui.button("Экспорт PNG", this::exportPng),
                Ui.button("Показать JSON", this::showJson));
        files.setAlignment(Pos.CENTER_LEFT);
        files.setPrefWrapLength(820);

        MenuButton templates = new MenuButton("Шаблоны");
        MenuItem ecommerce = new MenuItem("E-commerce");
        ecommerce.setOnAction(event -> loadTemplate(ecommerceTemplate(), "E-commerce"));
        MenuItem shortener = new MenuItem("URL shortener");
        shortener.setOnAction(event -> loadTemplate(urlShortenerTemplate(), "URL shortener"));
        templates.getItems().addAll(ecommerce, shortener);
        templates.setFocusTraversable(false);
        zoomLabel.getStyleClass().add("mono");
        zoomLabel.setMinWidth(44);

        FlowPane tools = new FlowPane(8, 6,
                Ui.button("↶ Отменить", this::undo),
                Ui.button("↷ Вернуть", this::redo),
                templates,
                Ui.button("−", () -> applyZoom(zoom - 0.1)),
                zoomLabel,
                Ui.button("+", () -> applyZoom(zoom + 0.1)),
                Ui.button("Fit", this::fitToViewport),
                Ui.button("Упорядочить", this::autoLayout),
                snapToGrid,
                snapEnabled,
                Ui.button("Очистить", () -> {
                    if (Dialogs.confirm("Очистить схему?", "Все компоненты и связи будут удалены.")) {
                        remember();
                        diagram = Diagram.empty();
                        selectedNodeId = null;
                        selectedEdge = null;
                        afterDiagramChange();
                        status("Схема очищена");
                    }
                }),
                Ui.ghost("К заданию →",
                        () -> navigator.navigate(task == null ? "system-design" : "design/" + task.id())));
        tools.setAlignment(Pos.CENTER_LEFT);
        tools.setPrefWrapLength(820);

        VBox box = new VBox(6, title, subtitle, files, tools);
        box.setPadding(new Insets(16, 18, 8, 18));
        return box;
    }

    private Node palette() {
        VBox box = new VBox(6);
        box.setPadding(new Insets(8, 10, 8, 14));
        box.setPrefWidth(205);
        box.getChildren().add(Ui.label("Компоненты", "h3"));
        for (var group : GROUPS.entrySet()) {
            Label heading = Ui.label(group.getKey().toUpperCase(), "sidebar-section-label");
            box.getChildren().add(heading);
            for (String type : group.getValue()) {
                Button button = Ui.button("+ " + type);
                button.setMaxWidth(Double.MAX_VALUE);
                button.setAlignment(Pos.CENTER_LEFT);
                button.setTextFill(Color.web(TYPES.get(type)));
                button.setGraphic(ArchitectureIcons.icon(type, TYPES.get(type), 18));
                button.setContentDisplay(ContentDisplay.LEFT);
                button.setGraphicTextGap(8);
                button.setFocusTraversable(false);
                button.setOnAction(event -> addNode(type));
                button.setOnDragDetected(event -> {
                    Dragboard board = button.startDragAndDrop(TransferMode.COPY);
                    ClipboardContent content = new ClipboardContent();
                    content.putString(type);
                    board.setContent(content);
                    event.consume();
                });
                box.getChildren().add(button);
            }
        }

        connectMode.setOnAction(event -> {
            connectSource = null;
            status(connectMode.isSelected()
                    ? "Режим связи: выберите первый компонент" : "Режим связи выключен");
        });
        snapToGrid.setSelected(true);
        snapToGrid.setId("studio-grid-toggle");
        snapToGrid.getStyleClass().add("small");
        grid.setId("studio-grid");
        grid.setVisible(true);
        snapToGrid.selectedProperty().addListener((observable, oldValue, visible) -> {
            grid.setVisible(visible);
            status(visible ? "Сетка включена" : "Сетка выключена");
        });
        snapEnabled.setSelected(true);
        snapEnabled.setId("studio-snap-toggle");
        snapEnabled.getStyleClass().add("small");
        Button delete = Ui.button("Удалить выбранное", this::deleteSelection);
        box.getChildren().addAll(Ui.divider(), connectMode, snapToGrid, snapEnabled, delete,
                Ui.label("Перетащите компонент на холст или нажмите «+». Связь: включите режим "
                        + "и щёлкните два компонента. Двойной клик — переименовать.", "muted", "small"));
        ScrollPane scroll = new ScrollPane(box);
        scroll.setId("studio-palette");
        scroll.setPrefWidth(230);
        scroll.setMinWidth(200);
        scroll.setFitToWidth(true);
        paletteScroll = scroll;
        return scroll;
    }

    private Node inspector() {
        VBox card = new VBox(10, Ui.label("Инспектор", "h3"), inspectorBody);
        card.setPadding(new Insets(10));
        card.setMaxWidth(Double.MAX_VALUE);
        ScrollPane scroll = new ScrollPane(card);
        scroll.setId("studio-inspector");
        scroll.setFitToWidth(true);
        scroll.setPrefWidth(245);
        scroll.setMinWidth(215);
        scroll.getStyleClass().add("transparent-scroll");
        inspectorScroll = scroll;
        return scroll;
    }

    private Node statusBar() {
        status.getStyleClass().addAll("muted", "small");
        HBox bar = new HBox(status);
        bar.setPadding(new Insets(4, 18, 8, 18));
        return bar;
    }

    private void status(String text) {
        status.setText(text + " · узлов: " + diagram.nodes().size()
                + " · связей: " + diagram.edges().size());
    }

    // ------------------------------------------------------------------ nodes

    private void applyZoom(double value) {
        zoom = clamp(value, 0.4, 1.6);
        // Scale from the top-left corner; setScaleX/Y pivot around the centre and would shift
        // the diagram inside the ScrollPane.
        canvasPane.getTransforms().setAll(new Scale(zoom, zoom, 0, 0));
        zoomLabel.setText(Math.round(zoom * 100) + "%");
    }

    private void fitToViewport() {
        if (canvasScroll == null) {
            return;
        }
        double width = canvasScroll.getViewportBounds().getWidth();
        double height = canvasScroll.getViewportBounds().getHeight();
        if (width < 50 || height < 50) {
            applyZoom(0.7);
            return;
        }
        double fit = Math.min((width - 24) / CANVAS_WIDTH, (height - 24) / CANVAS_HEIGHT);
        applyZoom(Math.min(1.0, fit));
    }

    private void drawGrid() {
        GraphicsContext gc = grid.getGraphicsContext2D();
        gc.setFill(Color.web("#0f141b"));
        gc.fillRect(0, 0, grid.getWidth(), grid.getHeight());
        gc.setStroke(Color.web("#1b2430"));
        gc.setLineWidth(1);
        for (int x = 0; x < grid.getWidth(); x += GRID_STEP) {
            gc.strokeLine(x, 0, x, grid.getHeight());
        }
        for (int y = 0; y < grid.getHeight(); y += GRID_STEP) {
            gc.strokeLine(0, y, grid.getWidth(), y);
        }
    }

    private void addNode(String type) {
        double x = 60 + (nodeCounter % 5) * 190;
        double y = 60 + (nodeCounter / 5) * 120;
        addNodeAt(type, x, y);
    }

    private void addNodeAt(String type, double x, double y) {
        remember();
        nodeCounter++;
        String id = "n" + System.nanoTime();
        double snappedX = snap(x);
        double snappedY = snap(y);
        String label = type + " " + nodeCounter;
        diagram = diagram.withNode(new Diagram.Node(id, type, label,
                clamp(snappedX, 0, canvasPane.getWidth() - NODE_WIDTH),
                clamp(snappedY, 0, canvasPane.getHeight() - NODE_HEIGHT)));
        afterDiagramChange();
        selectedNodeId = id;
        selectedEdge = null;
        refreshNodeStyles();
        refreshInspector();
        status("Добавлен " + type + " — переименуйте его в инспекторе");
    }

    private void renderNodes() {
        canvasPane.getChildren().removeIf(node -> node instanceof VBox && node.getUserData() != null);
        nodeViews.clear();
        for (Diagram.Node model : diagram.nodes()) {
            VBox view = nodeView(model);
            nodeViews.put(model.id(), view);
            canvasPane.getChildren().add(view);
        }
    }

    private VBox nodeView(Diagram.Node model) {
        VBox box = new VBox(3);
        box.setUserData(model.id());
        box.setPrefSize(NODE_WIDTH, NODE_HEIGHT);
        box.setLayoutX(model.x());
        box.setLayoutY(model.y());
        box.setPadding(new Insets(7, 9, 7, 9));
        applyNodeStyle(box, model);

        String color = TYPES.getOrDefault(model.type(), "#4cc2ff");
        javafx.scene.Node icon = ArchitectureIcons.icon(model.type(), color, 22);
        Label type = Ui.label(model.type().toUpperCase(), "muted", "small");
        type.setStyle("-fx-text-fill: " + color + "; -fx-font-size: 9.5px;");
        Label label = Ui.label(model.label(), "card-title");
        label.setWrapText(true);
        VBox texts = new VBox(1, type, label);
        HBox.setHgrow(texts, javafx.scene.layout.Priority.ALWAYS);
        HBox content = new HBox(9, icon, texts);
        content.setAlignment(Pos.CENTER_LEFT);
        box.getChildren().add(content);
        box.setCursor(Cursor.OPEN_HAND);

        ContextMenu menu = new ContextMenu();
        MenuItem rename = new MenuItem("Переименовать");
        rename.setOnAction(event -> promptRename(model.id()));
        MenuItem duplicate = new MenuItem("Дублировать");
        duplicate.setOnAction(event -> duplicateNode(model.id()));
        MenuItem delete = new MenuItem("Удалить");
        delete.setOnAction(event -> {
            selectedNodeId = model.id();
            selectedEdge = null;
            deleteSelection();
        });
        menu.getItems().addAll(rename, duplicate, delete);
        box.setOnContextMenuRequested(event -> menu.show(box, event.getScreenX(), event.getScreenY()));

        box.setOnMousePressed(event -> {
            selectedNodeId = model.id();
            selectedEdge = null;
            refreshNodeStyles();
            renderEdges();
            refreshInspector();
            box.toFront();
            if (connectMode.isSelected()) {
                handleConnect(model);
                event.consume();
                return;
            }
            lastSceneX = event.getSceneX();
            lastSceneY = event.getSceneY();
            dragMoved = false;
            box.setCursor(Cursor.CLOSED_HAND);
            status("Перетащите «" + model.label() + "» — связи обновятся автоматически");
            event.consume();
        });
        box.setOnMouseDragged(event -> {
            if (connectMode.isSelected()) {
                event.consume();
                return;
            }
            double dx = (event.getSceneX() - lastSceneX) / zoom;
            double dy = (event.getSceneY() - lastSceneY) / zoom;
            lastSceneX = event.getSceneX();
            lastSceneY = event.getSceneY();
            if (!dragMoved) {
                // Record one undo entry per drag, not per mouse event.
                remember();
                dragMoved = true;
            }
            // Do not snap on every pixel: with a 26 px grid that made the node stick.
            double x = clamp(box.getLayoutX() + dx, 0, canvasPane.getWidth() - NODE_WIDTH);
            double y = clamp(box.getLayoutY() + dy, 0, canvasPane.getHeight() - NODE_HEIGHT);
            diagram = diagram.moveNode(model.id(), x, y);
            box.setLayoutX(x);
            box.setLayoutY(y);
            renderEdges();
            event.consume();
        });
        box.setOnMouseReleased(event -> {
            box.setCursor(Cursor.OPEN_HAND);
            if (!connectMode.isSelected()) {
                if (dragMoved) {
                    double x = clamp(snap(box.getLayoutX()), 0, canvasPane.getWidth() - NODE_WIDTH);
                    double y = clamp(snap(box.getLayoutY()), 0, canvasPane.getHeight() - NODE_HEIGHT);
                    diagram = diagram.moveNode(model.id(), x, y);
                    box.setLayoutX(x);
                    box.setLayoutY(y);
                    renderEdges();
                    status("Позиция «" + model.label() + "»: (" + Math.round(x) + ", " + Math.round(y) + ")");
                }
                refreshInspector();
            }
        });
        box.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                promptRename(model.id());
            }
            event.consume();
        });
        return box;
    }

    private void applyNodeStyle(VBox box, Diagram.Node model) {
        String color = TYPES.getOrDefault(model.type(), "#4cc2ff");
        boolean selected = model.id().equals(selectedNodeId);
        box.setStyle("-fx-background-color: #161b23; -fx-background-radius: 10; "
                + "-fx-border-color: " + (selected ? "#ffffff" : color)
                + "; -fx-border-width: " + (selected ? 2 : 1.4)
                + "; -fx-border-radius: 10; -fx-effect: dropshadow(gaussian, #00000055, 8, 0, 0, 2);");
    }

    private void refreshNodeStyles() {
        nodeViews.forEach((id, view) -> {
            Diagram.Node model = diagram.node(id);
            if (model != null) {
                applyNodeStyle(view, model);
            }
        });
    }

    private void handleConnect(Diagram.Node target) {
        if (connectSource == null) {
            connectSource = target.id();
            status("Источник: " + target.label() + " — теперь щёлкните целевой компонент");
            return;
        }
        if (connectSource.equals(target.id())) {
            status("Нельзя связать компонент с самим собой");
            return;
        }
        TextInputDialog dialog = new TextInputDialog("HTTP");
        dialog.setTitle("Подпись связи");
        dialog.setHeaderText("Что передаётся по связи?");
        dialog.setContentText("label:");
        dialog.showAndWait().ifPresent(labelText -> {
            Diagram.Node source = diagram.node(connectSource);
            remember();
            Diagram.Edge edge = new Diagram.Edge(connectSource, target.id(),
                    labelText == null || labelText.isBlank() ? "" : labelText.strip());
            diagram = diagram.withEdge(edge);
            selectedEdge = edge;
            selectedNodeId = null;
            renderEdges();
            refreshInspector();
            status("Связь " + (source == null ? "?" : source.label()) + " → " + target.label() + " создана");
        });
        connectSource = null;
        connectMode.setSelected(false);
        renderEdges();
    }

    private void promptRename(String id) {
        Diagram.Node node = diagram.node(id);
        if (node == null) {
            return;
        }
        TextInputDialog dialog = new TextInputDialog(node.label());
        dialog.setTitle("Переименовать компонент");
        dialog.setHeaderText("Название компонента");
        dialog.setContentText("Имя:");
        dialog.showAndWait().ifPresent(name -> renameNode(id, name));
    }

    // ------------------------------------------------------------------ edges

    private void renameNode(String id, String name) {
        if (name == null || name.isBlank()) {
            return;
        }
        remember();
        diagram = diagram.renameNode(id, name.strip());
        renderNodes();
        refreshNodeStyles();
        renderEdges();
        refreshInspector();
        status("Компонент переименован: " + name.strip());
    }

    private void changeType(String id, String type) {
        if (type == null) {
            return;
        }
        remember();
        diagram = diagram.withNodeType(id, type);
        renderNodes();
        refreshNodeStyles();
        renderEdges();
        refreshInspector();
        status("Тип изменён на " + type);
    }

    private void duplicateNode(String id) {
        Diagram.Node node = diagram.node(id);
        if (node == null) {
            return;
        }
        remember();
        nodeCounter++;
        String newId = "n" + System.nanoTime();
        Diagram.Node copy = new Diagram.Node(newId, node.type(), node.label() + " copy",
                clamp(node.x() + 40, 0, canvasPane.getWidth() - NODE_WIDTH),
                clamp(node.y() + 40, 0, canvasPane.getHeight() - NODE_HEIGHT));
        diagram = diagram.withNode(copy);
        selectedNodeId = newId;
        selectedEdge = null;
        afterDiagramChange();
        status("Создана копия " + node.label());
    }

    private void renderEdges() {
        edgeLayer.getChildren().clear();
        edgeLayer.setPickOnBounds(false);
        for (Diagram.Edge edge : diagram.edges()) {
            Diagram.Node from = diagram.node(edge.from());
            Diagram.Node to = diagram.node(edge.to());
            if (from == null || to == null) {
                continue;
            }
            Point2D start = boundary(from, center(to));
            Point2D end = boundary(to, center(from));
            double dx = end.getX() - start.getX();
            double dy = end.getY() - start.getY();
            double length = Math.max(1, Math.hypot(dx, dy));
            double nx = -dy / length;
            double ny = dx / length;
            double direction = from.id().compareTo(to.id()) <= 0 ? 1 : -1;
            double bend = Math.min(70, Math.max(26, length * 0.16)) * direction;
            Point2D control1 = new Point2D(start.getX() + dx * 0.35 + nx * bend,
                    start.getY() + dy * 0.35 + ny * bend);
            Point2D control2 = new Point2D(end.getX() - dx * 0.35 + nx * bend,
                    end.getY() - dy * 0.35 + ny * bend);
            boolean selected = edge.equals(selectedEdge);
            Color color = selected ? Color.web("#4cc2ff") : Color.web("#7f93ad");

            CubicCurve curve = new CubicCurve(start.getX(), start.getY(),
                    control1.getX(), control1.getY(), control2.getX(), control2.getY(),
                    end.getX(), end.getY());
            curve.setFill(Color.TRANSPARENT);
            curve.setStroke(color);
            curve.setStrokeWidth(selected ? 3.0 : 2.0);
            curve.setOnMouseClicked(event -> {
                selectEdge(edge);
                event.consume();
            });
            edgeLayer.getChildren().add(curve);

            CubicCurve hit = new CubicCurve(start.getX(), start.getY(),
                    control1.getX(), control1.getY(), control2.getX(), control2.getY(),
                    end.getX(), end.getY());
            hit.setFill(Color.TRANSPARENT);
            hit.setStroke(Color.web("#000000", 0.01));
            hit.setStrokeWidth(16);
            hit.setOnMouseClicked(event -> {
                selectEdge(edge);
                event.consume();
            });
            edgeLayer.getChildren().add(hit);

            Point2D tangent = new Point2D(end.getX() - control2.getX(), end.getY() - control2.getY());
            double tangentLength = Math.max(1, tangent.magnitude());
            double tx = tangent.getX() / tangentLength;
            double ty = tangent.getY() / tangentLength;
            double baseX = end.getX() - tx * 13;
            double baseY = end.getY() - ty * 13;
            Polygon head = new Polygon(
                    end.getX(), end.getY(),
                    baseX - ty * 5, baseY + tx * 5,
                    baseX + ty * 5, baseY - tx * 5);
            head.setFill(color);
            head.setOnMouseClicked(event -> {
                selectEdge(edge);
                event.consume();
            });
            edgeLayer.getChildren().add(head);

            if (edge.label() != null && !edge.label().isBlank()) {
                double mx = 0.125 * start.getX() + 0.375 * control1.getX()
                        + 0.375 * control2.getX() + 0.125 * end.getX();
                double my = 0.125 * start.getY() + 0.375 * control1.getY()
                        + 0.375 * control2.getY() + 0.125 * end.getY();
                Label label = new Label(edge.label());
                label.getStyleClass().add("viz-index");
                label.setStyle("-fx-background-color: #0f141bee; -fx-background-radius: 5; "
                        + "-fx-padding: 2 6 2 6; -fx-border-color: "
                        + (selected ? "#4cc2ff" : "#2a3542") + "; -fx-border-radius: 5;");
                label.setLayoutX(mx - 18);
                label.setLayoutY(my - 30);
                label.setOnMouseClicked(event -> {
                    selectEdge(edge);
                    event.consume();
                });
                edgeLayer.getChildren().add(label);
            }
        }
    }

    private void selectEdge(Diagram.Edge edge) {
        selectedEdge = edge;
        selectedNodeId = null;
        refreshNodeStyles();
        refreshInspector();
        renderEdges();
        status("Выбрана связь " + labelOf(edge.from()) + " → " + labelOf(edge.to()));
    }

    private String labelOf(String id) {
        Diagram.Node node = diagram.node(id);
        return node == null ? id : node.label();
    }

    private void updateEdgeLabel(Diagram.Edge edge, String label) {
        remember();
        diagram = diagram.withEdgeLabel(edge, label == null ? "" : label.strip());
        selectedEdge = new Diagram.Edge(edge.from(), edge.to(), label == null ? "" : label.strip());
        renderEdges();
        refreshInspector();
        status("Подпись связи обновлена");
    }

    // ------------------------------------------------------------------ inspector

    private void deleteEdge(Diagram.Edge edge) {
        remember();
        diagram = diagram.withoutEdge(edge);
        selectedEdge = null;
        renderEdges();
        refreshInspector();
        status("Связь удалена");
    }

    private void refreshInspector() {
        inspectorBody.getChildren().clear();
        if (selectedNodeId != null) {
            Diagram.Node node = diagram.node(selectedNodeId);
            if (node != null) {
                inspectorBody.getChildren().addAll(nodeInspector(node));
                return;
            }
        }
        if (selectedEdge != null) {
            inspectorBody.getChildren().addAll(edgeInspector(selectedEdge));
            return;
        }
        inspectorBody.getChildren().addAll(
                Ui.label("Ничего не выбрано", "card-title"),
                Ui.label("Щёлкните компонент или связь. У компонента можно изменить имя, тип, "
                        + "позицию и продублировать его; у связи — подпись.", "muted", "small"),
                Ui.label("Компонентов: " + diagram.nodes().size()
                        + ", связей: " + diagram.edges().size(), "small"));
    }

    private List<Node> nodeInspector(Diagram.Node node) {
        Label title = Ui.label(node.label(), "card-title");
        title.setWrapText(true);
        TextField name = new TextField(node.label());
        name.setPromptText("Название компонента");
        name.setOnAction(event -> renameNode(node.id(), name.getText()));
        Button rename = Ui.primary("Переименовать", () -> renameNode(node.id(), name.getText()));
        rename.setMaxWidth(Double.MAX_VALUE);

        ComboBox<String> type = new ComboBox<>(FXCollections.observableArrayList(TYPES.keySet()));
        type.setValue(node.type());
        type.setMaxWidth(Double.MAX_VALUE);
        type.setOnAction(event -> changeType(node.id(), type.getValue()));

        Button duplicate = Ui.button("Дублировать", () -> duplicateNode(node.id()));
        Button delete = Ui.button("Удалить компонент", () -> {
            selectedNodeId = node.id();
            deleteSelection();
        });
        return List.of(
                Ui.label("КОМПОНЕНТ", "sidebar-section-label"),
                title,
                Ui.label("Имя", "h3"), name, rename,
                Ui.label("Тип", "h3"), type,
                Ui.label("Позиция: x=" + Math.round(node.x()) + ", y=" + Math.round(node.y()), "muted", "small"),
                new HBox(8, duplicate, delete),
                Ui.label("Двойной клик по компоненту тоже открывает переименование.", "muted", "small"));
    }

    private List<Node> edgeInspector(Diagram.Edge edge) {
        TextField label = new TextField(edge.label());
        label.setPromptText("Например: HTTP, gRPC, events");
        label.setOnAction(event -> updateEdgeLabel(edge, label.getText()));
        Button apply = Ui.primary("Сохранить подпись", () -> updateEdgeLabel(edge, label.getText()));
        apply.setMaxWidth(Double.MAX_VALUE);
        Button delete = Ui.button("Удалить связь", () -> deleteEdge(edge));
        return List.of(
                Ui.label("СВЯЗЬ", "sidebar-section-label"),
                Ui.label(labelOf(edge.from()) + " → " + labelOf(edge.to()), "card-title"),
                Ui.label("Подпись", "h3"), label, apply, delete,
                Ui.label("Щёлкните по другой связи или компоненту, чтобы переключить выбор.",
                        "muted", "small"));
    }

    private void deleteSelection() {
        if (selectedEdge != null) {
            deleteEdge(selectedEdge);
        } else if (selectedNodeId != null) {
            remember();
            diagram = diagram.withoutNode(selectedNodeId);
            selectedNodeId = null;
            afterDiagramChange();
            status("Компонент удалён");
        } else {
            status("Сначала выберите компонент или связь");
        }
    }

    private void clearSelection() {
        selectedNodeId = null;
        selectedEdge = null;
        connectSource = null;
        refreshNodeStyles();
        renderEdges();
        refreshInspector();
        status("Выбор снят");
    }

    private void afterDiagramChange() {
        renderNodes();
        renderEdges();
        refreshInspector();
    }

    private void remember() {
        undoStack.push(diagram);
        while (undoStack.size() > 60) {
            undoStack.removeLast();
        }
        redoStack.clear();
    }

    private void undo() {
        if (undoStack.isEmpty()) {
            status("Отменять нечего");
            return;
        }
        redoStack.push(diagram);
        diagram = undoStack.pop();
        selectedNodeId = null;
        selectedEdge = null;
        afterDiagramChange();
        status("Действие отменено");
    }

    // ------------------------------------------------------------------ layout, files

    private void redo() {
        if (redoStack.isEmpty()) {
            status("Возвращать нечего");
            return;
        }
        undoStack.push(diagram);
        diagram = redoStack.pop();
        selectedNodeId = null;
        selectedEdge = null;
        afterDiagramChange();
        status("Действие возвращено");
    }

    private void autoLayout() {
        remember();
        int columns = 4;
        int index = 0;
        for (Diagram.Node node : diagram.nodes()) {
            double x = 50 + (index % columns) * 230;
            double y = 50 + (index / columns) * 130;
            diagram = diagram.moveNode(node.id(), x, y);
            index++;
        }
        renderNodes();
        renderEdges();
        refreshInspector();
        status("Компоненты упорядочены сеткой " + columns + "×N");
    }

    private double snap(double value) {
        return snapEnabled != null && snapEnabled.isSelected()
                ? Math.round(value / GRID_STEP) * GRID_STEP : value;
    }

    private void loadTemplate(Diagram template, String name) {
        remember();
        diagram = template;
        selectedNodeId = null;
        selectedEdge = null;
        nodeCounter = Math.max(nodeCounter, template.nodes().size());
        afterDiagramChange();
        status("Загружен шаблон: " + name);
    }

    private Diagram ecommerceTemplate() {
        List<Diagram.Node> nodes = List.of(
                new Diagram.Node("t-client", "Client", "Web / Mobile", 30, 260),
                new Diagram.Node("t-gateway", "Gateway", "API Gateway", 240, 260),
                new Diagram.Node("t-order", "Service", "Order Service", 460, 150),
                new Diagram.Node("t-payment", "Service", "Payment Service", 460, 330),
                new Diagram.Node("t-postgres", "Database", "PostgreSQL", 700, 50),
                new Diagram.Node("t-redis", "Cache", "Redis", 700, 170),
                new Diagram.Node("t-kafka", "Broker", "Kafka", 700, 290),
                new Diagram.Node("t-worker", "Worker", "Notification Worker", 860, 330),
                new Diagram.Node("t-monitoring", "Monitoring", "Prometheus / Grafana", 860, 150));
        List<Diagram.Edge> edges = List.of(
                new Diagram.Edge("t-client", "t-gateway", "HTTPS"),
                new Diagram.Edge("t-gateway", "t-order", "HTTP"),
                new Diagram.Edge("t-order", "t-payment", "gRPC"),
                new Diagram.Edge("t-order", "t-postgres", "SQL"),
                new Diagram.Edge("t-order", "t-redis", "cache"),
                new Diagram.Edge("t-order", "t-kafka", "events"),
                new Diagram.Edge("t-kafka", "t-worker", "consume"),
                new Diagram.Edge("t-order", "t-monitoring", "metrics"),
                new Diagram.Edge("t-payment", "t-monitoring", "metrics"));
        return new Diagram(nodes, edges);
    }

    private Diagram urlShortenerTemplate() {
        List<Diagram.Node> nodes = List.of(
                new Diagram.Node("u-client", "Client", "Browser", 30, 260),
                new Diagram.Node("u-gateway", "Gateway", "API Gateway", 240, 260),
                new Diagram.Node("u-service", "Service", "Shortener Service", 460, 260),
                new Diagram.Node("u-postgres", "Database", "PostgreSQL", 700, 140),
                new Diagram.Node("u-redis", "Cache", "Redis", 700, 300),
                new Diagram.Node("u-kafka", "Broker", "Kafka", 700, 30),
                new Diagram.Node("u-analytics", "Worker", "Analytics Worker", 880, 120));
        List<Diagram.Edge> edges = List.of(
                new Diagram.Edge("u-client", "u-gateway", "HTTPS"),
                new Diagram.Edge("u-gateway", "u-service", "HTTP"),
                new Diagram.Edge("u-service", "u-postgres", "SQL"),
                new Diagram.Edge("u-service", "u-redis", "cache"),
                new Diagram.Edge("u-service", "u-kafka", "click events"),
                new Diagram.Edge("u-kafka", "u-analytics", "consume"));
        return new Diagram(nodes, edges);
    }

    private void exportPng() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Экспорт схемы в PNG");
        chooser.setInitialFileName(designId + "-architecture.png");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PNG", "*.png"));
        File file = chooser.showSaveDialog(window());
        if (file == null) {
            return;
        }
        String previousNode = selectedNodeId;
        Diagram.Edge previousEdge = selectedEdge;
        boolean gridWasVisible = grid.isVisible();
        try {
            selectedNodeId = null;
            selectedEdge = null;
            grid.setVisible(false);
            refreshNodeStyles();
            renderEdges();
            SnapshotParameters parameters = new SnapshotParameters();
            parameters.setFill(Color.web("#0f141b"));
            parameters.setTransform(new Scale(2, 2));
            WritableImage image = canvasPane.snapshot(parameters, null);
            ImageIO.write(SwingFXUtils.fromFXImage(image, null), "png", file);
            status("PNG сохранён: " + file.getName());
        } catch (Exception e) {
            Dialogs.error("Не удалось экспортировать PNG", e.getMessage());
        } finally {
            grid.setVisible(gridWasVisible);
            selectedNodeId = previousNode;
            selectedEdge = previousEdge;
            refreshNodeStyles();
            renderEdges();
            refreshInspector();
        }
    }

    private void showJson() {
        try {
            String json = mapper.writerWithDefaultPrettyPrinter().writeValueAsString(diagram);
            Dialog<Void> dialog = new Dialog<>();
            dialog.setTitle("Диаграмма JSON");
            dialog.getDialogPane().getButtonTypes().add(javafx.scene.control.ButtonType.CLOSE);
            TextArea area = new TextArea(json);
            area.setEditable(false);
            area.setPrefRowCount(22);
            area.setPrefColumnCount(60);
            area.getStyleClass().add("mono");
            dialog.getDialogPane().setContent(area);
            dialog.showAndWait();
        } catch (Exception e) {
            Dialogs.error("Ошибка", e.getMessage());
        }
    }

    private void exportJson() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Экспорт диаграммы");
        chooser.setInitialFileName(designId + "-architecture.json");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON", "*.json"));
        File file = chooser.showSaveDialog(window());
        if (file == null) {
            return;
        }
        try {
            Files.writeString(file.toPath(),
                    mapper.writerWithDefaultPrettyPrinter().writeValueAsString(diagram),
                    StandardCharsets.UTF_8);
            status("Диаграмма экспортирована: " + file.getName());
        } catch (Exception e) {
            Dialogs.error("Не удалось экспортировать", e.getMessage());
        }
    }

    private void importJson() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Импорт диаграммы");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON", "*.json"));
        File file = chooser.showOpenDialog(window());
        if (file == null) {
            return;
        }
        try {
            Diagram loaded = mapper.readValue(Files.readString(file.toPath(), StandardCharsets.UTF_8),
                    Diagram.class);
            remember();
            diagram = loaded;
            selectedNodeId = null;
            selectedEdge = null;
            nodeCounter = Math.max(nodeCounter, loaded.nodes().size());
            afterDiagramChange();
            status("Импортировано компонентов: " + loaded.nodes().size());
        } catch (Exception e) {
            Dialogs.error("Не удалось импортировать", "Ожидался JSON этой студии.\n" + e.getMessage());
        }
    }

    private javafx.stage.Window window() {
        return canvasPane.getScene() == null ? null : canvasPane.getScene().getWindow();
    }

    private void save() {
        try {
            String json = mapper.writeValueAsString(diagram);
            context.progress().saveDesign(designId, json);
            status("Схема сохранена в " + context.progress().store().file().getFileName());
        } catch (Exception e) {
            Dialogs.error("Не удалось сохранить схему", e.getMessage());
        }
    }

    private void loadDiagram() {
        context.progress().savedDesign(designId).ifPresentOrElse(json -> {
            try {
                Diagram loaded = mapper.readValue(json, Diagram.class);
                diagram = loaded;
                nodeCounter = Math.max(nodeCounter, loaded.nodes().size());
                status("Загружена сохранённая схема");
            } catch (Exception e) {
                status("Не удалось прочитать сохранённую схему: " + e.getMessage());
            }
        }, () -> status("Схема пуста — добавьте компоненты из палитры"));
    }
}
