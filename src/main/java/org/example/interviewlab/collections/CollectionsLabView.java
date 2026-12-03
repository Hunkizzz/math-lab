package org.example.interviewlab.collections;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.example.interviewlab.AppContext;
import org.example.interviewlab.navigation.Navigator;
import org.example.interviewlab.ui.Ui;

/**
 * Collections playground: operation costs and a real ArrayList growth model.
 */
public final class CollectionsLabView {

    private final AppContext context;
    private final Navigator navigator;
    private final Label capacityLabel = new Label();
    private final Label sizeLabel = new Label();
    private final VBox growthLog = new VBox(3);
    private int elements;
    private int capacity = 10;

    public CollectionsLabView(AppContext context, Navigator navigator) {
        this.context = context;
        this.navigator = navigator;
    }

    public Node build() {
        VBox page = Ui.page();
        page.getChildren().addAll(header(), costs(), growth(),
                links(), note());
        renderGrowth();
        return Ui.scroll(page);
    }

    private Node header() {
        Label title = Ui.label("Collections Playground", "h1");
        Label subtitle = Ui.label("Стоимость операций и рост ArrayList. Модель роста повторяет "
                + "OpenJDK: newCapacity = oldCapacity + (oldCapacity >> 1).", "muted");
        subtitle.setWrapText(true);
        return new VBox(6, title, subtitle);
    }

    private Node costs() {
        VBox card = Ui.card();
        card.getChildren().add(Ui.label("Стоимость операций", "h2"));
        GridPane grid = new GridPane();
        grid.setHgap(22);
        grid.setVgap(6);
        String[][] rows = {
                {"Коллекция", "add (конец)", "get(i)", "remove(0)", "contains", "iterate"},
                {"ArrayList", "O(1)*", "O(1)", "O(n)", "O(n)", "O(n)"},
                {"LinkedList", "O(1)", "O(n)", "O(1)", "O(n)", "O(n)"},
                {"HashMap", "O(1)*", "O(1)*", "O(1)*", "O(1)*", "O(capacity+n)"},
                {"TreeMap", "O(log n)", "O(log n)", "O(log n)", "O(log n)", "O(n)"},
                {"PriorityQueue", "O(log n)", "—", "—", "O(n)", "O(n)"},
                {"ConcurrentHashMap", "O(1)*", "O(1)*", "O(1)*", "O(1)*", "weakly consistent"},
        };
        for (int r = 0; r < rows.length; r++) {
            for (int c = 0; c < rows[r].length; c++) {
                Label label = Ui.label(rows[r][c], r == 0 ? "card-title" : "small");
                grid.add(label, c, r);
            }
        }
        card.getChildren().addAll(grid,
                Ui.label("* амортизированно; в HashMap при коллизиях возможно O(log n) после treeification. "
                        + "Iterate по HashMap — O(capacity + n), capacity может быть больше size.", "muted", "small"));
        return card;
    }

    private Node growth() {
        VBox card = Ui.card();
        sizeLabel.getStyleClass().add("card-title");
        capacityLabel.getStyleClass().add("muted");
        HBox header = new HBox(10, sizeLabel, capacityLabel);
        header.setAlignment(Pos.CENTER_LEFT);
        HBox actions = new HBox(8,
                Ui.button("+1 элемент", () -> {
                    elements++;
                    if (elements > capacity) {
                        int old = capacity;
                        capacity = capacity + (capacity >> 1);
                        growthLog.getChildren().add(0, Ui.chip("resize: " + old + " → " + capacity
                                + " (копирование " + old + " элементов)", "warn"));
                    }
                    renderGrowth();
                }),
                Ui.button("+10 элементов", () -> {
                    for (int i = 0; i < 10; i++) {
                        elements++;
                        if (elements > capacity) {
                            int old = capacity;
                            capacity = capacity + (capacity >> 1);
                            growthLog.getChildren().add(0, Ui.chip("resize: " + old + " → " + capacity
                                    + " (копирование " + old + " элементов)", "warn"));
                        }
                    }
                    renderGrowth();
                }),
                Ui.button("Сброс", () -> {
                    elements = 0;
                    capacity = 10;
                    growthLog.getChildren().clear();
                    renderGrowth();
                }));
        actions.setAlignment(Pos.CENTER_LEFT);
        card.getChildren().addAll(Ui.label("Рост ArrayList", "h2"), header,
                Ui.progress(Math.min(1, elements / (double) Math.max(1, capacity))), actions,
                Ui.label("Журнал resize (сверху — последний)", "muted", "small"), growthLog);
        return card;
    }

    private void renderGrowth() {
        sizeLabel.setText("size = " + elements);
        capacityLabel.setText("capacity = " + capacity
                + " · следующий resize при " + (capacity + 1) + "-м элементе");
        context.progress().state().counters.put("collections:size", elements);
    }

    private Node links() {
        VBox card = Ui.card();
        card.getChildren().add(Ui.label("Интерактивные визуализаторы", "h2"));
        HBox row = new HBox(8,
                Ui.button("HashMap: хеширование и resize",
                        () -> navigator.navigate("visualizers/hashmap-put")),
                Ui.button("PriorityQueue: sift-up/down",
                        () -> navigator.navigate("visualizers/heap-priority-queue")),
                Ui.button("TreeMap и BST — тема",
                        () -> navigator.navigate("topics/collections-treemap")));
        row.setAlignment(Pos.CENTER_LEFT);
        card.getChildren().add(row);
        return card;
    }

    private Node note() {
        return Ui.label("Учебная модель роста ArrayList; реальные детали (ensureCapacity, "
                        + "MAX_ARRAY_SIZE, копирование через Arrays.copyOf) описаны в теме collections-overview.",
                "muted", "small");
    }
}
