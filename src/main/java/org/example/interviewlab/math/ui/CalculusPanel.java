package org.example.interviewlab.math.ui;

import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import org.example.interviewlab.math.core.*;
import org.example.interviewlab.ui.Ui;

import java.util.Locale;
import java.util.Map;

/**
 * Definite, multiple and line integrals with explicitly numerical results.
 */
public final class CalculusPanel {

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.8g", value);
    }

    public Node build() {
        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getTabs().addAll(new Tab("Определённый интеграл", single()),
                new Tab("Кратные интегралы", multiple()),
                new Tab("Криволинейный интеграл", line()),
                new Tab("Порядок интегрирования", order()),
                new Tab("Частные производные", partial()),
                new Tab("Поверхностные интегралы", surface()),
                new Tab("Параметрическая поверхность", parametricSurface()),
                new Tab("Поверхность z=f(x,y)", surfacePlot()),
                new Tab("Градиентный спуск", optimization()),
                new Tab("Поток и теоремы", flux()));
        return MathWidgets.scroll(MathWidgets.page("Integral Calculus",
                "Численное интегрирование реальных выражений: Симпсон, трапеции, двойной интеграл "
                        + "по прямоугольнику и работа векторного поля вдоль отрезка/окружности. "
                        + "Все результаты помечены как приближённые.", tabs));
    }

    private Node single() {
        TextField expression = MathWidgets.field("f(x)", "x^2");
        TextField from = MathWidgets.field("a", "0");
        TextField to = MathWidgets.field("b", "1");
        TextField intervals = MathWidgets.field("интервалов", "200");
        TextArea output = MathWidgets.output(9);
        FunctionPlot plot = new FunctionPlot(680, 300);
        VBox card = MathWidgets.card("Площадь под графиком",
                "Метод Симпсона требует чётного числа интервалов; при нечётном оно увеличивается на 1. "
                        + "Оценка погрешности сравнивает 64 и 4096 интервалов.");
        HBox row = new HBox(8, Ui.label("f", "small"), expression, Ui.label("a", "small"), from,
                Ui.label("b", "small"), to, Ui.label("n", "small"), intervals);
        card.getChildren().addAll(row, MathWidgets.buttons(MathWidgets.run("Вычислить", () -> {
            try {
                Expr expr = Expr.parse(expression.getText());
                double a = Double.parseDouble(from.getText().strip());
                double b = Double.parseDouble(to.getText().strip());
                int n = Integer.parseInt(intervals.getText().strip());
                double simpson = Numeric.integrateSimpson(expr, "x", a, b, n);
                double trapezoid = Numeric.integrateTrapezoid(expr, "x", a, b, n);
                double[] adaptive = Numeric.adaptivelyIntegrate(expr, "x", a, b);
                output.setText("∫ f(x) dx ≈ " + format(simpson) + "\n"
                        + "Метод: Симпсон, интервалов " + (n % 2 == 0 ? n : n + 1) + "\n"
                        + "Трапеции: " + format(trapezoid) + "\n"
                        + "Адаптивная проверка: " + format(adaptive[0])
                        + " при " + (long) adaptive[1] + " интервалах\n"
                        + "Оценка |I₂₀₄₈ − I₆₄|: " + format(adaptive[2]) + "\n"
                        + "Результат приближённый; для разрывной подынтегральной функции метод может "
                        + "дать неверную оценку.");
                plot.clear();
                plot.setRange(a, b, 0, Math.max(1, Math.abs(simpson)) * 1.25);
                plot.addArea(expr, a, b, Color.web("#4cc2ff", 0.25));
                plot.addFunction(expr, Color.web("#4cc2ff"), "f(x)");
            } catch (RuntimeException e) {
                output.setText("Ошибка: " + e.getMessage());
            }
        })), output, plot);
        return card;
    }

    private Node multiple() {
        TextField function = MathWidgets.field("f(x,y)", "x*y");
        TextField x0 = MathWidgets.field("x от", "0");
        TextField x1 = MathWidgets.field("x до", "1");
        TextField y0 = MathWidgets.field("y от", "0");
        TextField y1 = MathWidgets.field("y до", "1");
        TextField steps = MathWidgets.field("шагов", "80");
        TextArea output = MathWidgets.output(6);
        VBox card = MathWidgets.card("Двойной интеграл по прямоугольнику",
                "Средняя точка ячейки. Для сложных областей и изменения порядка интегрирования "
                        + "нужны пределы, зависящие от переменной; здесь поддерживается прямоугольник.");
        HBox row = new HBox(8, Ui.label("f", "small"), function,
                Ui.label("x", "small"), x0, x1, Ui.label("y", "small"), y0, y1,
                Ui.label("n", "small"), steps);
        card.getChildren().addAll(row, MathWidgets.buttons(MathWidgets.run("Вычислить", () -> {
            try {
                Expr expr = Expr.parse(function.getText());
                double ax = Double.parseDouble(x0.getText().strip());
                double bx = Double.parseDouble(x1.getText().strip());
                double ay = Double.parseDouble(y0.getText().strip());
                double by = Double.parseDouble(y1.getText().strip());
                int n = Integer.parseInt(steps.getText().strip());
                double hx = (bx - ax) / n;
                double hy = (by - ay) / n;
                double sum = 0;
                for (int i = 0; i < n; i++) {
                    for (int j = 0; j < n; j++) {
                        double x = ax + (i + 0.5) * hx;
                        double y = ay + (j + 0.5) * hy;
                        sum += expr.eval(Map.of("x", x, "y", y));
                    }
                }
                output.setText("∬ f(x,y) dx dy ≈ " + format(sum * hx * hy)
                        + "\nЯчеек: " + n + "×" + n
                        + "\nМетод: средняя точка (второй порядок).\n"
                        + "Погрешность не оценивается автоматически; увеличьте n для проверки.");
            } catch (RuntimeException e) {
                output.setText("Ошибка: " + e.getMessage());
            }
        })), output);
        return card;
    }

    private Node line() {
        TextField p = MathWidgets.field("P(x,y)", "x");
        TextField q = MathWidgets.field("Q(x,y)", "y");
        TextField x0 = MathWidgets.field("x₀", "0");
        TextField y0 = MathWidgets.field("y₀", "0");
        TextField x1 = MathWidgets.field("x₁", "1");
        TextField y1 = MathWidgets.field("y₁", "1");
        ComboBox<String> kind = new ComboBox<>();
        kind.getItems().addAll("Отрезок", "Окружность единичного радиуса");
        kind.getSelectionModel().selectFirst();
        TextField steps = MathWidgets.field("шагов", "400");
        TextArea output = MathWidgets.output(7);
        VBox card = MathWidgets.card("Работа поля P dx + Q dy",
                "Отрезок параметризуется x=x₀+(x₁−x₀)t, y=y₀+(y₁−y₀)t; окружность — "
                        + "x=cos t, y=sin t. Интеграл считается численно по t.");
        HBox fieldRow = new HBox(8, Ui.label("P", "small"), p, Ui.label("Q", "small"), q);
        HBox curveRow = new HBox(8, kind, Ui.label("x₀", "small"), x0, Ui.label("y₀", "small"), y0,
                Ui.label("x₁", "small"), x1, Ui.label("y₁", "small"), y1,
                Ui.label("n", "small"), steps);
        card.getChildren().addAll(fieldRow, curveRow, MathWidgets.buttons(MathWidgets.run("Вычислить", () -> {
            try {
                Expr px = Expr.parse(p.getText());
                Expr qy = Expr.parse(q.getText());
                int n = Integer.parseInt(steps.getText().strip());
                double integral = 0;
                if (kind.getValue().startsWith("Окружность")) {
                    for (int i = 0; i < n; i++) {
                        double t = 2 * Math.PI * (i + 0.5) / n;
                        double x = Math.cos(t);
                        double y = Math.sin(t);
                        double dx = -Math.sin(t) * 2 * Math.PI / n;
                        double dy = Math.cos(t) * 2 * Math.PI / n;
                        integral += px.eval(Map.of("x", x, "y", y)) * dx
                                + qy.eval(Map.of("x", x, "y", y)) * dy;
                    }
                } else {
                    double ax = Double.parseDouble(x0.getText().strip());
                    double ay = Double.parseDouble(y0.getText().strip());
                    double bx = Double.parseDouble(x1.getText().strip());
                    double by = Double.parseDouble(y1.getText().strip());
                    for (int i = 0; i < n; i++) {
                        double t = (i + 0.5) / n;
                        double x = ax + (bx - ax) * t;
                        double y = ay + (by - ay) * t;
                        double dx = (bx - ax) / n;
                        double dy = (by - ay) / n;
                        integral += px.eval(Map.of("x", x, "y", y)) * dx
                                + qy.eval(Map.of("x", x, "y", y)) * dy;
                    }
                }
                output.setText("∫ P dx + Q dy ≈ " + format(integral)
                        + "\nКонтур: " + kind.getValue()
                        + "\nМетод: средняя точка по параметру t, n=" + n
                        + "\nПриближённый результат; направление обхода влияет на знак.");
            } catch (RuntimeException e) {
                output.setText("Ошибка: " + e.getMessage());
            }
        })), output);
        return card;
    }

    private Node partial() {
        TextField function = MathWidgets.field("f(x,y)", "x^2*y + sin(x)");
        TextField xField = MathWidgets.field("x₀", "1");
        TextField yField = MathWidgets.field("y₀", "2");
        TextField angle = MathWidgets.field("угол, °", "45");
        TextArea output = MathWidgets.output(9);
        VBox card = MathWidgets.card("Частные производные и градиент",
                "Центральная разность по каждой переменной. Градиент указывает направление "
                        + "наибольшего роста; производная по направлению — скалярное произведение "
                        + "градиента и единичного вектора.");
        HBox row = new HBox(8, Ui.label("f", "small"), function,
                Ui.label("x₀", "small"), xField, Ui.label("y₀", "small"), yField,
                Ui.label("α°", "small"), angle);
        card.getChildren().addAll(row, MathWidgets.buttons(MathWidgets.run("Вычислить", () -> {
            try {
                Expr f = Expr.parse(function.getText());
                double x = Double.parseDouble(xField.getText().strip());
                double y = Double.parseDouble(yField.getText().strip());
                double degrees = Double.parseDouble(angle.getText().strip());
                double[] gradient = Numeric.gradient(f, "x", "y", x, y);
                double radians = Math.toRadians(degrees);
                double directional = gradient[0] * Math.cos(radians)
                        + gradient[1] * Math.sin(radians);
                output.setText("f(" + x + ", " + y + ") = " + format(f.eval(Map.of("x", x, "y", y)))
                        + "\n∂f/∂x ≈ " + format(gradient[0])
                        + "\n∂f/∂y ≈ " + format(gradient[1])
                        + "\n|∇f| ≈ " + format(Math.hypot(gradient[0], gradient[1]))
                        + "\nD_α f ≈ " + format(directional) + " при α=" + degrees + "°"
                        + "\n\nЧисленный результат; шаг выбирается от масштаба координат. "
                        + "Для разрывных производных оценка может быть неточной.");
            } catch (RuntimeException e) {
                output.setText("Ошибка: " + e.getMessage());
            }
        })), output);
        return card;
    }

    private Node parametricSurface() {
        TextField xExpr = MathWidgets.field("x(u,v)", "2*sin(u)*cos(v)");
        TextField yExpr = MathWidgets.field("y(u,v)", "2*sin(u)*sin(v)");
        TextField zExpr = MathWidgets.field("z(u,v)", "2*cos(u)");
        TextField density = MathWidgets.field("f(x,y,z)", "1");
        TextField p = MathWidgets.field("P(x,y,z)", "-y");
        TextField q = MathWidgets.field("Q(x,y,z)", "x");
        TextField r = MathWidgets.field("R(x,y,z)", "0");
        TextField u0 = MathWidgets.field("u₀", "0");
        TextField u1 = MathWidgets.field("u₁", "3.14159265");
        TextField v0 = MathWidgets.field("v₀", "0");
        TextField v1 = MathWidgets.field("v₁", "6.2831853");
        TextField steps = MathWidgets.field("шагов", "80");
        TextArea output = MathWidgets.output(8);
        VBox card = MathWidgets.card("Скалярный интеграл по параметрической поверхности",
                "r(u,v) = (x(u,v), y(u,v), z(u,v)); dS = |r_u × r_v| du dv. "
                        + "Производные считаются центральными разностями. Проверка: сфера R=2 "
                        + "при f=1 даёт 16π.");
        card.getChildren().addAll(
                new HBox(8, Ui.label("x", "small"), xExpr, Ui.label("y", "small"), yExpr,
                        Ui.label("z", "small"), zExpr),
                new HBox(8, Ui.label("f", "small"), density),
                new HBox(8, Ui.label("P", "small"), p, Ui.label("Q", "small"), q,
                        Ui.label("R", "small"), r),
                new HBox(8, Ui.label("u", "small"), u0, u1, Ui.label("v", "small"), v0, v1,
                        Ui.label("n", "small"), steps),
                MathWidgets.buttons(MathWidgets.run("Вычислить", () -> {
                            try {
                                double value = Numeric.integrateParametricSurface(
                                        Expr.parse(xExpr.getText()), Expr.parse(yExpr.getText()),
                                        Expr.parse(zExpr.getText()), Expr.parse(density.getText()),
                                        Double.parseDouble(u0.getText().strip()),
                                        Double.parseDouble(u1.getText().strip()),
                                        Double.parseDouble(v0.getText().strip()),
                                        Double.parseDouble(v1.getText().strip()),
                                        Integer.parseInt(steps.getText().strip()));
                                output.setText("∬ f dS ≈ " + format(value)
                                        + "\nПоверхность: r(u,v), параметры u∈["
                                        + u0.getText() + ", " + u1.getText() + "], v∈["
                                        + v0.getText() + ", " + v1.getText() + "]"
                                        + "\nЭлемент площади: |r_u × r_v| du dv"
                                        + "\nЧисленный результат; для самопересекающейся поверхности "
                                        + "параметризация должна быть инъективной.");
                            } catch (RuntimeException e) {
                                output.setText("Ошибка: " + e.getMessage());
                            }
                        }),
                        Ui.button("Стокс по поверхности", () -> {
                            try {
                                VectorCalculus.StokesResult result = VectorCalculus.stokesParametric(
                                        Expr.parse(p.getText()), Expr.parse(q.getText()),
                                        Expr.parse(r.getText()),
                                        Expr.parse(xExpr.getText()), Expr.parse(yExpr.getText()),
                                        Expr.parse(zExpr.getText()),
                                        Double.parseDouble(u0.getText().strip()),
                                        Double.parseDouble(u1.getText().strip()),
                                        Double.parseDouble(v0.getText().strip()),
                                        Double.parseDouble(v1.getText().strip()),
                                        Integer.parseInt(steps.getText().strip()));
                                output.setText("Стокс на параметрической поверхности:\n"
                                        + "поток rot F ≈ " + format(result.curlFlux())
                                        + "\nциркуляция ≈ " + format(result.circulation())
                                        + "\n|разница| ≈ " + format(Math.abs(
                                        result.curlFlux() - result.circulation()))
                                        + "\nОриентация согласована с r_u × r_v.");
                            } catch (RuntimeException e) {
                                output.setText("Ошибка: " + e.getMessage());
                            }
                        }),
                        Ui.button("Поток через поверхность", () -> {
                            try {
                                double value = VectorCalculus.fluxParametric(
                                        Expr.parse(p.getText()), Expr.parse(q.getText()),
                                        Expr.parse(r.getText()),
                                        Expr.parse(xExpr.getText()), Expr.parse(yExpr.getText()),
                                        Expr.parse(zExpr.getText()),
                                        Double.parseDouble(u0.getText().strip()),
                                        Double.parseDouble(u1.getText().strip()),
                                        Double.parseDouble(v0.getText().strip()),
                                        Double.parseDouble(v1.getText().strip()),
                                        Integer.parseInt(steps.getText().strip()));
                                output.setText("∬ F·(r_u × r_v) du dv ≈ " + format(value)
                                        + "\nНормаль: r_u × r_v; направление зависит от "
                                        + "порядка параметров.");
                            } catch (RuntimeException e) {
                                output.setText("Ошибка: " + e.getMessage());
                            }
                        }),
                        Ui.button("Гаусс (замкнутая)", () -> {
                            try {
                                VectorCalculus.GaussResult result =
                                        VectorCalculus.gaussParametric(
                                                Expr.parse(p.getText()), Expr.parse(q.getText()),
                                                Expr.parse(r.getText()),
                                                Expr.parse(xExpr.getText()),
                                                Expr.parse(yExpr.getText()),
                                                Expr.parse(zExpr.getText()),
                                                Double.parseDouble(u0.getText().strip()),
                                                Double.parseDouble(u1.getText().strip()),
                                                Double.parseDouble(v0.getText().strip()),
                                                Double.parseDouble(v1.getText().strip()),
                                                Integer.parseInt(steps.getText().strip()));
                                output.setText("Гаусс (замкнутая поверхность):\n"
                                        + "поток F·n dS ≈ " + format(result.flux())
                                        + "\n∫∫∫ div F dV ≈ " + format(result.divergenceIntegral())
                                        + "\nОбъём (тетраэдры) ≈ " + format(result.volume())
                                        + "\n|разница| ≈ " + format(Math.abs(result.difference()))
                                        + "\n\nПредусловие: поверхность замкнута и звездна "
                                        + "относительно центроида; это численная проверка, "
                                        + "а не доказательство для произвольной поверхности.");
                            } catch (RuntimeException e) {
                                output.setText("Ошибка: " + e.getMessage());
                            }
                        })), output);
        return card;
    }

    private Node surfacePlot() {
        TextField function = MathWidgets.field("f(x,y)", "sin(x)*cos(y)");
        TextField x0 = MathWidgets.field("x от", "-3.14159");
        TextField x1 = MathWidgets.field("x до", "3.14159");
        TextField y0 = MathWidgets.field("y от", "-3.14159");
        TextField y1 = MathWidgets.field("y до", "3.14159");
        TextField steps = MathWidgets.field("сетка", "60");
        SurfacePlot plot = new SurfacePlot(680, 340);
        VBox card = MathWidgets.card("Поверхность функции двух переменных",
                "Цветовая карта высот z=f(x,y): синий — минимум, красный — максимум. "
                        + "Сетка дискретная; это визуализация вычисленных значений, а не "
                        + "символьный анализ поверхности.");
        card.getChildren().addAll(new HBox(8, Ui.label("f", "small"), function,
                        Ui.label("x", "small"), x0, x1, Ui.label("y", "small"), y0, y1,
                        Ui.label("n", "small"), steps),
                MathWidgets.buttons(MathWidgets.run("Построить", () -> {
                    try {
                        plot.plot(Expr.parse(function.getText()),
                                Double.parseDouble(x0.getText().strip()),
                                Double.parseDouble(x1.getText().strip()),
                                Double.parseDouble(y0.getText().strip()),
                                Double.parseDouble(y1.getText().strip()),
                                Integer.parseInt(steps.getText().strip()));
                    } catch (RuntimeException e) {
                        plot.draw();
                    }
                })), plot,
                Ui.label("Для поверхности с особенностями часть ячеек может быть пустой; "
                        + "увеличьте сетку, чтобы увидеть структуру.", "muted", "small"));
        return card;
    }

    private Node optimization() {
        TextField function = MathWidgets.field("f(x,y)", "(x-1)^2 + (y-2)^2");
        TextField x0 = MathWidgets.field("x₀", "0");
        TextField y0 = MathWidgets.field("y₀", "0");
        TextField rate = MathWidgets.field("learning rate", "0.1");
        TextField iterations = MathWidgets.field("итераций", "200");
        TextArea output = MathWidgets.output(10);
        VBox card = MathWidgets.card("Градиентный спуск",
                "Численный градиент и шаг x ← x − α∇f. Метод не гарантирует глобальный минимум: "
                        + "результат зависит от старта, шага и формы функции.");
        card.getChildren().addAll(new HBox(8, Ui.label("f", "small"), function,
                        Ui.label("x₀", "small"), x0, Ui.label("y₀", "small"), y0,
                        Ui.label("α", "small"), rate, Ui.label("n", "small"), iterations),
                MathWidgets.buttons(MathWidgets.run("Запустить", () -> {
                    try {
                        Optimization.Result result = Optimization.gradientDescent(
                                Expr.parse(function.getText()),
                                Double.parseDouble(x0.getText().strip()),
                                Double.parseDouble(y0.getText().strip()),
                                Double.parseDouble(rate.getText().strip()),
                                Integer.parseInt(iterations.getText().strip()));
                        StringBuilder path = new StringBuilder();
                        int from = Math.max(0, result.path().size() - 5);
                        for (int i = from; i < result.path().size(); i++) {
                            Optimization.Step step = result.path().get(i);
                            path.append(i + 1).append(": (")
                                    .append(format(step.x())).append(", ")
                                    .append(format(step.y())).append("), f=")
                                    .append(format(step.value())).append(", |∇f|=")
                                    .append(format(step.gradientNorm())).append('\n');
                        }
                        output.setText("x* ≈ (" + format(result.x()) + ", " + format(result.y()) + ")\n"
                                + "f(x*) ≈ " + format(result.value()) + "\n"
                                + "Итераций: " + result.iterations()
                                + "\nСходимость по |∇f|: " + result.converged()
                                + "\n\nПоследние шаги:\n" + path
                                + "\nПроверьте результат: это локальный минимум, не обязательно глобальный.");
                    } catch (RuntimeException e) {
                        output.setText("Ошибка: " + e.getMessage());
                    }
                })), output);
        return card;
    }

    private Node flux() {
        TextField p = MathWidgets.field("P(x,y,z)", "x");
        TextField q = MathWidgets.field("Q(x,y,z)", "y");
        TextField r = MathWidgets.field("R(x,y,z)", "z");
        TextField radius = MathWidgets.field("R", "2");
        TextField height = MathWidgets.field("H", "2");
        TextField steps = MathWidgets.field("шагов", "80");
        TextField x0 = MathWidgets.field("x", "1");
        TextField y0 = MathWidgets.field("y", "2");
        TextField z0 = MathWidgets.field("z", "3");
        ComboBox<String> kind = new ComboBox<>();
        kind.getItems().addAll("Сфера", "Боковая поверхность цилиндра");
        kind.getSelectionModel().selectFirst();
        TextArea output = MathWidgets.output(12);
        VBox card = MathWidgets.card("Поток векторного поля",
                "Поток ∬ F·n dS через сферу или боковую поверхность цилиндра. "
                        + "Дивергенция и ротор считаются численно. Теорема Гаусса проверяется "
                        + "только на примерах; общего доказательства приложение не выполняет.");
        card.getChildren().addAll(
                new HBox(8, Ui.label("P", "small"), p, Ui.label("Q", "small"), q,
                        Ui.label("R", "small"), r),
                new HBox(8, kind, Ui.label("R", "small"), radius,
                        Ui.label("H", "small"), height, Ui.label("n", "small"), steps),
                new HBox(8, Ui.label("точка", "small"), x0, y0, z0),
                MathWidgets.buttons(
                        MathWidgets.run("Поток", () -> {
                            try {
                                Expr px = Expr.parse(p.getText());
                                Expr qy = Expr.parse(q.getText());
                                Expr rz = Expr.parse(r.getText());
                                double rr = Double.parseDouble(radius.getText().strip());
                                double hh = Double.parseDouble(height.getText().strip());
                                int n = Integer.parseInt(steps.getText().strip());
                                double value = kind.getValue().startsWith("Сфера")
                                        ? VectorCalculus.fluxSphere(px, qy, rz, rr, n)
                                        : VectorCalculus.fluxCylinder(px, qy, rz, rr, hh, n);
                                output.setText("∬ F·n dS ≈ " + format(value)
                                        + "\nПоверхность: " + kind.getValue()
                                        + "\nНаправление нормали: наружу"
                                        + "\n\nЧисленный поток; для замкнутой поверхности "
                                        + "сравните с интегралом дивергенции по объёму.");
                            } catch (RuntimeException e) {
                                output.setText("Ошибка: " + e.getMessage());
                            }
                        }),
                        Ui.button("Дивергенция", () -> {
                            try {
                                double div = VectorCalculus.divergence(Expr.parse(p.getText()),
                                        Expr.parse(q.getText()), Expr.parse(r.getText()),
                                        Double.parseDouble(x0.getText().strip()),
                                        Double.parseDouble(y0.getText().strip()),
                                        Double.parseDouble(z0.getText().strip()));
                                output.setText("div F ≈ " + format(div)
                                        + "\nТочка: (" + x0.getText() + ", " + y0.getText()
                                        + ", " + z0.getText() + ")"
                                        + "\nДивергенция — скалярная мера источника/стока.");
                            } catch (RuntimeException e) {
                                output.setText("Ошибка: " + e.getMessage());
                            }
                        }),
                        Ui.button("Проверить Гаусса", () -> {
                            try {
                                Expr px = Expr.parse(p.getText());
                                Expr qy = Expr.parse(q.getText());
                                Expr rz = Expr.parse(r.getText());
                                double rr = Double.parseDouble(radius.getText().strip());
                                int n = Integer.parseInt(steps.getText().strip());
                                Expr divergence = Expr.add(Expr.add(
                                                Symbolic.derivative(px, "x"),
                                                Symbolic.derivative(qy, "y")),
                                        Symbolic.derivative(rz, "z"));
                                double flux = VectorCalculus.fluxSphere(px, qy, rz, rr, n);
                                double volume = VectorCalculus.divergenceIntegralSphere(
                                        divergence, rr, Math.min(n, 60));
                                output.setText("Гаусс (шар R=" + rr + "):\n"
                                        + "поток F·n dS ≈ " + format(flux) + "\n"
                                        + "∫∫∫ div F dV ≈ " + format(volume) + "\n"
                                        + "|разница| ≈ " + format(Math.abs(flux - volume)) + "\n"
                                        + "div F = " + divergence.toText() + "\n\n"
                                        + "Обе величины численные; совпадение проверяет теорему "
                                        + "на этом поле, а не доказывает её.");
                            } catch (RuntimeException e) {
                                output.setText("Ошибка: " + e.getMessage());
                            }
                        }),
                        Ui.button("Проверить Стокса", () -> {
                            try {
                                Expr px = Expr.parse(p.getText());
                                Expr qy = Expr.parse(q.getText());
                                Expr rz = Expr.parse(r.getText());
                                double rr = Double.parseDouble(radius.getText().strip());
                                int n = Integer.parseInt(steps.getText().strip());
                                VectorCalculus.StokesResult stokes = VectorCalculus.stokesDisk(
                                        px, qy, rz, rr, n);
                                output.setText("Стокс/Грин (диск z=0, R=" + rr + "):\n"
                                        + "циркуляция ∮ F·dr ≈ " + format(stokes.circulation()) + "\n"
                                        + "поток rot F через диск ≈ " + format(stokes.curlFlux()) + "\n"
                                        + "|разница| ≈ " + format(Math.abs(
                                        stokes.circulation() - stokes.curlFlux())) + "\n\n"
                                        + "Проверка на плоском диске; для произвольной поверхности "
                                        + "нужна параметризация и нормаль.");
                            } catch (RuntimeException e) {
                                output.setText("Ошибка: " + e.getMessage());
                            }
                        }),
                        Ui.button("Ротор", () -> {
                            try {
                                double[] curl = VectorCalculus.curl(Expr.parse(p.getText()),
                                        Expr.parse(q.getText()), Expr.parse(r.getText()),
                                        Double.parseDouble(x0.getText().strip()),
                                        Double.parseDouble(y0.getText().strip()),
                                        Double.parseDouble(z0.getText().strip()));
                                output.setText("rot F ≈ (" + format(curl[0]) + ", "
                                        + format(curl[1]) + ", " + format(curl[2]) + ")"
                                        + "\nРотор — векторная мера вращения поля.");
                            } catch (RuntimeException e) {
                                output.setText("Ошибка: " + e.getMessage());
                            }
                        })),
                output);
        return card;
    }

    private Node surface() {
        ComboBox<String> kind = new ComboBox<>();
        kind.getItems().addAll("Сфера", "Боковая поверхность цилиндра");
        kind.getSelectionModel().selectFirst();
        TextField function = MathWidgets.field("f(x,y,z)", "1");
        TextField radius = MathWidgets.field("R", "2");
        TextField height = MathWidgets.field("H", "2");
        TextField steps = MathWidgets.field("шагов", "80");
        TextArea output = MathWidgets.output(9);
        VBox card = MathWidgets.card("Скалярный поверхностный интеграл",
                "Сфера: dS = R² sinθ dθ dφ. Цилиндр: боковая поверхность, dS = R dφ dz; "
                        + "торцы не включены. Это численный скалярный интеграл, а не поток "
                        + "векторного поля.");
        card.getChildren().addAll(new HBox(8, kind, Ui.label("f", "small"), function,
                        Ui.label("R", "small"), radius, Ui.label("H", "small"), height,
                        Ui.label("n", "small"), steps),
                MathWidgets.buttons(MathWidgets.run("Вычислить", () -> {
                    try {
                        Expr f = Expr.parse(function.getText());
                        double r = Double.parseDouble(radius.getText().strip());
                        double h = Double.parseDouble(height.getText().strip());
                        int n = Integer.parseInt(steps.getText().strip());
                        double value = kind.getValue().startsWith("Сфера")
                                ? Numeric.integrateSphereSurface(f, r, n)
                                : Numeric.integrateCylinderSurface(f, r, h, n);
                        output.setText("∬ f dS ≈ " + format(value)
                                + "\nПоверхность: " + kind.getValue()
                                + "\nПараметры: R=" + r + (kind.getValue().startsWith("Сфера")
                                ? "" : ", H=" + h)
                                + "\nМетод: средняя точка по параметрам, n=" + n
                                + "\nПроверка f=1: площадь сферы 4πR² или боковой поверхности 2πRH.");
                    } catch (RuntimeException e) {
                        output.setText("Ошибка: " + e.getMessage());
                    }
                })), output);
        return card;
    }

    private Node order() {
        TextField function = MathWidgets.field("f(x,y)", "x*y");
        TextField steps = MathWidgets.field("шагов", "300");
        TextArea output = MathWidgets.output(10);
        VBox card = MathWidgets.card("Смена порядка интегрирования",
                "Демонстрационная треугольная область 0 ≤ y ≤ x ≤ 1. Исходный порядок: "
                        + "∫₀¹ dx ∫₀ˣ dy; обратный: ∫₀¹ dy ∫_y¹ dx. Для прямоугольника порядок "
                        + "меняется тривиально; для сложных криволинейных областей нужен анализ границ.");
        card.getChildren().addAll(new HBox(8, Ui.label("f(x,y)", "small"), function,
                        Ui.label("n", "small"), steps),
                MathWidgets.buttons(MathWidgets.run("Сравнить", () -> {
                    try {
                        Expr f = Expr.parse(function.getText());
                        int n = Integer.parseInt(steps.getText().strip());
                        double first = Numeric.integrateRegion(f, "x", "y", 0, 1,
                                Expr.num(0), Expr.var("x"), n);
                        double second = Numeric.integrateRegion(f, "y", "x", 0, 1,
                                Expr.var("y"), Expr.num(1), n);
                        output.setText("Область: 0 ≤ y ≤ x ≤ 1\n"
                                + "Порядок dy dx: " + format(first) + "\n"
                                + "Порядок dx dy: " + format(second) + "\n"
                                + "Разница: " + format(Math.abs(first - second)) + "\n"
                                + "Оба значения получены методом средней точки; при гладкой f "
                                + "они должны совпадать с точностью дискретизации.\n"
                                + "Для области с переменными границами обратный порядок требует "
                                + "решения неравенств, а не простой перестановки пределов.");
                    } catch (RuntimeException e) {
                        output.setText("Ошибка: " + e.getMessage());
                    }
                })), output);
        return card;
    }
}
