package org.example.interviewlab.systemdesign;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.example.interviewlab.AppContext;
import org.example.interviewlab.content.SystemDesignTask;
import org.example.interviewlab.navigation.Navigator;
import org.example.interviewlab.ui.Ui;

import java.util.List;

/**
 * System design assignment: requirements, estimation, failure analysis, trade-offs, checklist.
 */
public final class SystemDesignView {

    private final AppContext context;
    private final Navigator navigator;
    private final SystemDesignTask task;

    public SystemDesignView(AppContext context, Navigator navigator, SystemDesignTask task) {
        this.context = context;
        this.navigator = navigator;
        this.task = task;
    }

    public Node build() {
        VBox page = Ui.page();
        if (task == null) {
            page.getChildren().add(listHeader());
            for (SystemDesignTask item : context.content().systemDesignTasks()) {
                page.getChildren().add(card(item));
            }
            return Ui.scroll(page);
        }
        page.getChildren().addAll(header(), requirements(), estimation(), dataModel(),
                failureAndTradeoffs(), checklist(), debrief());
        return Ui.scroll(page);
    }

    private Node listHeader() {
        Label title = Ui.label("System Design", "h1");
        Label subtitle = Ui.label("Задания без единственного «правильного» ответа: оценивается полнота "
                + "требований, обоснованность расчётов, анализ отказов и trade-offs. "
                + "Каждое задание можно сопроводить схемой в Architecture Studio.", "muted");
        subtitle.setWrapText(true);
        subtitle.setMaxWidth(1000);
        HBox actions = new HBox(8, Ui.primary("Открыть Architecture Studio",
                () -> navigator.navigate("design-studio")));
        return new VBox(8, title, subtitle, actions);
    }

    private Node card(SystemDesignTask item) {
        VBox card = Ui.card();
        HBox header = new HBox(8, Ui.levelBadge(item.level()), Ui.label(item.title(), "card-title"),
                Ui.hSpacer(), Ui.chip(item.functional().size() + " functional"));
        header.setAlignment(Pos.CENTER_LEFT);
        Label prompt = Ui.label(item.prompt(), "muted", "small");
        prompt.setWrapText(true);
        FlowPane tags = new FlowPane(5, 5);
        item.nonFunctional().stream().limit(3).forEach(requirement ->
                tags.getChildren().add(Ui.chip(requirement)));
        card.getChildren().addAll(header, prompt, tags,
                Ui.ghost("Открыть задание →", () -> navigator.navigate("design/" + item.id())));
        return card;
    }

    private Node header() {
        Label title = Ui.label(task.title(), "h1");
        HBox meta = new HBox(8, Ui.levelBadge(task.level()), Ui.chip("System Design", "accent"),
                Ui.ghost("← Все задания", () -> navigator.navigate("system-design")));
        meta.setAlignment(Pos.CENTER_LEFT);
        Label prompt = Ui.label(task.prompt(), "muted");
        prompt.setWrapText(true);
        prompt.setMaxWidth(1000);
        HBox actions = new HBox(8,
                Ui.primary("Architecture Studio →", () -> navigator.navigate("design-studio")),
                Ui.button("Сохранить схему", () -> navigator.navigate("design-studio")));
        return new VBox(8, meta, title, prompt, actions);
    }

    private Node requirements() {
        VBox card = Ui.card();
        card.getChildren().add(Ui.label("Требования", "h2"));
        GridPane grid = new GridPane();
        grid.setHgap(26);
        grid.setVgap(10);
        grid.add(column("Функциональные", task.functional(), "ok"), 0, 0);
        grid.add(column("Нефункциональные", task.nonFunctional(), "accent"), 1, 0);
        grid.add(column("Ограничения", task.constraints(), "warn"), 2, 0);
        card.getChildren().add(grid);
        return card;
    }

    private Node column(String title, List<String> items, String variant) {
        VBox box = new VBox(5, Ui.label(title, "h3"));
        for (String item : items) {
            Node chip = Ui.chip("• " + item, variant);
            box.getChildren().add(chip);
        }
        if (items.isEmpty()) {
            box.getChildren().add(Ui.label("—", "muted", "small"));
        }
        box.setPrefWidth(320);
        return box;
    }

    private Node estimation() {
        VBox card = Ui.card();
        card.getChildren().add(Ui.label("Оценка нагрузки и хранения", "h2"));
        for (String line : task.estimation()) {
            Label label = Ui.label("• " + line, "small");
            label.setWrapText(true);
            card.getChildren().add(label);
        }
        card.getChildren().add(Ui.label("Проверьте арифметику: QPS × размер записи × retention. "
                + "На интервью важнее порядок величины и явные допущения, чем точность до байта.", "muted", "small"));
        return card;
    }

    private Node dataModel() {
        VBox card = Ui.card();
        card.getChildren().add(Ui.label("Модель данных", "h2"));
        if (task.dataModel().isEmpty()) {
            card.getChildren().add(Ui.label("Спроектируйте сущности и ключи самостоятельно.", "muted", "small"));
        }
        for (String table : task.dataModel()) {
            Label label = Ui.label(table, "mono", "small");
            label.setWrapText(true);
            card.getChildren().add(label);
        }
        return card;
    }

    private Node failureAndTradeoffs() {
        HBox row = new HBox(14);
        VBox left = Ui.card();
        left.setPrefWidth(480);
        left.getChildren().add(Ui.label("Анализ отказов", "h2"));
        task.failureAnalysis().forEach(line -> left.getChildren().add(bullet(line)));

        VBox right = Ui.card();
        right.getChildren().add(Ui.label("Компромиссы и альтернативы", "h2"));
        task.tradeoffs().forEach(line -> right.getChildren().add(bullet(line)));
        if (!task.alternatives().isEmpty()) {
            right.getChildren().add(Ui.label("Альтернативы", "h3"));
            task.alternatives().forEach(line -> right.getChildren().add(bullet(line)));
        }
        HBox.setHgrow(right, javafx.scene.layout.Priority.ALWAYS);
        row.getChildren().addAll(left, right);
        return row;
    }

    private Node checklist() {
        VBox card = Ui.card();
        int total = task.checklist().size();
        long done = task.checklist().stream().filter(item -> isChecked(item)).count();
        card.getChildren().add(new HBox(8, Ui.label("Чек-лист защиты решения", "h2"), Ui.hSpacer(),
                Ui.label(done + "/" + total, "muted", "small")));
        var bar = Ui.progress(total == 0 ? 0 : done / (double) total);
        card.getChildren().add(bar);
        for (String item : task.checklist()) {
            CheckBox box = new CheckBox(item);
            box.setSelected(isChecked(item));
            box.setWrapText(true);
            box.selectedProperty().addListener((observable, old, selected) -> {
                context.progress().state().notes.put(key(item), selected ? "1" : "0");
                context.progress().store().save();
                navigator.refresh();
            });
            card.getChildren().add(box);
        }
        return card;
    }

    private Node debrief() {
        VBox card = Ui.card();
        card.getChildren().addAll(
                Ui.label("Как отвечать на интервью", "h2"),
                new org.example.interviewlab.ui.MarkdownView("""
                        1. Уточните функциональные и нефункциональные требования, масштаб и ограничения.
                        2. Сделайте оценку нагрузки и хранения, явно назвав допущения.
                        3. Нарисуйте высокоуровневую схему: клиенты → gateway → сервисы → хранилища.
                        4. Проговорите модель данных и ключи доступа.
                        5. Разберите отказ каждого компонента: что деградирует, что теряется, как восстанавливаемся.
                        6. Сравните минимум два варианта и объясните выбор.
                        7. Закончите SLO и метриками, по которым поймёте, что решение работает.
                        """));
        return card;
    }

    private Label bullet(String text) {
        Label label = Ui.label("• " + text, "small");
        label.setWrapText(true);
        return label;
    }

    private String key(String item) {
        return "design:" + task.id() + ":" + item;
    }

    private boolean isChecked(String item) {
        return "1".equals(context.progress().state().notes.get(key(item)));
    }
}
