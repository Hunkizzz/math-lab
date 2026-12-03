package org.example.interviewlab.jvm;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.example.interviewlab.algorithms.VisualizerPane;
import org.example.interviewlab.ui.Ui;

/**
 * Java Memory Lab: stack frames, heap objects, string pool, boxing and pass-by-value.
 */
public final class JvmLabView {

    private final org.example.interviewlab.AppContext context;

    public JvmLabView(org.example.interviewlab.AppContext context) {
        this.context = context;
    }

    public Node build() {
        VisualizerPane pane = new VisualizerPane("jvm-memory", context);

        Label title = Ui.label("Java Memory Lab", "h1");
        Label subtitle = Ui.label("Разберите, что лежит в стеке, что в heap и где живут литералы. "
                + "Схема концептуальная; результаты == и equals вычисляются реальным runtime.", "muted");
        subtitle.setWrapText(true);

        HBox scenarios = new HBox(8,
                scenario("Aliasing", pane, "aliasing"),
                scenario("String pool", pane, "string-pool"),
                scenario("Boxing", pane, "boxing"),
                scenario("Pass-by-value", pane, "pass-by-value"));
        scenarios.setAlignment(Pos.CENTER_LEFT);

        Label concepts = Ui.label("Heap, Stack и Metaspace; GC roots и достижимость; class loading и "
                + "bytecode; JIT-компиляция и escape analysis — разбираются в темах раздела JVM. "
                + "Здесь акцент на объектах, ссылках и идентичности.", "muted", "small");
        concepts.setWrapText(true);

        VBox header = new VBox(6, title, subtitle, scenarios, concepts);
        header.setPadding(new Insets(16, 18, 10, 18));
        header.setMaxWidth(1100);

        BorderPane root = new BorderPane();
        root.setTop(header);
        root.setCenter(pane);
        BorderPane.setMargin(pane, new Insets(0, 18, 14, 18));
        VBox.setVgrow(pane, Priority.ALWAYS);
        pane.start();
        return root;
    }

    private Node scenario(String label, VisualizerPane pane, String input) {
        var button = Ui.button(label);
        button.setOnAction(event -> {
            pane.setInput(input);
        });
        return button;
    }
}
