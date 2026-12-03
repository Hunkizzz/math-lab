package org.example.interviewlab.mathematics;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.*;
import org.example.interviewlab.AppContext;
import org.example.interviewlab.i18n.I18n;
import org.example.interviewlab.math.ui.*;
import org.example.interviewlab.navigation.Navigator;
import org.example.interviewlab.ui.Ui;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Full mathematics workspace with a left laboratory rail and lazily built panels.
 */
public final class MathematicsLabView {

    private final AppContext context;
    private final Navigator navigator;
    private final BorderPane root = new BorderPane();
    private final StackPane content = new StackPane();
    private final Map<MathLab, Node> panels = new EnumMap<>(MathLab.class);
    private final Map<MathLab, Button> buttons = new LinkedHashMap<>();

    public MathematicsLabView(AppContext context, Navigator navigator) {
        this.context = context;
        this.navigator = navigator;
    }

    public Node build() {
        root.getStyleClass().add("math-workspace");
        root.setTop(header());
        root.setLeft(navigation());
        root.setCenter(content);
        content.setMinWidth(0);
        show(MathLab.OVERVIEW);
        return root;
    }

    public void showLab(MathLab lab) {
        show(lab);
    }

    private Node header() {
        VBox box = new VBox(4);
        box.setPadding(new Insets(14, 18, 10, 18));
        Label title = Ui.label(I18n.tr("math.workspace.title"), "h1");
        Label subtitle = Ui.label(I18n.tr("math.workspace.subtitle"), "muted");
        subtitle.setWrapText(true);
        HBox chips = new HBox(8, Ui.chip(I18n.tr("math.workspace.offline"), "ok"),
                Ui.chip(I18n.tr("math.workspace.engine"), "accent"),
                Ui.chip(I18n.tr("math.workspace.languages"), "small"));
        chips.setAlignment(Pos.CENTER_LEFT);
        box.getChildren().addAll(title, subtitle, chips);
        return box;
    }

    private Node navigation() {
        VBox nav = new VBox(3);
        nav.setPadding(new Insets(4, 8, 12, 8));
        nav.setPrefWidth(222);
        nav.setMinWidth(190);
        addGroup(nav, I18n.tr("math.group.labs"), MathLab.OVERVIEW, MathLab.LINEAR,
                MathLab.ANALYSIS_BASIC, MathLab.ANALYSIS_ADVANCED,
                MathLab.CALCULUS, MathLab.DISCRETE, MathLab.ALGORITHMS);
        addGroup(nav, I18n.tr("math.group.tools"), MathLab.CAS, MathLab.NOTEBOOK, MathLab.ENGINES);
        addGroup(nav, I18n.tr("math.group.resources"), MathLab.VISUALIZERS, MathLab.TOPICS);
        VBox reserve = new VBox();
        VBox.setVgrow(reserve, Priority.ALWAYS);
        nav.getChildren().add(reserve);
        ScrollPane scroll = new ScrollPane(nav);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("transparent-scroll");
        return scroll;
    }

    private void addGroup(VBox nav, String title, MathLab... labs) {
        Label label = Ui.label(title, "overline");
        VBox.setMargin(label, new Insets(12, 6, 3, 6));
        nav.getChildren().add(label);
        for (MathLab lab : labs) {
            Button button = new Button(I18n.tr("math.nav." + lab.name().toLowerCase()));
            button.setMaxWidth(Double.MAX_VALUE);
            button.setAlignment(Pos.CENTER_LEFT);
            button.setPadding(new Insets(7, 10, 7, 10));
            button.getStyleClass().add("nav-item");
            button.setTooltip(new Tooltip(lab.description()));
            button.setOnAction(event -> show(lab));
            buttons.put(lab, button);
            nav.getChildren().add(button);
        }
    }

    private void show(MathLab lab) {
        Node panel = panels.computeIfAbsent(lab, this::createPanel);
        content.getChildren().setAll(panel);
        buttons.forEach((candidate, button) -> {
            button.getStyleClass().remove("selected");
            if (candidate == lab) {
                button.getStyleClass().add("selected");
            }
        });
        if (panel instanceof ScrollPane scroll) {
            scroll.setVvalue(0);
        }
    }

    private Node createPanel(MathLab lab) {
        Node panel = switch (lab) {
            case OVERVIEW -> new OverviewPanel(context, this::show).build();
            case LINEAR -> new LinearAlgebraPanel().build();
            case ANALYSIS_BASIC -> new AnalysisPanel(AnalysisPanel.Level.BASIC).build();
            case ANALYSIS_ADVANCED -> new AnalysisPanel(AnalysisPanel.Level.ADVANCED).build();
            case CALCULUS -> new CalculusPanel().build();
            case DISCRETE -> new DiscretePanel(context).build();
            case ALGORITHMS -> new AlgorithmsPanel().build();
            case CAS -> new CasPanel().build();
            case NOTEBOOK -> new NotebookPanel(context).build();
            case ENGINES -> new EnginesPanel().build();
            case VISUALIZERS, TOPICS -> new ResourcesPanel(context, navigator).build();
        };
        return org.example.interviewlab.math.ui.MathText.localize(panel);
    }
}
