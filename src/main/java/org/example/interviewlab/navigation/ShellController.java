package org.example.interviewlab.navigation;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.*;
import org.example.interviewlab.AppContext;
import org.example.interviewlab.i18n.I18n;
import org.example.interviewlab.ui.Theme;
import org.example.interviewlab.ui.ThemeManager;
import org.example.interviewlab.ui.Toast;
import org.example.interviewlab.ui.Ui;

import java.io.IOException;
import java.net.URL;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

/**
 * Application shell: sidebar, top bar, content host and status bar.
 */
public final class ShellController implements Initializable {

    private final AppContext context;
    private final Navigator navigator;
    private final Map<Section, ToggleButton> navButtons = new EnumMap<>(Section.class);
    private final Map<javafx.scene.control.Label, List<Section>> groupSections = new java.util.LinkedHashMap<>();
    private final ToggleGroup navGroup = new ToggleGroup();
    private final TextField navFilter = new TextField();
    private final Label pageTitle = new Label();
    private final Label pageSubtitle = new Label();
    private final Label brandSub = new Label();
    private final Label hintLabel = new Label();
    private final Label xpChip = new Label();
    private final Label levelChip = new Label();
    private final Label statusProgress = new Label();
    private final Label statusCounts = new Label();
    private final Label statusReview = new Label();
    private final Label statusSandbox = new Label();
    private final TextField searchField = new TextField();
    private final ComboBox<String> languageBox = new ComboBox<>();
    private final ToggleButton themeButton = new ToggleButton();
    @FXML
    private VBox sidebar;
    @FXML
    private HBox topbar;
    @FXML
    private HBox breadcrumbs;
    @FXML
    private StackPane content;
    @FXML
    private StackPane overlay;
    @FXML
    private HBox statusbar;
    private BorderPane root;

    public ShellController(AppContext context) {
        this.context = context;
        this.navigator = new Navigator(context);
    }

    public Parent load() {
        FXMLLoader loader = new FXMLLoader(ShellController.class.getResource("/fxml/main-shell.fxml"));
        loader.setController(this);
        try {
            root = loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось загрузить main-shell.fxml", e);
        }
        installShortcuts();
        return root;
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        content.setMinWidth(0);
        content.setMaxWidth(Double.MAX_VALUE);
        buildSidebar();
        buildTopbar();
        buildStatusbar();
        navigator.setRouter(route -> ViewRouter.build(route, context, navigator));
        navigator.setListener(this::show);
        NavigationBus.set(navigator);
        breadcrumbs.setId("breadcrumbs");
        navFilter.setId("nav-filter");

        String last = System.getProperty("interviewlab.route");
        if (last == null || last.isBlank()) {
            last = context.progress().state().lastRoute;
        }
        navigator.navigate(last == null || last.isBlank() ? "dashboard" : last);
    }

    // ---------------------------------------------------------------- chrome

    private void buildSidebar() {
        Label brand = new Label("Java Interview Lab");
        brand.getStyleClass().add("brand");
        brandSub.setText(I18n.tr("brand.sub"));
        brandSub.getStyleClass().add("brand-sub");
        sidebar.getChildren().addAll(brand, brandSub);

        navFilter.setPromptText(I18n.tr("prompt.filter"));
        navFilter.getStyleClass().add("nav-filter");
        navFilter.textProperty().addListener((observable, old, query) -> filterNavigation(query));

        VBox navigation = new VBox(1);
        navigation.setFillWidth(true);
        for (var group : Section.groups()) {
            Label groupLabel = new Label(group.get(0).group().toUpperCase());
            groupLabel.getStyleClass().add("sidebar-section-label");
            navigation.getChildren().add(groupLabel);
            List<Section> sectionsInGroup = new java.util.ArrayList<>(group);
            groupSections.put(groupLabel, sectionsInGroup);
            for (Section section : group) {
                ToggleButton button = new ToggleButton(section.title(), new Label(section.icon()));
                button.getStyleClass().add("nav-button");
                button.setMaxWidth(Double.MAX_VALUE);
                button.setMinHeight(28);
                button.setPrefWidth(200);
                button.setAlignment(Pos.CENTER_LEFT);
                button.setToggleGroup(navGroup);
                button.setFocusTraversable(false);
                button.setOnAction(event -> {
                    button.setSelected(true);
                    navigator.navigate(section.id());
                });
                navButtons.put(section, button);
                navigation.getChildren().add(button);
            }
        }

        javafx.scene.control.ScrollPane scroll = new javafx.scene.control.ScrollPane(navigation);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.getStyleClass().add("transparent-scroll");
        VBox.setVgrow(scroll, Priority.ALWAYS);
        sidebar.getChildren().addAll(navFilter, scroll);

        hintLabel.setText(I18n.tr("hint.keys"));
        hintLabel.getStyleClass().add("sidebar-section-label");
        sidebar.getChildren().add(hintLabel);
    }

    /**
     * Re-applies localized chrome after a language switch and rebuilds the current page.
     */
    private void relocalize() {
        brandSub.setText(I18n.tr("brand.sub"));
        navFilter.setPromptText(I18n.tr("prompt.filter"));
        hintLabel.setText(I18n.tr("hint.keys"));
        searchField.setPromptText(I18n.tr("prompt.search"));
        navButtons.forEach((section, button) -> button.setText(section.title()));
        statusSandbox.setText(I18n.tr("sandbox.status",
                context.runner().sandboxActive() ? "Docker" : "процесс"));
        groupSections.forEach((label, sections) ->
                label.setText(sections.isEmpty() ? "" : sections.get(0).group()));
        navigator.refresh();
    }

    private void filterNavigation(String rawQuery) {
        String query = rawQuery == null ? "" : rawQuery.strip().toLowerCase(java.util.Locale.ROOT);
        for (Section section : Section.values()) {
            ToggleButton button = navButtons.get(section);
            if (button == null) {
                continue;
            }
            boolean visible = query.isEmpty()
                    || section.title().toLowerCase(java.util.Locale.ROOT).contains(query)
                    || section.group().toLowerCase(java.util.Locale.ROOT).contains(query);
            button.setVisible(visible);
            button.setManaged(visible);
        }
        groupSections.forEach((label, sections) -> {
            boolean anyVisible = sections.stream()
                    .map(navButtons::get)
                    .filter(java.util.Objects::nonNull)
                    .anyMatch(ToggleButton::isVisible);
            label.setVisible(anyVisible);
            label.setManaged(anyVisible);
        });
    }

    private void updateBreadcrumbs(String route) {
        if (breadcrumbs == null) {
            return;
        }
        breadcrumbs.getChildren().clear();
        List<Breadcrumbs.Crumb> crumbs = Breadcrumbs.forRoute(route, context);
        for (int i = 0; i < crumbs.size(); i++) {
            Breadcrumbs.Crumb crumb = crumbs.get(i);
            if (i > 0) {
                Label separator = new Label("/");
                separator.getStyleClass().add("breadcrumb-sep");
                breadcrumbs.getChildren().add(separator);
            }
            boolean current = i == crumbs.size() - 1;
            Label label = new Label(crumb.label());
            if (current || crumb.route() == null) {
                label.getStyleClass().add("breadcrumb-current");
            } else {
                label.getStyleClass().add("breadcrumb-link");
                label.setOnMouseClicked(event -> navigator.navigate(crumb.route()));
            }
            breadcrumbs.getChildren().add(label);
        }
    }

    /**
     * Switches UI language, persists the choice and rebuilds the current page.
     */
    public void switchLanguage(String tag) {
        String normalized = I18n.normalize(tag);
        if (normalized.equals(I18n.language())) {
            return;
        }
        I18n.setLanguage(normalized);
        context.progress().state().locale = normalized;
        context.progress().store().save();
        languageBox.setValue(I18n.isRussian() ? "Русский" : "English");
        relocalize();
    }

    private void buildTopbar() {
        // Back / forward as compact buttons.
        var backButton = new javafx.scene.control.Button("←");
        backButton.getStyleClass().addAll("button", "ghost");
        backButton.setOnAction(event -> navigator.back());
        backButton.setFocusTraversable(false);
        var forwardButton = new javafx.scene.control.Button("→");
        forwardButton.getStyleClass().addAll("button", "ghost");
        forwardButton.setOnAction(event -> navigator.forward());
        forwardButton.setFocusTraversable(false);

        pageTitle.getStyleClass().add("page-title");
        pageTitle.setMinWidth(0);
        pageSubtitle.getStyleClass().add("breadcrumb");
        pageSubtitle.setMinWidth(0);
        VBox titles = new VBox(1, pageTitle, pageSubtitle);

        searchField.setPromptText(I18n.tr("prompt.search"));
        searchField.setPrefWidth(240);
        searchField.setMinWidth(110);
        searchField.setMaxWidth(380);
        HBox.setHgrow(searchField, Priority.ALWAYS);
        searchField.setOnAction(event -> {
            String query = searchField.getText();
            if (query != null && !query.isBlank()) {
                navigator.navigate(Navigator.search(query));
                searchField.selectAll();
            }
        });

        xpChip.getStyleClass().add("xp-chip");
        levelChip.getStyleClass().add("chip");
        themeButton.getStyleClass().add("button");
        themeButton.setFocusTraversable(false);
        themeButton.setOnAction(event -> toggleTheme());

        languageBox.getItems().setAll("Русский", "English");
        languageBox.setValue(I18n.isRussian() ? "Русский" : "English");
        languageBox.setPrefWidth(104);
        languageBox.setId("language-select");
        languageBox.setFocusTraversable(false);
        languageBox.setTooltip(new javafx.scene.control.Tooltip(I18n.tr("language.label")));
        languageBox.setOnAction(event -> {
            String tag = "English".equals(languageBox.getValue()) ? I18n.ENGLISH : I18n.RUSSIAN;
            switchLanguage(tag);
        });

        topbar.getChildren().addAll(backButton, forwardButton, titles, languageBox, Ui.hSpacer(),
                searchField, levelChip, xpChip, themeButton);
    }

    private void buildStatusbar() {
        statusCounts.getStyleClass().add("muted");
        statusProgress.getStyleClass().add("muted");
        statusReview.getStyleClass().add("muted");
        boolean sandboxed = context.runner().sandboxActive();
        statusSandbox.setText(I18n.tr("sandbox.status", sandboxed ? "Docker" : "процесс"));
        statusSandbox.getStyleClass().addAll("chip", sandboxed ? "ok" : "warn");
        statusSandbox.setStyle("-fx-cursor: hand;");
        statusSandbox.setOnMouseClicked(event -> navigator.navigate("sandbox"));
        Label saved = new Label("Прогресс сохраняется локально автоматически");
        saved.getStyleClass().add("muted");
        statusbar.getChildren().addAll(statusCounts, statusProgress, statusReview, statusSandbox,
                Ui.hSpacer(), saved);
    }

    private void installShortcuts() {
        root.sceneProperty().addListener((observable, oldScene, scene) -> {
            if (scene == null) {
                return;
            }
            scene.getAccelerators().put(
                    new KeyCodeCombination(KeyCode.K, KeyCombination.CONTROL_DOWN),
                    () -> {
                        searchField.requestFocus();
                        searchField.selectAll();
                    });
            scene.getAccelerators().put(
                    new KeyCodeCombination(KeyCode.LEFT, KeyCombination.ALT_DOWN), navigator::back);
            scene.getAccelerators().put(
                    new KeyCodeCombination(KeyCode.RIGHT, KeyCombination.ALT_DOWN), navigator::forward);
            scene.getAccelerators().put(
                    new KeyCodeCombination(KeyCode.DIGIT1, KeyCombination.ALT_DOWN),
                    () -> navigator.navigate("dashboard"));
            List<Section> quickSections = List.of(
                    Section.DASHBOARD, Section.LEARNING_PATH, Section.ALGORITHMS, Section.JAVA_CORE,
                    Section.COLLECTIONS, Section.JVM, Section.CONCURRENCY, Section.SPRING,
                    Section.MATHEMATICS);
            for (int i = 0; i < quickSections.size(); i++) {
                Section target = quickSections.get(i);
                KeyCode code = KeyCode.valueOf("DIGIT" + (i + 1));
                scene.getAccelerators().put(new KeyCodeCombination(code, KeyCombination.ALT_DOWN),
                        () -> navigator.navigate(target.id()));
            }
            scene.getAccelerators().put(new KeyCodeCombination(KeyCode.ESCAPE), () -> {
                searchField.clear();
                navFilter.clear();
            });
        });
    }

    private void toggleTheme() {
        Theme next = ThemeManager.current().toggled();
        ThemeManager.set(next);
        context.progress().state().theme = next.name();
        context.progress().store().save();
        if (root.getScene() != null) {
            ThemeManager.apply(root.getScene());
        }
        updateThemeButton();
    }

    private void updateThemeButton() {
        themeButton.setText(ThemeManager.current() == Theme.DARK ? "☀" : "☾");
        themeButton.setTooltip(new javafx.scene.control.Tooltip(
                ThemeManager.current() == Theme.DARK ? "Тёмная тема → светлая" : "Светлая тема → тёмная"));
    }

    // ---------------------------------------------------------------- navigation

    private void show(Navigator.Navigation navigation) {
        content.getChildren().setAll(navigation.view());
        pageTitle.setText(navigation.title());
        pageSubtitle.setText(navigation.subtitle());
        updateBreadcrumbs(navigation.route());
        Section section = sectionFor(navigation.route());
        if (section != null && navButtons.containsKey(section)) {
            navButtons.get(section).setSelected(true);
        } else {
            navGroup.selectToggle(null);
        }
        updateChrome();
    }

    private Section sectionFor(String route) {
        if (route.startsWith("problems/") || route.startsWith("visualizers/")
                || route.equals("algorithms")) {
            return Section.ALGORITHMS;
        }
        if (route.startsWith("topics/")) {
            String id = route.substring("topics/".length());
            return context.content().topic(id)
                    .map(topic -> Section.byId(topic.section()))
                    .orElse(null);
        }
        if (route.startsWith("search/") || route.startsWith("design/") || route.startsWith("incidents/")) {
            return null;
        }
        return Section.byId(route);
    }

    public void updateChrome() {
        var progress = context.progress();
        var gamification = progress.gamification();
        xpChip.setText("XP " + gamification.xp());
        levelChip.setText("L" + gamification.level());
        levelChip.setTooltip(new javafx.scene.control.Tooltip(gamification.levelTitle()));
        statusCounts.setText("Тем: " + context.content().topics().size()
                + " · Задач: " + context.content().problems().size());
        statusProgress.setText("Общий прогресс: " + progress.overallPercent() + "%");
        int due = progress.reviewDueCount();
        statusReview.setText(due > 0 ? "К повторению: " + due : "Повторений нет");
        updateThemeButton();
    }

    public void toast(String message) {
        Toast.show(overlay, message);
    }

    public Navigator navigator() {
        return navigator;
    }

    public AppContext context() {
        return context;
    }

    public void refreshCurrent() {
        navigator.refresh();
    }
}
