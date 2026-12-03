package org.example.interviewlab.math.ui;

import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.*;
import org.example.interviewlab.i18n.I18n;

import java.util.HashMap;
import java.util.Map;

/**
 * Short-label/tab/button translations for both directions. Long teaching prose stays Russian;
 * this class is deliberately the UI-chrome layer, not a content translator.
 */
public final class MathText {

    private static final Map<String, String> ENGLISH = new HashMap<>();
    private static final Map<String, String> RUSSIAN = new HashMap<>();

    static {
        put("Матрицы", "Matrices");
        put("Определитель", "Determinant");
        put("Эрмитовы формы", "Hermitian forms");
        put("QR / спектр", "QR / spectrum");
        put("Матрицы A и B", "Matrices A and B");
        put("Решить", "Solve");
        put("Результат", "Result");
        put("Ход вычислений", "Computation steps");
        put("Определитель через миноры", "Determinant via minors");
        put("Проверить A · A⁻¹ = I", "Check A·A⁻¹ = I");
        put("Эрмитова матрица A", "Hermitian matrix A");
        put("Вектор z", "Vector z");
        put("Проверить эрмитовость", "Check Hermitian property");
        put("Квадратичная форма", "Quadratic form");
        put("Собственные значения 2×2", "Eigenvalues 2×2");
        put("Собственные значения", "Eigenvalues");
        put("Спектр (общий)", "Spectrum (general)");
        put("Матрица A (действительная)", "Matrix A (real)");
        put("Производные", "Derivatives");
        put("Пределы и разрывы", "Limits and discontinuities");
        put("Тейлор / Маклорен", "Taylor / Maclaurin");
        put("Ряды", "Series");
        put("Ряд Фурье", "Fourier series");
        put("ε-δ исследование", "ε-δ investigation");
        put("График функции", "Function graph");
        put("Односторонние пределы и непрерывность", "One-sided limits and continuity");
        put("Исследовать", "Investigate");
        put("Полином Тейлора", "Taylor polynomial");
        put("Построить", "Build");
        put("Частичные суммы ряда", "Partial sums of a series");
        put("Посчитать", "Compute");
        put("Признак Даламбера", "Ratio test");
        put("Признак Коши", "Root test");
        put("Определение предела по Коши", "Cauchy definition of a limit");
        put("Проверить δ", "Check δ");
        put("Подобрать δ", "Find δ");
        put("Ряд Фурье на [−π, π]", "Fourier series on [−π, π]");
        put("Разложить", "Expand");
        put("Определённый интеграл", "Definite integral");
        put("Кратные интегралы", "Multiple integrals");
        put("Криволинейный интеграл", "Line integral");
        put("Порядок интегрирования", "Order of integration");
        put("Частные производные", "Partial derivatives");
        put("Поверхностные интегралы", "Surface integrals");
        put("Параметрическая поверхность", "Parametric surface");
        put("Градиентный спуск", "Gradient descent");
        put("Поток и теоремы", "Flux and theorems");
        put("Площадь под графиком", "Area under the graph");
        put("Вычислить", "Compute");
        put("Двойной интеграл по прямоугольнику", "Double integral over a rectangle");
        put("Работа поля P dx + Q dy", "Work of P dx + Q dy");
        put("Смена порядка интегрирования", "Change the order of integration");
        put("Сравнить", "Compare");
        put("Частные производные и градиент", "Partial derivatives and gradient");
        put("Проверить Гаусса", "Check Gauss");
        put("Проверить Стокса", "Check Stokes");
        put("Поток", "Flux");
        put("Дивергенция", "Divergence");
        put("Ротор", "Curl");
        put("Скалярный поверхностный интеграл", "Scalar surface integral");
        put("Скалярный интеграл по параметрической поверхности",
                "Scalar integral over a parametric surface");
        put("Графы", "Graphs");
        put("Комбинаторика", "Combinatorics");
        put("Логика", "Logic");
        put("Комбинаторные калькуляторы", "Combinatorics calculators");
        put("Логические выражения", "Logical expressions");
        put("Таблица истинности", "Truth table");
        put("Проверить эквивалентность", "Check equivalence");
        put("Графы: визуальный редактор, BFS, DFS, Дейкстра",
                "Graphs: visual editor, BFS, DFS, Dijkstra");
        put("Дейкстра", "Dijkstra");
        put("Компоненты", "Components");
        put("Матрица смежности", "Adjacency matrix");
        put("Сохранить граф", "Save graph");
        put("Загрузить граф", "Load graph");
        put("Карацуба", "Karatsuba");
        put("Штрассен и Виноград", "Strassen and Winograd");
        put("Алгоритм Карацубы", "Karatsuba algorithm");
        put("Штрассен и классический Виноград", "Strassen and classic Winograd");
        put("Умножить", "Multiply");
        put("A · B по шагам", "A · B step by step");
        put("Оценить", "Estimate");
        put("Операция", "Operation");
        put("Выражение", "Expression");
        put("История", "History");
        put("Упростить", "Simplify");
        put("Раскрыть скобки", "Expand brackets");
        put("Производная", "Derivative");
        put("Интеграл", "Integral");
        put("Значение", "Value");
        put("Тейлор", "Taylor");
        put("Решить уравнение", "Solve equation");
        put("Системы линейных уравнений", "Systems of linear equations");
        put("Нелинейная система 2×2 (Ньютон)", "Nonlinear system 2×2 (Newton)");
        put("Решить систему", "Solve system");
        put("Решить нелинейную", "Solve nonlinear system");
        put("+ Текст", "+ Text");
        put("+ Формула", "+ Formula");
        put("Выполнить все", "Run all");
        put("Сохранить", "Save");
        put("Экспорт в текст", "Export as text");
        put("Визуализаторы", "Visualizers");
        put("Темы", "Topics");
        put("Задачи", "Problems");
        put("Проверить", "Check");
        put("Встроенный движок", "Built-in engine");
        put("GNU Octave (опционально)", "GNU Octave (optional)");
        put("SageMath (опционально)", "SageMath (optional)");
        put("Пределы, производные, интегралы, графики", "Limits, derivatives, integrals, graphs");
        put("ε-δ, Тейлор, ряды, многомерный анализ", "ε-δ, Taylor, series, multivariable analysis");
        put("Векторы, матрицы, базисы, собственные значения", "Vectors, matrices, bases, eigenvalues");
        put("Умножение, транспонирование, определители, системы", "Multiplication, transpose, determinants, systems");
        put("Частичные суммы, признаки, остатки", "Partial sums, convergence tests, remainders");
        put("Определённые, кратные и криволинейные интегралы", "Definite, multiple and line integrals");
        put("Частные производные, двойной интеграл, поле", "Partial derivatives, double integral, field");
        put("A*, эрмитовость, квадратичные формы", "A*, Hermitian property, quadratic forms");
        put("Перестановки, сочетания, Паскаль, Каталан", "Permutations, combinations, Pascal, Catalan");
        put("BFS, DFS, Дейкстра, компоненты", "BFS, DFS, Dijkstra, components");
        put("Таблицы истинности, тавтологии, эквивалентность", "Truth tables, tautologies, equivalence");
        put("Корректность, сложность, Карацуба и Штрассен", "Correctness, complexity, Karatsuba and Strassen");
        put("Символьные преобразования и точность", "Symbolic transformations and precision");
        put("Симпсон, трапеции, бисекция, Ньютон", "Simpson, trapezoids, bisection, Newton");
        put("Графики, разрывы, приближения", "Graphs, discontinuities, approximations");
        put("Линейные и квадратные уравнения", "Linear and quadratic equations");
        put("Упрощение, раскрытие, производные", "Simplification, expansion, derivatives");
        put("Ячейки, вычисления, сохранение", "Cells, computations, saving");
        put("Учебные реализации: структура рекурсии видна, корректность проверяется сравнением "
                        + "с эталоном. Замеры времени — ориентир, а не доказательство ускорения.",
                "Educational implementations: the recursion structure is visible and correctness is checked against a reference. Timings are indicative, not proof of speedup.");
        put("Базовый анализ: пределы, производные, графики.",
                "Basic analysis: limits, derivatives, graphs.");
        put("Численные пределы с разделением односторонних значений, формула Тейлора, "
                        + "частичные суммы рядов и график функции. Численные выводы сопровождаются "
                        + "явными ограничениями метода.",
                "Numerical limits with one-sided values, Taylor's formula, partial sums and function graphs. Numerical conclusions come with explicit method limitations.");
        put("Численное интегрирование реальных выражений: Симпсон, трапеции, двойной интеграл "
                        + "по прямоугольнику и работа векторного поля вдоль отрезка/окружности. "
                        + "Все результаты помечены как приближённые.",
                "Numerical integration of real expressions: Simpson, trapezoids, double integrals and work along a segment/circle. All results are marked as approximate.");
        put("Символьные преобразования и численные значения с явным разделением точного "
                        + "и приближённого.",
                "Symbolic transformations and numerical values, with exact and approximate results clearly separated.");
        put("Точные комбинаторные величины, таблицы истинности и графовые алгоритмы. "
                        + "Для больших значений перечисление вариантов не выполняется.",
                "Exact combinatorics, truth tables and graph algorithms. Large inputs are not enumerated exhaustively.");
        put("Встроенный движок и опциональные внешние процессы с таймаутами и честным статусом.",
                "Built-in engine and optional external processes with timeouts and honest status.");
        put("Точные рациональные матрицы: умножение, транспонирование, определитель через миноры, "
                        + "обратная матрица, ранг и решение систем. QR и симметричный спектр — "
                        + "численные методы с проверкой невязки.",
                "Exact rational matrices: multiplication, transpose, determinant via minors, inverse, rank and systems. QR and symmetric spectrum are numerical methods with residual checks.");
        put("Последовательность текстовых и вычислительных ячеек — минимальная рабочая "
                        + "область для экспериментов и сохранения хода решения.",
                "A sequence of text and computation cells — a minimal workspace for experiments and saving a solution path.");
        put("Существующие пошаговые алгоритмы, теория и практика раздела Mathematics.",
                "Existing step-by-step algorithms, theory and practice for Mathematics.");
        put("Вычислить контур", "Compute contour");
        put("Тип особенности", "Singularity type");
        put("Ряд Лорана", "Laurent series");
        put("Сопряжение z₁", "Conjugate z₁");
        put("Полярная форма z₁", "Polar form of z₁");
        put("Ошибка в точке", "Error at point");
        put("Поток через поверхность", "Flux through surface");
        put("Гаусс (замкнутая)", "Gauss (closed)");
        put("Стокс по поверхности", "Stokes on surface");
        put("Двудольный", "Bipartite");
        put("Эйлер", "Eulerian");
        put("Паросочетание", "Matching");
        put("Крускал", "Kruskal");
        put("Прим", "Prim");
        put("Импорт из файла", "Import from file");
        put("Экспорт в файл", "Export to file");
        put("+ Граф", "+ Graph");
        put("+ График", "+ Plot");
        put("+ Поверхность", "+ Surface");
        put("Удалить", "Delete");
        put("Начать с матриц", "Start with matrices");
        put("Открыть notebook", "Open notebook");
        put("Пределы и Тейлор", "Limits and Taylor");
        put("Комплексные числа", "Complex numbers");
        put("QR-разложение и симметричный спектр", "QR decomposition and symmetric spectrum");
        put("Строки разделяйте переводом строки, элементы — пробелом или запятой. Допустимы дроби 1/3.",
                "Separate rows with newlines; separate elements with spaces or commas. Fractions like 1/3 are allowed.");
        put("Для n ≤ 5 показывается разложение Лапласа по первой строке с рекурсивными минорами. "
                        + "Для больших матриц используется Гаусс с выбором ведущего элемента.",
                "For n ≤ 5 the Laplace expansion along the first row is shown with recursive minors. Larger matrices use Gaussian elimination with pivoting.");
        put("QR строится модифицированным Грама–Шмидта: A = Q·R, Q — ортонормированные столбцы. "
                        + "Собственные значения находятся итерациями Якоби для действительной "
                        + "симметричной матрицы; для несимметричных нужен общий eigensolver.",
                "QR uses modified Gram–Schmidt: A = Q·R with orthonormal columns. Eigenvalues use Jacobi iterations for real symmetric matrices; a general eigensolver is required otherwise.");
        put("Комплексные элементы записывайте как 1+i, 2-3i. A* — сопряжённое транспонирование. "
                        + "Для эрмитовой матрицы квадратичная форма z*Az действительна.",
                "Write complex entries as 1+i or 2-3i. A* is the conjugate transpose. For a Hermitian matrix the quadratic form z*Az is real.");
        put("z = a + bi. Показаны арифметика, сопряжение, модуль, аргумент и полярная форма. "
                        + "Деление проверяется через z₁/z₂ · z₂ = z₁.",
                "z = a + bi: arithmetic, conjugate, modulus, argument and polar form. Division is checked via z₁/z₂ · z₂ = z₁.");
        put("Определитель связан с обратимостью: det ≠ 0 ⇔ матрица невырождена. "
                        + "Разложение по минорам наглядно, но имеет факториальную сложность; "
                        + "метод Гаусса эффективнее, однако требует аккуратной работы с дробями.",
                "The determinant is tied to invertibility: det ≠ 0 ⇔ the matrix is non-singular. Minors are illustrative but factorial; Gaussian elimination is faster but needs careful fraction handling.");
        put("Сложить", "Add");
        put("Вычесть", "Subtract");
        put("Разделить", "Divide");
        put("Запустить", "Run");
        put("Выполнить", "Run");
        put("Проверить A · A⁻¹ = I", "Check A·A⁻¹ = I");
        put("Построить", "Build");
        put("Компьютерная алгебра", "Computer algebra");
        putEnRu("Mathematics Lab", "Лаборатория математики");
        putEnRu("Linear Algebra / Matrix Lab", "Линейная алгебра / матричные вычисления");
        putEnRu("Mathematical Analysis — Basic", "Математический анализ — базовый");
        putEnRu("Mathematical Analysis — Advanced", "Математический анализ — продвинутый");
        putEnRu("Integral Calculus", "Интегральное исчисление");
        putEnRu("Discrete Mathematics", "Дискретная математика");
        putEnRu("Fast Multiplication Algorithms", "Быстрые алгоритмы умножения");
        putEnRu("Formula Explorer / CAS", "Исследователь формул / компьютерная алгебра");
        putEnRu("Mathematical Notebook", "Математический блокнот");
        putEnRu("Computer Algebra Engines", "Вычислительные движки");
        putEnRu("Mathematics Resources", "Материалы по математике");
        putEnRu("Computer Algebra System", "Система компьютерной алгебры");
        putEnRu("Master Theorem", "Основная теорема");
        putEnRu("Linear Algebra", "Линейная алгебра");
        putEnRu("Matrix Computation Lab", "Матричные вычисления");
        putEnRu("Series and Sequences", "Ряды и последовательности");
        putEnRu("Multivariable Calculus", "Многомерное исчисление");
        putEnRu("Complex Numbers and Hermitian Forms", "Комплексные числа и эрмитовы формы");
        putEnRu("Combinatorics", "Комбинаторика");
        putEnRu("Graph Theory", "Теория графов");
        putEnRu("Mathematical Logic", "Математическая логика");
        putEnRu("Theory of Algorithms", "Теория алгоритмов");
        putEnRu("Computer Algebra Systems", "Системы компьютерной алгебры");
        putEnRu("Numerical Methods", "Численные методы");
        putEnRu("Functions and Graphs", "Функции и графики");
        putEnRu("Equation Solver", "Решение уравнений");
        putEnRu("Formula Explorer", "Исследователь формул");
        putEnRu("Engines", "Вычислительные движки");
        putEnRu("CAS", "Компьютерная алгебра");
        putEnRu("Matrix Lab", "Матричная лаборатория");
        putEnRu("rank A", "ранг A");
        putEnRu("Built-in (Java)", "Встроенный (Java)");
    }

    private MathText() {
    }

    private static void put(String ru, String en) {
        ENGLISH.put(ru, en);
    }

    private static void putEnRu(String en, String ru) {
        RUSSIAN.put(en, ru);
    }

    /**
     * Localizes both directions: Russian source → English, English source → Russian.
     */
    public static Node localize(Node root) {
        Map<String, String> dictionary = dictionary();
        apply(root, dictionary);
        return root;
    }

    public static String translate(String text) {
        if (text == null) {
            return null;
        }
        return dictionary().getOrDefault(text, text);
    }

    private static Map<String, String> dictionary() {
        return "en".equalsIgnoreCase(I18n.language()) ? ENGLISH : RUSSIAN;
    }

    private static void apply(Node node, Map<String, String> dictionary) {
        if (node instanceof Labeled labeled) {
            String text = labeled.getText();
            String translated = dictionary.get(text);
            if (translated != null) {
                labeled.setText(translated);
            }
        }
        if (node instanceof TextInputControl input) {
            String prompt = input.getPromptText();
            String translated = dictionary.get(prompt);
            if (translated != null) {
                input.setPromptText(translated);
            }
        }
        if (node instanceof TabPane tabs) {
            for (Tab tab : tabs.getTabs()) {
                String translated = dictionary.get(tab.getText());
                if (translated != null) {
                    tab.setText(translated);
                }
                if (tab.getContent() != null) {
                    apply(tab.getContent(), dictionary);
                }
            }
        }
        if (node instanceof ScrollPane scroll && scroll.getContent() != null) {
            apply(scroll.getContent(), dictionary);
        }
        if (node instanceof SplitPane split) {
            split.getItems().forEach(item -> apply(item, dictionary));
        }
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                apply(child, dictionary);
            }
        }
    }
}
