package org.example.interviewlab.math.ui;

import javafx.scene.Node;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.example.interviewlab.math.core.Complexity;
import org.example.interviewlab.math.core.FastMath;
import org.example.interviewlab.ui.Ui;

import java.math.BigInteger;

/**
 * Interactive Karatsuba, Strassen and Winograd multiplication.
 */
public final class AlgorithmsPanel {

    private static double[][] parse(TextArea area) {
        String[] lines = area.getText().strip().split("\\R");
        double[][] result = new double[lines.length][];
        for (int i = 0; i < lines.length; i++) {
            String[] tokens = lines[i].strip().split("[,;\\s]+");
            result[i] = new double[tokens.length];
            for (int j = 0; j < tokens.length; j++) {
                result[i][j] = Double.parseDouble(tokens[j]);
            }
        }
        return result;
    }

    private static boolean same(double[][] a, double[][] b) {
        if (a.length != b.length) {
            return false;
        }
        for (int r = 0; r < a.length; r++) {
            if (a[r].length != b[r].length) {
                return false;
            }
            for (int c = 0; c < a[r].length; c++) {
                if (Math.abs(a[r][c] - b[r][c]) > 1e-9) {
                    return false;
                }
            }
        }
        return true;
    }

    private static String ms(long nanos) {
        return String.format(java.util.Locale.ROOT, "%.3f", nanos / 1_000_000.0);
    }

    public Node build() {
        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getTabs().addAll(new Tab("Карацуба", karatsuba()),
                new Tab("Штрассен и Виноград", strassen()),
                new Tab("Master Theorem", masterTheorem()));
        return MathWidgets.scroll(MathWidgets.page("Fast Multiplication Algorithms",
                "Учебные реализации: структура рекурсии видна, корректность проверяется сравнением "
                        + "с эталоном. Замеры времени — ориентир, а не доказательство ускорения.", tabs));
    }

    private Node karatsuba() {
        TextField left = MathWidgets.field("первое число", "12345678901234567890");
        TextField right = MathWidgets.field("второе число", "98765432109876543210");
        TextArea output = MathWidgets.output(8);
        VBox card = MathWidgets.card("Алгоритм Карацубы",
                "Число делится по основанию 2^m; три рекурсивных умножения вместо четырёх. "
                        + "Для малых чисел используется обычное умножение как базовый случай.");
        card.getChildren().addAll(new HBox(8, Ui.label("a", "small"), left,
                        Ui.label("b", "small"), right),
                MathWidgets.buttons(MathWidgets.run("Умножить", () -> {
                    try {
                        BigInteger a = new BigInteger(left.getText().strip());
                        BigInteger b = new BigInteger(right.getText().strip());
                        long started = System.nanoTime();
                        FastMath.KaratsubaResult result = FastMath.karatsuba(a, b);
                        long elapsed = (System.nanoTime() - started) / 1_000_000;
                        output.setText("a·b = " + result.value()
                                + "\nПроверка BigInteger: " + a.multiply(b).equals(result.value())
                                + "\nРекурсивных вызовов: " + result.recursiveCalls()
                                + "\nУмножений: " + result.multiplications()
                                + "\nВремя: " + elapsed + " мс"
                                + "\n\nСложность O(n^log₂3) ≈ O(n^1.585) по числу умножений.");
                    } catch (RuntimeException e) {
                        output.setText("Ошибка: " + e.getMessage());
                    }
                })), output);
        return card;
    }

    private Node strassen() {
        TextArea a = MathWidgets.area(6, "1 2 3 4\n5 6 7 8\n9 10 11 12\n13 14 15 16");
        TextArea b = MathWidgets.area(6, "1 0 1 0\n0 1 0 1\n1 1 0 0\n0 0 1 1");
        TextArea output = MathWidgets.output(14);
        VBox card = MathWidgets.card("Штрассен и классический Виноград",
                "Штрассен рекурсивно делит матрицы на блоки и делает 7 умножений; матрицы "
                        + "дополняются до степени двойки. Виноград — отдельный алгоритм с "
                        + "предвычислением row/column factors; это не «Виноград—Штрассен».");
        HBox matrices = new HBox(10,
                new VBox(4, Ui.label("A", "h3"), a),
                new VBox(4, Ui.label("B", "h3"), b));
        card.getChildren().addAll(matrices, MathWidgets.buttons(
                MathWidgets.run("Сравнить", () -> {
                    try {
                        double[][] left = parse(a);
                        double[][] right = parse(b);
                        long t0 = System.nanoTime();
                        double[][] standard = FastMath.multiplyStandard(left, right);
                        long t1 = System.nanoTime();
                        double[][] strassenResult = FastMath.strassen(left, right);
                        long t2 = System.nanoTime();
                        double[][] winograd = FastMath.winograd(left, right);
                        long t3 = System.nanoTime();
                        output.setText("Обычное умножение, мс: " + ms(t1 - t0)
                                + "\nШтрассен, мс: " + ms(t2 - t1)
                                + "\nВиноград, мс: " + ms(t3 - t2)
                                + "\nСовпадение Штрассена: " + same(standard, strassenResult)
                                + "\nСовпадение Винограда: " + same(standard, winograd)
                                + "\nРазмер: " + left.length + "×" + right[0].length
                                + "\n\nОдин замер не является бенчмарком: нет прогрева JVM, "
                                + "размер мал, накладные расходы рекурсии велики. Для реального "
                                + "сравнения нужны серии запусков и порог перехода к обычному методу.");
                    } catch (RuntimeException e) {
                        output.setText("Ошибка: " + e.getMessage());
                    }
                })), output);
        return card;
    }

    private Node masterTheorem() {
        TextField aField = MathWidgets.field("a", "2");
        TextField bField = MathWidgets.field("b", "2");
        TextField dField = MathWidgets.field("d", "1");
        TextArea output = MathWidgets.output(9);
        VBox card = MathWidgets.card("Master Theorem",
                "Для T(n)=aT(n/b)+Θ(n^d): сравните d с log_b(a). Это оценка для рекуррентностей "
                        + "указанного вида; она не применима к произвольным алгоритмам.");
        card.getChildren().addAll(new HBox(8, Ui.label("a", "small"), aField,
                        Ui.label("b", "small"), bField, Ui.label("d", "small"), dField),
                MathWidgets.buttons(MathWidgets.run("Оценить", () -> {
                    try {
                        Complexity.MasterResult result = Complexity.masterTheorem(
                                Integer.parseInt(aField.getText().strip()),
                                Integer.parseInt(bField.getText().strip()),
                                Double.parseDouble(dField.getText().strip()));
                        output.setText("T(n) = " + aField.getText() + "·T(n/" + bField.getText()
                                + ") + Θ(n^" + dField.getText() + ")\n"
                                + "log_b(a) = " + result.criticalExponent() + "\n"
                                + "Случай " + result.caseNumber() + ": " + result.complexity() + "\n"
                                + result.explanation() + "\n\n"
                                + "Примеры: merge sort a=2,b=2,d=1 → Θ(n log n); "
                                + "binary search a=1,b=2,d=0 → Θ(log n); "
                                + "Strassen a=7,b=2,d=2 → Θ(n^2.807).");
                    } catch (RuntimeException e) {
                        output.setText("Ошибка: " + e.getMessage());
                    }
                })), output);
        return card;
    }
}
