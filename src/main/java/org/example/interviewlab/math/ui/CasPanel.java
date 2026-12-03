package org.example.interviewlab.math.ui;

import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.example.interviewlab.math.core.LinearSystem;
import org.example.interviewlab.math.core.NonlinearSystem;
import org.example.interviewlab.math.engine.BuiltInMathEngine;
import org.example.interviewlab.math.engine.MathEngine;
import org.example.interviewlab.ui.Ui;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Symbolic/numeric CAS panel backed by the always-available built-in engine.
 */
public final class CasPanel {

    private final BuiltInMathEngine engine = new BuiltInMathEngine();
    private final Map<String, String> operations = new LinkedHashMap<>();

    public CasPanel() {
        operations.put("Упростить", "simplify");
        operations.put("Раскрыть скобки", "expand");
        operations.put("Производная", "derivative");
        operations.put("Интеграл", "integral");
        operations.put("Значение", "evaluate");
        operations.put("Тейлор", "taylor");
        operations.put("Решить уравнение", "solve");
    }

    public Node build() {
        TextField expression = MathWidgets.field("выражение или уравнение (для solve)",
                "sin(x)^2 + cos(x)^2");
        TextField variable = MathWidgets.field("переменная", "x");
        TextField point = MathWidgets.field("точка a", "0");
        TextField order = MathWidgets.field("порядок n", "5");
        ComboBox<String> operation = new ComboBox<>();
        operation.getItems().addAll(operations.keySet());
        operation.getSelectionModel().selectFirst();
        TextArea output = MathWidgets.output(12);
        TextArea history = MathWidgets.output(8);

        VBox card = MathWidgets.card("Computer Algebra System",
                "Встроенный движок работает офлайн. Он поддерживает документированный набор "
                        + "операций; если операция не поддерживается, выводится ошибка, а не "
                        + "фиктивный результат. Точные матричные вычисления — в Linear Algebra.");
        VBox systems = MathWidgets.card("Системы линейных уравнений",
                "Каждое уравнение — отдельная строка. Коэффициенты извлекаются по значениям "
                        + "функции, затем проверяется линейность; нелинейные системы явно отклоняются.");
        TextArea equations = MathWidgets.area(4, "x + y = 3\n2*x - y = 0");
        TextField variables = MathWidgets.field("переменные", "x,y");
        TextArea systemOutput = MathWidgets.output(6);
        systems.getChildren().addAll(equations,
                new HBox(8, Ui.label("переменные", "small"), variables),
                MathWidgets.buttons(MathWidgets.run("Решить систему", () -> {
                    try {
                        String[] names = variables.getText().split("[,;\\s]+");
                        java.util.List<String> variableList = java.util.Arrays.stream(names)
                                .filter(name -> !name.isBlank()).toList();
                        java.util.List<String> equationList = java.util.Arrays.stream(
                                        equations.getText().split("\\R"))
                                .filter(line -> !line.isBlank()).toList();
                        LinearSystem.Result result = LinearSystem.solve(equationList, variableList);
                        systemOutput.setText(result.note()
                                + (result.unique()
                                ? "\n\nПроверка: подставьте значения в исходные уравнения."
                                : "\n\nРешение не единственно или отсутствует."));
                    } catch (RuntimeException e) {
                        systemOutput.setText("Ошибка: " + e.getMessage());
                    }
                })), systemOutput);

        VBox nonlinear = MathWidgets.card("Нелинейная система 2×2 (Ньютон)",
                "Два уравнения и две переменные. Якобиан считается численно; метод Ньютона "
                        + "находит локальный корень и не гарантирует все решения.");
        TextArea nonlinearEquations = MathWidgets.area(3, "x^2 + y^2 = 4\ny = x");
        TextField startX = MathWidgets.field("x₀", "1");
        TextField startY = MathWidgets.field("y₀", "1");
        TextField nonlinearX = MathWidgets.field("переменная 1", "x");
        TextField nonlinearY = MathWidgets.field("переменная 2", "y");
        TextArea nonlinearOutput = MathWidgets.output(5);
        nonlinear.getChildren().addAll(nonlinearEquations,
                new HBox(8, Ui.label("x₀", "small"), startX, Ui.label("y₀", "small"), startY,
                        Ui.label("переменные", "small"), nonlinearX, nonlinearY),
                MathWidgets.buttons(MathWidgets.run("Решить нелинейную", () -> {
                    try {
                        NonlinearSystem.Result result = NonlinearSystem.solve(
                                NonlinearSystem.split(nonlinearEquations.getText()),
                                nonlinearX.getText().strip(), nonlinearY.getText().strip(),
                                Double.parseDouble(startX.getText().strip()),
                                Double.parseDouble(startY.getText().strip()), 1e-10, 50);
                        nonlinearOutput.setText("x ≈ " + result.x() + "\ny ≈ " + result.y()
                                + "\nНевязка: " + result.residual()
                                + "\nИтераций: " + result.iterations()
                                + "\nСходимость: " + result.converged()
                                + "\n" + result.note());
                    } catch (RuntimeException e) {
                        nonlinearOutput.setText("Ошибка: " + e.getMessage());
                    }
                })), nonlinearOutput);

        card.getChildren().addAll(
                new HBox(8, Ui.label("Операция", "small"), operation),
                new HBox(8, Ui.label("Выражение", "small"), expression),
                new HBox(8, Ui.label("var", "small"), variable, Ui.label("a", "small"), point,
                        Ui.label("n", "small"), order),
                MathWidgets.buttons(MathWidgets.run("Вычислить", () -> {
                    try {
                        String op = operations.get(operation.getValue());
                        Map<String, String> parameters = new java.util.LinkedHashMap<>();
                        parameters.put("variable", variable.getText().strip());
                        parameters.put("point", point.getText().strip());
                        parameters.put("order", order.getText().strip());
                        MathEngine.MathResult result = engine.evaluate(
                                new MathEngine.MathRequest(op, expression.getText().strip(), parameters));
                        output.setText(result.title() + ":\n" + result.output()
                                + "\n\nТочность: " + (result.exact() ? "символьная/точная" : "численная")
                                + (result.note().isBlank() ? "" : "\nПримечание: " + result.note())
                                + "\nДвижок: " + engine.getName());
                        history.setText(operation.getValue() + ": " + expression.getText() + "\n"
                                + result.output() + "\n\n" + history.getText());
                    } catch (RuntimeException e) {
                        output.setText("Ошибка: " + e.getMessage());
                    }
                })),
                Ui.label("Результат", "h3"), output,
                Ui.label("История", "h3"), history,
                systems,
                nonlinear,
                Ui.label("Ограничения: нет полноценного интегрирования общего вида, "
                                + "тригонометрических тождеств и работы с произвольными системами. "
                                + "Для символьного интегрирования подключается SageMath (опционально).",
                        "warn-text", "small"));
        return MathWidgets.scroll(MathWidgets.page("Formula Explorer / CAS",
                "Символьные преобразования и численные значения с явным разделением точного "
                        + "и приближённого.", card));
    }
}
