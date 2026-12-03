package org.example.interviewlab.math.ui;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import org.example.interviewlab.AppContext;
import org.example.interviewlab.ui.Ui;

import java.util.List;
import java.util.function.Consumer;

/**
 * Curriculum map for all eighteen requested mathematics areas.
 */
public final class OverviewPanel {

    private final AppContext context;
    private final Consumer<MathLab> navigate;

    public OverviewPanel(AppContext context, Consumer<MathLab> navigate) {
        this.context = context;
        this.navigate = navigate;
    }

    public Node build() {
        VBox page = Ui.page();
        page.setMaxWidth(Double.MAX_VALUE);
        page.getChildren().add(Ui.label("Mathematics Lab", "h1"));
        Label subtitle = Ui.label("Портативная офлайн-лаборатория: вычисления, пошаговые объяснения, "
                + "графики и эксперименты. Встроенный движок работает всегда; Octave и SageMath — "
                + "необязательные внешние движки.", "muted");
        subtitle.setWrapText(true);
        page.getChildren().add(subtitle);

        FlowPane stats = new FlowPane(8, 8);
        stats.getChildren().addAll(
                Ui.chip("Тем: " + context.content().topicsBySection("mathematics").size(), "accent"),
                Ui.chip("Задач: " + context.content().problems().stream()
                        .filter(p -> "Mathematics".equalsIgnoreCase(p.category())).count()),
                Ui.chip("Режим: офлайн", "ok"),
                Ui.chip("Движок: Built-in", "accent"));
        stats.setAlignment(Pos.CENTER_LEFT);
        page.getChildren().add(stats);

        page.getChildren().add(Ui.label("Учебные области", "h2"));
        FlowPane cards = new FlowPane(10, 10);
        for (Area area : areas()) {
            cards.getChildren().add(card(area));
        }
        page.getChildren().add(cards);

        VBox path = MathWidgets.card("Рекомендуемый маршрут",
                "Сначала точная линейная алгебра, затем пределы и Тейлор, после — интегралы, "
                        + "дискретная математика и CAS. Notebook связывает эксперименты в один документ.");
        path.getChildren().addAll(
                MathWidgets.buttons(Ui.primary("Начать с матриц", () -> navigate.accept(MathLab.LINEAR)),
                        Ui.button("Пределы и Тейлор", () -> navigate.accept(MathLab.ANALYSIS_ADVANCED)),
                        Ui.button("Открыть notebook", () -> navigate.accept(MathLab.NOTEBOOK))));
        page.getChildren().add(path);
        Label honesty = Ui.label("Численные методы дают приближения с явными ограничениями; "
                + "символьные операции поддерживают документированное подмножество выражений. "
                + "Приложение не выдаёт приближение за точный результат и не подменяет "
                + "неподдерживаемую операцию фиктивным ответом.", "warn-text", "small");
        honesty.setWrapText(true);
        page.getChildren().add(honesty);
        return MathWidgets.scroll(page);
    }

    private Node card(Area area) {
        VBox card = Ui.card();
        card.setPrefWidth(300);
        card.setMinHeight(128);
        Label title = Ui.label(area.number + ". " + MathText.translate(area.title), "card-title");
        Label description = Ui.label(area.description, "muted", "small");
        description.setWrapText(true);
        Label target = Ui.label("→ " + org.example.interviewlab.i18n.I18n.tr(
                "math.nav." + area.lab.name().toLowerCase()), "small");
        target.setStyle("-fx-text-fill: #4cc2ff;");
        card.getChildren().addAll(title, description, target);
        card.setStyle("-fx-cursor: hand;");
        card.setOnMouseClicked(event -> navigate.accept(area.lab));
        return card;
    }

    private List<Area> areas() {
        return List.of(
                new Area(1, "Mathematical Analysis — Basic", "Пределы, производные, интегралы, графики", MathLab.ANALYSIS_BASIC),
                new Area(2, "Mathematical Analysis — Advanced", "ε-δ, Тейлор, ряды, многомерный анализ", MathLab.ANALYSIS_ADVANCED),
                new Area(3, "Linear Algebra", "Векторы, матрицы, базисы, собственные значения", MathLab.LINEAR),
                new Area(4, "Matrix Computation Lab", "Умножение, транспонирование, определители, системы", MathLab.LINEAR),
                new Area(5, "Series and Sequences", "Частичные суммы, признаки, остатки", MathLab.ANALYSIS_ADVANCED),
                new Area(6, "Integral Calculus", "Определённые, кратные и криволинейные интегралы", MathLab.CALCULUS),
                new Area(7, "Multivariable Calculus", "Частные производные, двойной интеграл, поле", MathLab.CALCULUS),
                new Area(8, "Complex Numbers and Hermitian Forms", "A*, эрмитовость, квадратичные формы", MathLab.LINEAR),
                new Area(9, "Combinatorics", "Перестановки, сочетания, Паскаль, Каталан", MathLab.DISCRETE),
                new Area(10, "Graph Theory", "BFS, DFS, Дейкстра, компоненты", MathLab.DISCRETE),
                new Area(11, "Mathematical Logic", "Таблицы истинности, тавтологии, эквивалентность", MathLab.DISCRETE),
                new Area(12, "Theory of Algorithms", "Корректность, сложность, Карацуба и Штрассен", MathLab.ALGORITHMS),
                new Area(13, "Computer Algebra Systems", "Символьные преобразования и точность", MathLab.CAS),
                new Area(14, "Numerical Methods", "Симпсон, трапеции, бисекция, Ньютон", MathLab.CALCULUS),
                new Area(15, "Functions and Graphs", "Графики, разрывы, приближения", MathLab.ANALYSIS_BASIC),
                new Area(16, "Equation Solver", "Линейные и квадратные уравнения", MathLab.CAS),
                new Area(17, "Formula Explorer", "Упрощение, раскрытие, производные", MathLab.CAS),
                new Area(18, "Mathematical Notebook", "Ячейки, вычисления, сохранение", MathLab.NOTEBOOK));
    }

    private record Area(int number, String title, String description, MathLab lab) {
    }
}
