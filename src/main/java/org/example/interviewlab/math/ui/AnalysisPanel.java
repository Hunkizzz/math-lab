package org.example.interviewlab.math.ui;

import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import org.example.interviewlab.math.core.*;
import org.example.interviewlab.ui.Ui;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Limits, Taylor expansions, series and function graphs.
 */
public final class AnalysisPanel {

    private final Level level;

    public AnalysisPanel() {
        this(Level.ADVANCED);
    }

    public AnalysisPanel(Level level) {
        this.level = level;
    }

    private static void fitPlot(FunctionPlot plot, Expr expr, double from, double to) {
        double min = Double.POSITIVE_INFINITY;
        double max = Double.NEGATIVE_INFINITY;
        for (int i = 0; i <= 300; i++) {
            double x = from + (to - from) * i / 300.0;
            try {
                double y = expr.eval(Map.of("x", x));
                if (Double.isFinite(y)) {
                    min = Math.min(min, y);
                    max = Math.max(max, y);
                }
            } catch (RuntimeException ignored) {
                // undefined point
            }
        }
        if (!Double.isFinite(min) || !Double.isFinite(max)) {
            min = -5;
            max = 5;
        }
        if (Math.abs(max - min) < 1e-9) {
            min -= 1;
            max += 1;
        }
        double pad = (max - min) * 0.15;
        plot.setRange(from, to, min - pad, max + pad);
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.6g", value);
    }

    public Node build() {
        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        if (level == Level.BASIC) {
            tabs.getTabs().addAll(new Tab("Пределы и разрывы", limits()),
                    new Tab("Производные", derivatives()),
                    new Tab("График функции", graph()));
            VBox basics = MathWidgets.card("Базовый уровень анализа",
                    "Пределы, производные и графики. Строгие ε-δ-доказательства, Тейлор, ряды "
                            + "и Фурье вынесены в Advanced.");
            Label note = Ui.label("Производная здесь вычисляется символически для поддерживаемых "
                    + "функций и проверяется численно в точке. Предел — численная оценка с "
                    + "односторонними значениями.", "small");
            note.setWrapText(true);
            basics.getChildren().add(note);
            return MathWidgets.scroll(MathWidgets.page("Mathematical Analysis — Basic",
                    "Базовый анализ: пределы, производные, графики.", tabs, basics));
        }
        tabs.getTabs().addAll(new Tab("Пределы и разрывы", limits()),
                new Tab("Тейлор / Маклорен", taylor()),
                new Tab("Ряды", series()),
                new Tab("Ряд Фурье", fourier()),
                new Tab("ε-δ исследование", epsilonDelta()),
                new Tab("График функции", graph()));
        VBox theory = MathWidgets.card("Строгие определения и границы метода",
                "Текстовая опора для тем, которые нельзя честно свести к одной кнопке.");
        Label definitions = Ui.label(
                "Предел по Коши: lim f(x) = L при x→a, если для любого ε>0 существует δ>0, "
                        + "что 0<|x−a|<δ ⇒ |f(x)−L|<ε. Односторонние пределы требуют x→a− или x→a+. "
                        + "Непрерывность в точке: lim f(x) = f(a), то есть совпадают значение, "
                        + "двусторонний предел и оба односторонних предела.\n\n"
                        + "Равномерная непрерывность: δ зависит только от ε, но не от точки. "
                        + "На отрезке непрерывная функция равномерно непрерывна (Кантор), на "
                        + "интервале это уже не гарантировано (1/x на (0,1)).\n\n"
                        + "Тейлор: f(x)=Σ f^(k)(a)/k!·(x−a)^k + R_n(x). Остаток Лагранжа: "
                        + "R_n=f^(n+1)(ξ)/(n+1)!·(x−a)^(n+1), ξ между a и x. Остаток Пеано: "
                        + "R_n=o((x−a)^n); он слабее и не даёт явной оценки.\n\n"
                        + "Сходимость ряда: необходимый признак a_n→0; сравнение, Даламбер, "
                        + "Коши, интегральный признак, Лейбниц для знакочередующихся. "
                        + "Радиус степенного ряда R=1/limsup|a_n|^(1/n); на границе нужен "
                        + "отдельный анализ.", "small");
        definitions.setWrapText(true);
        theory.getChildren().add(definitions);
        return MathWidgets.scroll(MathWidgets.page("Mathematical Analysis — Advanced",
                "Численные пределы с разделением односторонних значений, формула Тейлора, "
                        + "частичные суммы рядов и график функции. Численные выводы сопровождаются "
                        + "явными ограничениями метода.", tabs, theory));
    }

    private Node derivatives() {
        TextField expression = MathWidgets.field("f(x)", "x^3 - 3*x^2 + 2*x");
        TextField point = MathWidgets.field("x₀", "1.5");
        TextArea output = MathWidgets.output(9);
        VBox card = MathWidgets.card("Производные",
                "Символьное дифференцирование поддерживаемого класса функций и численная "
                        + "проверка значения в точке. Вторая производная показывает кривизну.");
        HBox row = new HBox(8, Ui.label("f", "small"), expression,
                Ui.label("x₀", "small"), point);
        card.getChildren().addAll(row, MathWidgets.buttons(MathWidgets.run("Вычислить", () -> {
            try {
                Expr f = Expr.parse(expression.getText());
                double x = Double.parseDouble(point.getText().strip());
                Expr first = Symbolic.derivative(f, "x");
                Expr second = Symbolic.derivative(first, "x");
                output.setText("f'(x) = " + first.toText()
                        + "\nf''(x) = " + second.toText()
                        + "\nf'(" + x + ") = " + format(first.eval(Map.of("x", x)))
                        + "\nf''(" + x + ") = " + format(second.eval(Map.of("x", x)))
                        + "\nЧисленная проверка f' ≈ "
                        + format(Numeric.derivative(f, "x", x))
                        + "\nСимвольный результат точен для поддерживаемых выражений; "
                        + "численная проверка имеет погрешность дискретизации.");
            } catch (RuntimeException e) {
                output.setText("Ошибка: " + e.getMessage());
            }
        })), output);
        return card;
    }

    private Node limits() {
        TextField expression = MathWidgets.field("f(x), например (x^2-1)/(x-1)", "(x^2-1)/(x-1)");
        TextField point = MathWidgets.field("точка a", "1");
        TextArea output = MathWidgets.output(8);
        FunctionPlot plot = new FunctionPlot(680, 300);
        VBox card = MathWidgets.card("Односторонние пределы и непрерывность",
                "Предел вычисляется по значениям слева и справа при уменьшающемся h. "
                        + "Классификация разрыва — вывод по этим значениям, а не только по картинке.");
        HBox inputs = new HBox(8, Ui.label("f(x)", "small"), expression,
                Ui.label("a", "small"), point);
        card.getChildren().addAll(inputs, MathWidgets.buttons(
                MathWidgets.run("Исследовать", () -> {
                    try {
                        Expr expr = Expr.parse(expression.getText());
                        double a = Double.parseDouble(point.getText().strip());
                        Numeric.LimitResult result = Numeric.limit(expr, "x", a);
                        StringBuilder text = new StringBuilder();
                        text.append("f(a) = ").append(result.definedAtPoint()
                                ? format(result.valueAtPoint()) : "не определено").append('\n');
                        text.append("lim слева  = ").append(result.left() == null
                                ? "не существует" : format(result.left())).append('\n');
                        text.append("lim справа = ").append(result.right() == null
                                ? "не существует" : format(result.right())).append('\n');
                        text.append("двусторонний предел = ").append(result.exists()
                                ? format(result.limit()) : "не существует").append('\n');
                        text.append("классификация: ").append(result.classification()).append('\n');
                        text.append(result.explanation()).append('\n');
                        text.append("Ограничение: это численная оценка; она не заменяет "
                                + "ε-δ доказательство.");
                        output.setText(text.toString());
                        plot.clear();
                        fitPlot(plot, expr, a - 2, a + 2);
                        plot.addFunction(expr, Color.web("#4cc2ff"), "f(x)");
                        if (result.definedAtPoint()) {
                            plot.addMarker(a, result.valueAtPoint(), "f(a)", Color.web("#f0b429"));
                        }
                        if (result.exists()) {
                            plot.addMarker(a, result.limit(), "lim", Color.web("#4ad08a"));
                        }
                    } catch (RuntimeException e) {
                        output.setText("Ошибка: " + e.getMessage());
                    }
                })));
        card.getChildren().addAll(output, plot);
        return card;
    }

    private Node taylor() {
        TextField expression = MathWidgets.field("f(x)", "exp(x)");
        TextField point = MathWidgets.field("точка a", "0");
        TextField order = MathWidgets.field("порядок n", "5");
        TextField errorPoint = MathWidgets.field("x для ошибки", "1");
        TextArea output = MathWidgets.output(12);
        FunctionPlot plot = new FunctionPlot(680, 300);
        VBox card = MathWidgets.card("Полином Тейлора",
                "Показываются производные, их значения в точке, коэффициенты и остаточная природа "
                        + "приближения. Для бесконечного радиуса сходимости это всё равно лишь полином.");
        HBox row = new HBox(8, Ui.label("f", "small"), expression,
                Ui.label("a", "small"), point, Ui.label("n", "small"), order,
                Ui.label("x", "small"), errorPoint);
        card.getChildren().addAll(row, MathWidgets.buttons(
                MathWidgets.run("Построить", () -> {
                    try {
                        Expr expr = Expr.parse(expression.getText());
                        double a = Double.parseDouble(point.getText().strip());
                        int n = Integer.parseInt(order.getText().strip());
                        Symbolic.TaylorResult result = Symbolic.taylor(expr, "x", a, n);
                        StringBuilder text = new StringBuilder();
                        text.append("P").append(n).append("(x; ").append(format(a)).append(") = ")
                                .append(result.polynomial().toText()).append("\n\n");
                        for (int k = 0; k <= n; k++) {
                            text.append("f^(").append(k).append(")(").append(format(a)).append(") = ")
                                    .append(format(result.values().get(k))).append("    f^(")
                                    .append(k).append(")(x) = ")
                                    .append(result.derivatives().get(k).toText()).append('\n');
                        }
                        text.append("\nОстаточный член в форме Лагранжа: R_n(x) = f^(n+1)(ξ)/(n+1)!·(x−a)^(n+1).\n")
                                .append("Погрешность зависит от ξ между a и x и здесь не оценивается автоматически.\n")
                                .append("Приближение численное; это не доказательство сходимости ряда.");
                        output.setText(text.toString());
                        plot.clear();
                        fitPlot(plot, expr, a - 2, a + 2);
                        plot.addFunction(expr, Color.web("#4cc2ff"), "f(x)");
                        plot.addFunction(result.polynomial(), Color.web("#f0b429"), "Taylor");
                        plot.addMarker(a, expr.eval(Map.of("x", a)), "a", Color.web("#4ad08a"));
                    } catch (RuntimeException e) {
                        output.setText("Ошибка: " + e.getMessage());
                    }
                }),
                Ui.button("Ошибка в точке", () -> {
                    try {
                        Expr expr = Expr.parse(expression.getText());
                        double a = Double.parseDouble(point.getText().strip());
                        int n = Integer.parseInt(order.getText().strip());
                        double x = Double.parseDouble(errorPoint.getText().strip());
                        Symbolic.TaylorResult result = Symbolic.taylor(expr, "x", a, n);
                        double actual = expr.eval(Map.of("x", x));
                        double approximate = result.polynomial().eval(Map.of("x", x));
                        output.appendText("\n\nОшибка в x=" + x + ": |f(x)−Pₙ(x)| = "
                                + format(Math.abs(actual - approximate))
                                + "\nЭто фактическая ошибка в одной точке, а не граница остатка "
                                + "на всём интервале.");
                    } catch (RuntimeException e) {
                        output.appendText("\nОшибка: " + e.getMessage());
                    }
                })));
        card.getChildren().addAll(output, plot);
        return card;
    }

    private Node series() {
        TextField term = MathWidgets.field("a_n, переменная n", "1/n^2");
        TextField count = MathWidgets.field("членов", "20");
        TextArea output = MathWidgets.output(12);
        VBox card = MathWidgets.card("Частичные суммы ряда",
                "Суммируются реальные члены. Рост или стабилизация первых членов не доказывает "
                        + "сходимость; для признаков нужны отдельные условия.");
        HBox row = new HBox(8, Ui.label("aₙ", "small"), term,
                Ui.label("N", "small"), count);
        card.getChildren().addAll(row, MathWidgets.buttons(
                MathWidgets.run("Посчитать", () -> {
                    try {
                        Expr expr = Expr.parse(term.getText());
                        int n = Integer.parseInt(count.getText().strip());
                        List<Double> sums = Numeric.partialSums(expr, "n", n);
                        StringBuilder text = new StringBuilder();
                        for (int i = 0; i < sums.size(); i++) {
                            text.append("S").append(i + 1).append(" = ")
                                    .append(format(sums.get(i))).append('\n');
                        }
                        double last = sums.get(sums.size() - 1);
                        double previous = sums.size() > 1 ? sums.get(sums.size() - 2) : last;
                        text.append("\nПоследний член: ").append(format(last - previous))
                                .append("\nПрирост последней суммы: ").append(format(last - previous))
                                .append("\nОстаток не оценивается без признака сходимости.");
                        output.setText(text.toString());
                    } catch (RuntimeException e) {
                        output.setText("Ошибка: " + e.getMessage());
                    }
                }),
                Ui.button("Признак Даламбера", () -> {
                    try {
                        Series.Convergence result = Series.ratioTest(
                                Expr.parse(term.getText()), "n");
                        output.appendText("\n\n" + result.test() + ": " + result.verdict()
                                + "\n" + result.detail()
                                + "\nЭто численная проверка предела отношения, а не доказательство.");
                    } catch (RuntimeException e) {
                        output.appendText("\nОшибка: " + e.getMessage());
                    }
                }),
                Ui.button("Признак Коши", () -> {
                    try {
                        Series.Convergence result = Series.rootTest(
                                Expr.parse(term.getText()), "n");
                        output.appendText("\n\n" + result.test() + ": " + result.verdict()
                                + "\n" + result.detail()
                                + "\nПризнак не работает при пределе, равном 1.");
                    } catch (RuntimeException e) {
                        output.appendText("\nОшибка: " + e.getMessage());
                    }
                }),
                Ui.button("Признак Лейбница", () -> {
                    try {
                        Series.Leibniz result = Series.leibniz(Expr.parse(term.getText()), "n");
                        output.appendText("\n\n" + result.test() + ": "
                                + (result.applies() ? "применим" : "не применим")
                                + "\n" + result.detail()
                                + (result.applies()
                                ? "\nОстаток по модулю ≤ |a₁₀₁| ≈ " + format(result.remainderBound())
                                : "\nНужны чередование знаков и монотонное убывание |aₙ| к нулю."));
                    } catch (RuntimeException e) {
                        output.appendText("\nОшибка: " + e.getMessage());
                    }
                })));
        card.getChildren().add(output);
        return card;
    }

    private Node fourier() {
        TextField expression = MathWidgets.field("f(x)", "x");
        TextField terms = MathWidgets.field("членов", "5");
        TextArea output = MathWidgets.output(11);
        FunctionPlot plot = new FunctionPlot(680, 300);
        VBox card = MathWidgets.card("Ряд Фурье на [−π, π]",
                "Коэффициенты a₀, aₙ, bₙ вычисляются численно по формулам Эйлера–Фурье. "
                        + "Частичная сумма сравнивается с функцией; условия Дирихле и равномерная "
                        + "сходимость здесь не проверяются автоматически.");
        card.getChildren().addAll(new HBox(8, Ui.label("f", "small"), expression,
                        Ui.label("n", "small"), terms),
                MathWidgets.buttons(MathWidgets.run("Разложить", () -> {
                    try {
                        Expr f = Expr.parse(expression.getText());
                        int n = Integer.parseInt(terms.getText().strip());
                        Fourier.Series series = Fourier.coefficients(f, n, 400);
                        StringBuilder text = new StringBuilder();
                        text.append("a₀/2 = ").append(format(series.a0() / 2)).append('\n');
                        for (int k = 1; k <= n; k++) {
                            text.append("a").append(k).append(" = ")
                                    .append(format(series.an()[k])).append("   b")
                                    .append(k).append(" = ")
                                    .append(format(series.bn()[k])).append('\n');
                        }
                        text.append("\nS").append(n)
                                .append("(π/2) = ").append(format(series.at(Math.PI / 2)))
                                .append("\nКоэффициенты численные; погрешность зависит от шага "
                                        + "интегрирования и гладкости f.");
                        output.setText(text.toString());
                        plot.clear();
                        fitPlot(plot, f, -Math.PI, Math.PI);
                        plot.addFunction(f, Color.web("#4cc2ff"), "f(x)");
                        plot.addFunction(series::at, Color.web("#f0b429"), "Sₙ(x)");
                    } catch (RuntimeException e) {
                        output.setText("Ошибка: " + e.getMessage());
                    }
                })), output, plot);
        return card;
    }

    private Node epsilonDelta() {
        TextField expression = MathWidgets.field("f(x)", "x^2");
        TextField point = MathWidgets.field("a", "2");
        TextField limit = MathWidgets.field("L", "4");
        TextField epsilon = MathWidgets.field("ε", "0.01");
        TextField delta = MathWidgets.field("δ", "0.001");
        TextArea output = MathWidgets.output(11);
        VBox card = MathWidgets.card("Определение предела по Коши",
                "Проверяется численно: для 400 точек в проколотой δ-окрестности вычисляется "
                        + "|f(x)−L|. Это иллюстрация определения, а не доказательство для всех x.");
        HBox row = new HBox(8, Ui.label("f", "small"), expression,
                Ui.label("a", "small"), point, Ui.label("L", "small"), limit,
                Ui.label("ε", "small"), epsilon, Ui.label("δ", "small"), delta);
        card.getChildren().addAll(row, MathWidgets.buttons(
                MathWidgets.run("Проверить δ", () -> {
                    try {
                        Numeric.EpsilonDeltaResult result = Numeric.checkEpsilonDelta(
                                Expr.parse(expression.getText()), "x",
                                Double.parseDouble(point.getText().strip()),
                                Double.parseDouble(limit.getText().strip()),
                                Double.parseDouble(epsilon.getText().strip()),
                                Double.parseDouble(delta.getText().strip()));
                        output.setText("δ = " + format(result.delta())
                                + "\nПроверено точек: " + result.samples()
                                + "\nМаксимальное |f(x)−L|: " + format(result.maxDeviation())
                                + "\nУсловие |f(x)−L| < ε: " + (result.satisfied() ? "выполняется" : "НАРУШЕНО")
                                + "\n\nЕсли условие нарушено, попробуйте меньшее δ или проверьте L.");
                    } catch (RuntimeException e) {
                        output.setText("Ошибка: " + e.getMessage());
                    }
                }),
                Ui.button("Подобрать δ", () -> {
                    try {
                        double found = Numeric.suggestDelta(Expr.parse(expression.getText()), "x",
                                Double.parseDouble(point.getText().strip()),
                                Double.parseDouble(limit.getText().strip()),
                                Double.parseDouble(epsilon.getText().strip()));
                        delta.setText(Double.toString(found));
                        output.setText("Подобрано δ = " + format(found)
                                + " для ε = " + epsilon.getText()
                                + "\nЭто эмпирическая граница: доказательство требует аналитической оценки.");
                    } catch (RuntimeException e) {
                        output.setText("Ошибка: " + e.getMessage());
                    }
                })), output);
        return card;
    }

    private Node graph() {
        TextField expression = MathWidgets.field("f(x)", "sin(x)/x");
        TextField from = MathWidgets.field("от", "-8");
        TextField to = MathWidgets.field("до", "8");
        FunctionPlot plot = new FunctionPlot(700, 360);
        VBox card = MathWidgets.card("График функции",
                "Ось и график строятся по реальным значениям; разрывы и неопределённые точки "
                        + "пропускаются, а не сглаживаются вымышленными значениями.");
        card.getChildren().addAll(new HBox(8, Ui.label("f", "small"), expression,
                        Ui.label("x от", "small"), from, Ui.label("до", "small"), to),
                MathWidgets.buttons(MathWidgets.run("Построить", () -> {
                    try {
                        Expr expr = Expr.parse(expression.getText());
                        double a = Double.parseDouble(from.getText().strip());
                        double b = Double.parseDouble(to.getText().strip());
                        plot.clear();
                        fitPlot(plot, expr, a, b);
                        plot.addFunction(expr, Color.web("#4cc2ff"), "f(x)");
                    } catch (RuntimeException e) {
                        plot.clear();
                    }
                })), plot);
        return card;
    }

    public enum Level {
        BASIC, ADVANCED
    }
}
