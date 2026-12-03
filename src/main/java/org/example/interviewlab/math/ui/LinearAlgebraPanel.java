package org.example.interviewlab.math.ui;

import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.example.interviewlab.math.core.*;
import org.example.interviewlab.ui.Ui;

/**
 * Interactive linear algebra and matrix computations with exact rational arithmetic.
 */
public final class LinearAlgebraPanel {

    private final TextArea a = MathWidgets.area(3, "1 2\n3 4");
    private final TextArea b = MathWidgets.area(3, "5 6\n7 8");
    private final TextArea vector = MathWidgets.area(2, "5\n10");
    private final TextArea output = MathWidgets.output(7);
    private final TextArea steps = MathWidgets.output(7);
    private final TextArea complexMatrix = MathWidgets.area(3, "2 1+i\n1-i 3");
    private final TextArea complexVector = MathWidgets.area(2, "1\ni");
    private final TextArea complexOutput = MathWidgets.output(8);
    private final TextArea doubleMatrix = MathWidgets.area(4, "2 1\n1 2");
    private final TextArea spectralOutput = MathWidgets.output(12);

    private static Complex parseComplex(TextField re, TextField im) {
        return new Complex(Double.parseDouble(re.getText().strip()),
                Double.parseDouble(im.getText().strip()));
    }

    private static String format(double value) {
        return String.format(java.util.Locale.ROOT, "%.6g", value);
    }

    private static String firstLines(String text, int count) {
        if (text == null || text.isBlank()) {
            return "Результат появится здесь";
        }
        return text.lines().filter(line -> !line.isBlank()).limit(count)
                .reduce((left, right) -> left + "\n" + right)
                .orElse("Готово");
    }

    private static RMatrix parse(TextArea area) {
        return RMatrix.parse(area.getText());
    }

    private static Complex[] parseVector(String text) {
        String[] lines = text.strip().split("\\R");
        Complex[] values = new Complex[lines.length];
        for (int i = 0; i < lines.length; i++) {
            values[i] = ComplexMatrix.parseComplex(lines[i].strip());
        }
        return values;
    }

    public Node build() {
        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getTabs().addAll(new Tab("Матрицы", matrices()), new Tab("Определитель", determinant()),
                new Tab("Эрмитовы формы", hermitian()), new Tab("QR / спектр", spectral()),
                new Tab("Комплексные числа", complexNumbers()));
        VBox page = MathWidgets.page("Linear Algebra / Matrix Lab",
                "Точные рациональные матрицы: умножение, транспонирование, определитель через миноры, "
                        + "обратная матрица, ранг и решение систем. QR и симметричный спектр — "
                        + "численные методы с проверкой невязки.",
                tabs);
        return MathWidgets.scroll(page);
    }

    private Node complexNumbers() {
        TextField re1 = MathWidgets.field("Re z₁", "3");
        TextField im1 = MathWidgets.field("Im z₁", "4");
        TextField re2 = MathWidgets.field("Re z₂", "1");
        TextField im2 = MathWidgets.field("Im z₂", "-2");
        TextArea output = MathWidgets.output(9);
        TextField contourFunction = MathWidgets.field("f(z)", "1/z");
        TextField centerRe = MathWidgets.field("Re центра", "0");
        TextField centerIm = MathWidgets.field("Im центра", "0");
        TextField radius = MathWidgets.field("радиус", "1");
        TextField steps = MathWidgets.field("шагов", "400");
        TextArea contourOutput = MathWidgets.output(6);
        VBox card = MathWidgets.card("Комплексные числа",
                "z = a + bi. Показаны арифметика, сопряжение, модуль, аргумент и полярная форма. "
                        + "Деление проверяется через z₁/z₂ · z₂ = z₁.");
        card.getChildren().addAll(
                new HBox(8, Ui.label("z₁", "small"), re1, Ui.label("+ i·", "small"), im1,
                        Ui.label("z₂", "small"), re2, Ui.label("+ i·", "small"), im2),
                MathWidgets.buttons(
                        MathWidgets.run("Сложить", () -> complexAction(re1, im1, re2, im2,
                                (a, b) -> a.add(b), "z₁ + z₂", output)),
                        Ui.button("Вычесть", () -> complexAction(re1, im1, re2, im2,
                                (a, b) -> a.subtract(b), "z₁ − z₂", output)),
                        Ui.button("Умножить", () -> complexAction(re1, im1, re2, im2,
                                (a, b) -> a.multiply(b), "z₁ · z₂", output)),
                        Ui.button("Разделить", () -> complexAction(re1, im1, re2, im2,
                                (a, b) -> a.divide(b), "z₁ / z₂", output)),
                        Ui.button("Сопряжение z₁", () -> {
                            try {
                                Complex z = parseComplex(re1, im1);
                                output.setText("z̄₁ = " + z.conjugate()
                                        + "\n|z₁| = " + format(z.abs())
                                        + "\narg z₁ = " + format(Math.toDegrees(z.arg())) + "°");
                            } catch (RuntimeException e) {
                                output.setText("Ошибка: " + e.getMessage());
                            }
                        }),
                        Ui.button("Полярная форма z₁", () -> {
                            try {
                                Complex z = parseComplex(re1, im1);
                                double r = z.abs();
                                double phi = z.arg();
                                output.setText("z₁ = " + format(r) + "·(cos " + format(phi)
                                        + " + i·sin " + format(phi) + ")"
                                        + "\n= " + format(r) + "·e^(i·" + format(phi) + ")"
                                        + "\n|z| = " + format(r)
                                        + "\narg = " + format(Math.toDegrees(phi)) + "°");
                            } catch (RuntimeException e) {
                                output.setText("Ошибка: " + e.getMessage());
                            }
                        })),
                output);
        card.getChildren().addAll(
                Ui.label("Контурный интеграл по окружности", "h3"),
                new HBox(8, Ui.label("f(z)", "small"), contourFunction,
                        Ui.label("центр", "small"), centerRe, centerIm,
                        Ui.label("R", "small"), radius, Ui.label("n", "small"), steps),
                MathWidgets.buttons(MathWidgets.run("Вычислить контур", () -> {
                            try {
                                Complex result = ComplexIntegral.contourCircle(
                                        Expr.parse(contourFunction.getText()),
                                        new Complex(Double.parseDouble(centerRe.getText().strip()),
                                                Double.parseDouble(centerIm.getText().strip())),
                                        Double.parseDouble(radius.getText().strip()),
                                        Integer.parseInt(steps.getText().strip()));
                                contourOutput.setText("∮ f(z) dz ≈ " + result
                                        + "\nRe = " + format(result.re())
                                        + "\nIm = " + format(result.im())
                                        + "\n\nДля f(z)=1/z вокруг нуля ожидается 2πi; "
                                        + "для аналитической f — 0 (теорема Коши).");
                            } catch (RuntimeException e) {
                                contourOutput.setText("Ошибка: " + e.getMessage());
                            }
                        }),
                        Ui.button("Вычет", () -> {
                            try {
                                Complex result = ComplexIntegral.residue(
                                        Expr.parse(contourFunction.getText()),
                                        new Complex(Double.parseDouble(centerRe.getText().strip()),
                                                Double.parseDouble(centerIm.getText().strip())),
                                        Double.parseDouble(radius.getText().strip()),
                                        Integer.parseInt(steps.getText().strip()));
                                contourOutput.setText("Res(f, z₀) ≈ " + result
                                        + "\n\nЭто сумма вычетов внутри окружности; "
                                        + "для изолированной особенности уменьшите радиус. "
                                        + "Численная оценка, не символьный ряд Лорана.");
                            } catch (RuntimeException e) {
                                contourOutput.setText("Ошибка: " + e.getMessage());
                            }
                        }),
                        Ui.button("Тип особенности", () -> {
                            try {
                                ComplexSingularity.Result result = ComplexSingularity.classify(
                                        Expr.parse(contourFunction.getText()),
                                        new Complex(Double.parseDouble(centerRe.getText().strip()),
                                                Double.parseDouble(centerIm.getText().strip())));
                                contourOutput.setText("Тип: " + result.kind()
                                        + (result.poleOrder() > 0
                                        ? "\nОценка порядка полюса: " + result.poleOrder() : "")
                                        + "\n" + result.detail()
                                        + "\n\nЭто эвристика по магнитуде на окружностях; "
                                        + "точная классификация требует ряда Лорана.");
                            } catch (RuntimeException e) {
                                contourOutput.setText("Ошибка: " + e.getMessage());
                            }
                        }),
                        Ui.button("Ряд Лорана", () -> {
                            try {
                                java.util.List<ComplexSeries.Coefficient> coefficients =
                                        ComplexSeries.laurent(
                                                Expr.parse(contourFunction.getText()),
                                                new Complex(Double.parseDouble(centerRe.getText().strip()),
                                                        Double.parseDouble(centerIm.getText().strip())),
                                                Double.parseDouble(radius.getText().strip()),
                                                -2, 2, 320);
                                StringBuilder text = new StringBuilder("Коэффициенты Лорана:\n");
                                for (ComplexSeries.Coefficient coefficient : coefficients) {
                                    text.append("c").append(coefficient.order())
                                            .append(" = ").append(coefficient.value()).append('\n');
                                }
                                text.append("\nЧисленные коэффициенты на окружности R=")
                                        .append(radius.getText())
                                        .append("; кольцо должно быть свободно от других особенностей.");
                                contourOutput.setText(text.toString());
                            } catch (RuntimeException e) {
                                contourOutput.setText("Ошибка: " + e.getMessage());
                            }
                        })), contourOutput);
        return card;
    }

    private void complexAction(TextField re1, TextField im1, TextField re2, TextField im2,
                               ComplexBinary operation, String title, TextArea output) {
        try {
            Complex left = parseComplex(re1, im1);
            Complex right = parseComplex(re2, im2);
            Complex result = operation.apply(left, right);
            output.setText(title + " = " + result
                    + "\nRe = " + format(result.re())
                    + "\nIm = " + format(result.im())
                    + "\n|z| = " + format(result.abs())
                    + "\narg = " + format(Math.toDegrees(result.arg())) + "°");
        } catch (RuntimeException e) {
            output.setText("Ошибка: " + e.getMessage());
        }
    }

    private Node spectral() {
        VBox card = MathWidgets.card("QR-разложение и симметричный спектр",
                "QR строится модифицированным Грама–Шмидта: A = Q·R, Q — ортонормированные столбцы. "
                        + "Собственные значения находятся итерациями Якоби для действительной "
                        + "симметричной матрицы; для несимметричных нужен общий eigensolver.");
        card.getChildren().addAll(new VBox(4, Ui.label("Матрица A (действительная)", "small"), doubleMatrix),
                MathWidgets.buttons(
                        MathWidgets.run("QR", () -> {
                            try {
                                DMatrix matrix = DMatrix.parse(doubleMatrix.getText());
                                DMatrix.QrResult qr = matrix.qr();
                                DMatrix product = qr.q().multiply(qr.r());
                                spectralOutput.setText("Q:\n" + qr.q() + "\n\nR:\n" + qr.r()
                                        + "\n\nПроверка Q·R = A:\n" + product
                                        + "\n\nQᵀ·Q:\n" + qr.q().transpose().multiply(qr.q())
                                        + "\n\nЧисленная проверка; Q и R округлены при выводе.");
                            } catch (RuntimeException e) {
                                spectralOutput.setText("Ошибка: " + e.getMessage());
                            }
                        }),
                        Ui.button("Собственные значения", () -> {
                            try {
                                DMatrix matrix = DMatrix.parse(doubleMatrix.getText());
                                DMatrix.EigenResult eigen = matrix.jacobiEigen(500);
                                StringBuilder text = new StringBuilder("λ (по убыванию): ");
                                for (double value : eigen.values()) {
                                    text.append(String.format(java.util.Locale.ROOT, "%.6g ", value));
                                }
                                text.append("\n\nСобственные векторы (столбцы):\n")
                                        .append(eigen.vectors())
                                        .append("\n\nПроверка A·v = λ·v выполняется численно; "
                                                + "для несимметричной матрицы метод выдаёт ошибку.");
                                spectralOutput.setText(text.toString());
                            } catch (RuntimeException e) {
                                spectralOutput.setText("Ошибка: " + e.getMessage());
                            }
                        }),
                        Ui.button("Спектр (общий)", () -> {
                            try {
                                DMatrix matrix = DMatrix.parse(doubleMatrix.getText());
                                DMatrix.ComplexEigenResult eigen = matrix.eigenvalues();
                                StringBuilder text = new StringBuilder("λ: ");
                                for (org.example.interviewlab.math.core.Complex value : eigen.values()) {
                                    text.append(value).append("   ");
                                }
                                text.append("\n\nСходимость: ").append(eigen.converged())
                                        .append(" за ").append(eigen.iterations()).append(" итераций")
                                        .append("\nМетод: характеристический полином (Фаддеев–Леверье) "
                                                + "+ Durand–Kerner.\nДля n ≤ 8; кратные корни "
                                                + "могут сходиться медленно. Проверьте λ подстановкой "
                                                + "det(A−λI)≈0.");
                                spectralOutput.setText(text.toString());
                            } catch (RuntimeException e) {
                                spectralOutput.setText("Ошибка: " + e.getMessage());
                            }
                        }),
                        Ui.button("AᵀA", () -> {
                            try {
                                DMatrix matrix = DMatrix.parse(doubleMatrix.getText());
                                spectralOutput.setText("AᵀA:\n"
                                        + matrix.transpose().multiply(matrix));
                            } catch (RuntimeException e) {
                                spectralOutput.setText("Ошибка: " + e.getMessage());
                            }
                        }),
                        Ui.button("SVD", () -> {
                            try {
                                DMatrix matrix = DMatrix.parse(doubleMatrix.getText());
                                DMatrix.SvdResult svd = matrix.svd();
                                StringBuilder text = new StringBuilder("Сингулярные числа: ");
                                for (double value : svd.singularValues()) {
                                    text.append(String.format(java.util.Locale.ROOT, "%.6g ", value));
                                }
                                text.append("\n\nU:\n").append(svd.u())
                                        .append("\n\nΣ:\n").append(svd.s())
                                        .append("\n\nVᵀ:\n").append(svd.v().transpose())
                                        .append("\n\nРеконструкция U·Σ·Vᵀ:\n")
                                        .append(svd.reconstruct())
                                        .append("\n\nSVD получен через AᵀA; для нулевых "
                                                + "сингулярных чисел столбцы U могут быть вырождены.");
                                spectralOutput.setText(text.toString());
                            } catch (RuntimeException e) {
                                spectralOutput.setText("Ошибка: " + e.getMessage());
                            }
                        })),
                spectralOutput);
        return card;
    }

    private Node matrices() {
        VBox card = MathWidgets.card("Матрицы A и B", "Строки разделяйте переводом строки, элементы — пробелом или запятой. Допустимы дроби 1/3.");
        Label preview = Ui.label("Результат появится здесь", "mono", "small");
        preview.setWrapText(true);
        preview.setStyle("-fx-text-fill: #8fdcff;");
        HBox matrices = new HBox(12,
                new VBox(4, Ui.label("A", "h3"), a),
                new VBox(4, Ui.label("B", "h3"), b));
        matrices.setMinWidth(0);
        a.setMinWidth(0);
        b.setMinWidth(0);
        a.setPrefWidth(150);
        b.setPrefWidth(150);
        HBox.setHgrow(matrices.getChildren().get(0), javafx.scene.layout.Priority.ALWAYS);
        HBox.setHgrow(matrices.getChildren().get(1), javafx.scene.layout.Priority.ALWAYS);
        javafx.scene.layout.FlowPane actions = MathWidgets.flowButtons(
                MathWidgets.run("A · B", () -> binary((x, y) -> x.multiply(y), "A · B")),
                Ui.button("A · B по шагам", this::multiplicationSteps),
                Ui.button("Aᵀ", () -> show(() -> "Aᵀ:\n" + parse(a).transpose())),
                Ui.button("A⁻¹", () -> show(() -> "A⁻¹:\n" + parse(a).inverse())),
                Ui.button("LU", this::lu),
                Ui.button("rank A", () -> show(() -> "rank(A) = " + parse(a).rank())),
                Ui.button("A + B", () -> binary(RMatrix::add, "A + B")));
        output.textProperty().addListener((observable, oldValue, newValue) -> {
            String detail = steps.getText();
            preview.setText(!detail.isBlank() ? firstLines(detail, 8) : firstLines(newValue, 8));
        });
        steps.textProperty().addListener((observable, oldValue, newValue) -> {
            if (!newValue.isBlank()) {
                preview.setText(firstLines(newValue, 8));
            }
        });
        VBox solveBox = new VBox(6, Ui.label("A · x = b", "h3"),
                new HBox(8, new VBox(4, Ui.label("b", "small"), vector),
                        MathWidgets.run("Решить", () -> show(() -> "x:\n" + parse(a).solve(parse(vector))))));
        card.getChildren().addAll(matrices, actions, preview,
                Ui.label("Результат", "h3"), output,
                Ui.label("Ход вычислений", "h3"), steps, solveBox);
        return card;
    }

    private Node determinant() {
        VBox card = MathWidgets.card("Определитель через миноры",
                "Для n ≤ 5 показывается разложение Лапласа по первой строке с рекурсивными минорами. "
                        + "Для больших матриц используется Гаусс с выбором ведущего элемента.");
        javafx.scene.layout.FlowPane actions = MathWidgets.flowButtons(
                MathWidgets.run("det A", this::determinantA),
                Ui.button("det B", () -> determinantOf(b, "B")),
                Ui.button("Проверить A · A⁻¹ = I", this::verifyInverse));
        card.getChildren().addAll(actions, Ui.label("Результат", "h3"), output,
                Ui.label("Разложение", "h3"), steps,
                Ui.label("Определитель связан с обратимостью: det ≠ 0 ⇔ матрица невырождена. "
                                + "Разложение по минорам наглядно, но имеет факториальную сложность; "
                                + "метод Гаусса эффективнее, однако требует аккуратной работы с дробями.",
                        "muted", "small"));
        return card;
    }

    private Node hermitian() {
        VBox card = MathWidgets.card("Эрмитовы формы",
                "Комплексные элементы записывайте как 1+i, 2-3i. A* — сопряжённое транспонирование. "
                        + "Для эрмитовой матрицы квадратичная форма z*Az действительна.");
        HBox matrices = new HBox(12,
                new VBox(4, Ui.label("Эрмитова матрица A", "small"), complexMatrix),
                new VBox(4, Ui.label("Вектор z", "small"), complexVector));
        javafx.scene.layout.FlowPane actions = MathWidgets.flowButtons(
                MathWidgets.run("Проверить эрмитовость", () -> {
                    try {
                        ComplexMatrix matrix = ComplexMatrix.parse(complexMatrix.getText());
                        complexOutput.setText(matrix.isHermitian(1e-9)
                                ? "Матрица эрмитова: A = A*."
                                : "Матрица не эрмитова: A ≠ A*.\nA*:\n" + matrix.conjugateTranspose());
                    } catch (RuntimeException e) {
                        complexOutput.setText("Ошибка: " + e.getMessage());
                    }
                }),
                Ui.button("Квадратичная форма", () -> {
                    try {
                        ComplexMatrix matrix = ComplexMatrix.parse(complexMatrix.getText());
                        Complex[] z = parseVector(complexVector.getText());
                        Complex value = matrix.quadraticForm(z);
                        complexOutput.setText("z*Az = " + value
                                + (Math.abs(value.im()) < 1e-9
                                ? "\nЗначение действительно — как и должно быть для эрмитовой формы."
                                : "\nМнимая часть не равна нулю: проверьте эрмитовость."));
                    } catch (RuntimeException e) {
                        complexOutput.setText("Ошибка: " + e.getMessage());
                    }
                }),
                Ui.button("Собственные значения 2×2", () -> {
                    try {
                        double[] values = ComplexMatrix.parse(complexMatrix.getText()).eigenvalues2x2Hermitian();
                        complexOutput.setText("λ₁ = " + values[0] + "\nλ₂ = " + values[1]);
                    } catch (RuntimeException e) {
                        complexOutput.setText("Ошибка: " + e.getMessage());
                    }
                }));
        card.getChildren().addAll(matrices, actions, complexOutput,
                Ui.label("Разница: Aᵀ транспонирует без сопряжения, A* = (Aᵀ)̄ сопрягает элементы. "
                                + "Эрмитова матрица удовлетворяет A = A*; её собственные значения действительны.",
                        "muted", "small"));
        return card;
    }

    private void determinantA() {
        determinantOf(a, "A");
    }

    private void determinantOf(TextArea source, String name) {
        try {
            RMatrix matrix = parse(source);
            RMatrix.DeterminantResult result = matrix.determinant();
            output.setText("det(" + name + ") = " + result.value()
                    + "\nМетод: " + result.method()
                    + "\nРазмер: " + matrix.rows() + "×" + matrix.cols());
            StringBuilder builder = new StringBuilder();
            for (RMatrix.DetStep step : result.steps()) {
                builder.append(step.title()).append('\n')
                        .append(step.detail()).append('\n')
                        .append(step.matrix()).append("\n\n");
            }
            steps.setText(builder.toString().strip());
        } catch (RuntimeException e) {
            output.setText("Ошибка: " + e.getMessage());
            steps.clear();
        }
    }

    private void multiplicationSteps() {
        try {
            RMatrix left = parse(a);
            RMatrix right = parse(b);
            if (left.cols() != right.rows()) {
                throw new IllegalArgumentException("Число столбцов A должно равняться числу строк B");
            }
            StringBuilder text = new StringBuilder();
            text.append("C = A·B, размер ").append(left.rows()).append("×")
                    .append(right.cols()).append("\n\n");
            for (int r = 0; r < left.rows(); r++) {
                for (int c = 0; c < right.cols(); c++) {
                    text.append("c").append(r + 1).append(c + 1).append(" = ");
                    org.example.interviewlab.math.core.Rational sum =
                            org.example.interviewlab.math.core.Rational.ZERO;
                    for (int k = 0; k < left.cols(); k++) {
                        text.append(k == 0 ? "" : " + ")
                                .append("a").append(r + 1).append(k + 1).append("·b")
                                .append(k + 1).append(c + 1).append(" (")
                                .append(left.get(r, k)).append("·")
                                .append(right.get(k, c)).append(")");
                        sum = sum.add(left.get(r, k).multiply(right.get(k, c)));
                    }
                    text.append(" = ").append(sum).append('\n');
                }
            }
            text.append("\nИтог C:\n").append(left.multiply(right));
            output.setText("A·B =\n" + left.multiply(right));
            steps.setText(text.toString());
        } catch (RuntimeException e) {
            output.setText("Ошибка: " + e.getMessage());
            steps.clear();
        }
    }

    private void lu() {
        try {
            RMatrix matrix = parse(a);
            RMatrix.LuResult lu = matrix.lu();
            output.setText("P·A = L·U\n\nL:\n" + lu.l() + "\n\nU:\n" + lu.u()
                    + "\n\nP:\n" + lu.p()
                    + "\n\nПроверка P·A = L·U: "
                    + lu.p().multiply(matrix).toString().equals(lu.l().multiply(lu.u()).toString()));
            steps.setText("LU-разложение используется для многократного решения систем с одной "
                    + "матрицей A и разными правыми частями b. P — перестановки строк. "
                    + "Для вырожденной матрицы разложение без обобщённой обратной не существует.");
        } catch (RuntimeException e) {
            output.setText("Ошибка: " + e.getMessage());
            steps.clear();
        }
    }

    private void verifyInverse() {
        steps.clear();
        try {
            RMatrix matrix = parse(a);
            RMatrix product = matrix.multiply(matrix.inverse());
            output.setText("A · A⁻¹ =\n" + product + "\n\nПроверка: "
                    + (product.toString().equals(RMatrix.identity(matrix.rows()).toString())
                    ? "получена единичная матрица" : "матрица не единичная"));
        } catch (RuntimeException e) {
            output.setText("Ошибка: " + e.getMessage());
        }
    }

    private void binary(Binary operation, String title) {
        try {
            RMatrix result = operation.apply(parse(a), parse(b));
            output.setText(title + " =\n" + result);
            steps.setText("Размерность результата: " + result.rows() + "×" + result.cols()
                    + "\nУмножение определено, потому что число столбцов A равно числу строк B.");
        } catch (RuntimeException e) {
            output.setText("Ошибка: " + e.getMessage());
        }
    }

    private void show(java.util.function.Supplier<Object> supplier) {
        steps.clear();
        try {
            output.setText(String.valueOf(supplier.get()));
        } catch (RuntimeException e) {
            output.setText("Ошибка: " + e.getMessage());
        }
    }

    @FunctionalInterface
    private interface ComplexBinary {
        Complex apply(Complex left, Complex right);
    }

    private interface Binary {
        RMatrix apply(RMatrix left, RMatrix right);
    }
}
