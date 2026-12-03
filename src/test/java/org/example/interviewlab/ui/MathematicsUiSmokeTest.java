package org.example.interviewlab.ui;

import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import org.example.interviewlab.AppContext;
import org.example.interviewlab.content.ContentRepository;
import org.example.interviewlab.mathematics.MathematicsLabView;
import org.example.interviewlab.math.ui.MathLab;
import org.example.interviewlab.navigation.Navigator;
import org.example.interviewlab.progress.ProgressService;
import org.example.interviewlab.progress.ProgressStore;
import org.example.interviewlab.runner.SolutionRunner;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.CleanupMode;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Scene-graph smoke tests for the mathematics workspace panels and their actions. */
class MathematicsUiSmokeTest {

    @TempDir(cleanup = CleanupMode.NEVER)
    Path temp;

    @AfterAll
    static void shutdown() {
        try {
            Platform.exit();
        } catch (IllegalStateException ignored) {
            // toolkit was never started
        }
    }

    @Test
    @Timeout(120)
    void allMathLabsBuildAndCoreActionsRun() throws Exception {
        Assumptions.assumeFalse(java.awt.GraphicsEnvironment.isHeadless(),
                "Mathematics UI test требует графическую сессию");
        ensureToolkit();
        AtomicReference<MathematicsLabView> labRef = new AtomicReference<>();
        AtomicReference<Parent> rootRef = new AtomicReference<>();
        onFx(() -> {
            ContentRepository content = ContentRepository.loadDefault();
            ProgressService progress = new ProgressService(new ProgressStore(temp.resolve("progress")), content);
            AppContext context = new AppContext(content, progress,
                    new SolutionRunner(temp.resolve("runner")), temp);
            MathematicsLabView lab = new MathematicsLabView(context, new Navigator(context));
            Parent root = (Parent) lab.build();
            Scene scene = new Scene(root, 1280, 800);
            ThemeManager.apply(scene);
            labRef.set(lab);
            rootRef.set(root);
        });
        MathematicsLabView lab = labRef.get();
        Parent root = rootRef.get();
        for (MathLab target : MathLab.values()) {
            onFx(() -> {
                lab.showLab(target);
                root.applyCss();
                root.layout();
            });
        }
        onFx(() -> lab.showLab(MathLab.LINEAR));
        onFx(() -> click(root, "A · B по шагам"));
        assertTrue(textContains(root, "c11"), "Пошаговое умножение должно вернуть шаги");
        assertTrue(hasText(root, "c11"), "Превью результата должно обновиться");
        onFx(() -> click(root, "det A"));
        assertTrue(textContains(root, "det(A)"), "Определитель должен посчитать результат");
        onFx(() -> click(root, "LU"));
        assertTrue(textContains(root, "P·A"), "LU-разложение должно вернуть L, U и P");
        onFx(() -> click(root, "QR"));
        assertTrue(textContains(root, "Проверка Q·R"), "QR должен проверить разложение");
        onFx(() -> click(root, "SVD"));
        assertTrue(textContains(root, "Сингулярные числа"), "SVD должен вернуть сингулярные числа");
        onFx(() -> click(root, "Спектр (общий)"));
        assertTrue(textContains(root, "Фаддеев"), "Общий спектр должен вернуть метод");
        onFx(() -> click(root, "Сложить"));
        assertTrue(textContains(root, "z₁ + z₂"), "Комплексная арифметика должна работать");
        onFx(() -> click(root, "Вычислить контур"));
        assertTrue(textContains(root, "∮"), "Контурный интеграл должен вернуть результат");
        onFx(() -> click(root, "Вычет"));
        assertTrue(textContains(root, "Res(f"), "Вычет должен вернуть значение");
        onFx(() -> click(root, "Тип особенности"));
        assertTrue(textContains(root, "Тип:"), "Классификация особенности должна вернуть тип");
        onFx(() -> click(root, "Ряд Лорана"));
        assertTrue(textContains(root, "c-1"), "Ряд Лорана должен вернуть коэффициенты");

        onFx(() -> lab.showLab(MathLab.ANALYSIS_BASIC));
        onFx(() -> click(root, "Исследовать"));
        assertTrue(textContains(root, "классификация"), "Предел должен показать классификацию");
        onFx(() -> lab.showLab(MathLab.ANALYSIS_ADVANCED));
        onFx(() -> click(root, "Проверить δ"));
        assertTrue(textContains(root, "Максимальное"), "ε-δ проверка должна вернуть отклонение");
        onFx(() -> click(root, "Разложить"));
        assertTrue(textContains(root, "a₀/2"), "Ряд Фурье должен вернуть коэффициенты");

        onFx(() -> lab.showLab(MathLab.CALCULUS));
        onFx(() -> click(root, "Сравнить"));
        assertTrue(textContains(root, "Разница"), "Смена порядка должна сравнить интегралы");
        onFx(() -> click(root, "Поток"));
        assertTrue(textContains(root, "F·n"), "Поток должен вернуть значение");
        onFx(() -> click(root, "Проверить Гаусса"));
        assertTrue(textContains(root, "Гаусс"), "Проверка Гаусса должна вернуть сравнение");
        onFx(() -> click(root, "Стокс по поверхности"));
        assertTrue(textContains(root, "поток rot"), "Стокс должен вернуть поток ротора");
        onFx(() -> click(root, "Гаусс (замкнутая)"));
        assertTrue(textContains(root, "∫∫∫"), "Гаусс должен вернуть объёмный интеграл");

        onFx(() -> lab.showLab(MathLab.DISCRETE));
        onFx(() -> click(root, "BFS"));
        assertTrue(textContains(root, "BFS:"), "Графовый алгоритм должен вернуть обход");
        onFx(() -> click(root, "Крускал"));
        assertTrue(textContains(root, "Суммарный вес"), "Крускал должен вернуть MST");
        onFx(() -> click(root, "Сохранить граф"));
        assertTrue(textContains(root, "сохранён"), "Граф должен сохраниться в прогрессе");
        onFx(() -> click(root, "Загрузить граф"));
        assertTrue(textContains(root, "загружен"), "Граф должен загрузиться из прогресса");

        onFx(() -> lab.showLab(MathLab.ALGORITHMS));
        onFx(() -> click(root, "Умножить"));
        assertTrue(textContains(root, "Проверка BigInteger"), "Карацуба должен проверить результат");

        onFx(() -> lab.showLab(MathLab.CAS));
        onFx(() -> click(root, "Вычислить"));
        assertTrue(textContains(root, "Упрощение"), "CAS должен вернуть результат");
        onFx(() -> click(root, "Решить систему"));
        assertTrue(textContains(root, "Единственное"), "CAS должен решить линейную систему");
        onFx(() -> click(root, "Решить нелинейную"));
        assertTrue(textContains(root, "Невязка"), "CAS должен решить нелинейную систему");

        onFx(() -> lab.showLab(MathLab.NOTEBOOK));
        onFx(() -> click(root, "+ График"));
        onFx(() -> {
            root.applyCss();
            root.layout();
        });
        assertTrue(hasText(root, "График 1"), "Notebook должен показать графическую ячейку");
        assertTrue(hasText(root, "Построить"), "У графика должна быть кнопка построения");
        onFx(() -> click(root, "+ Граф"));
        onFx(() -> {
            root.applyCss();
            root.layout();
        });
        assertTrue(hasText(root, "Граф 2"), "Notebook должен показать графовую ячейку");
        assertTrue(hasText(root, "Вершина"), "У графа должен быть режим добавления вершин");
        assertTrue(hasText(root, "Ребро"), "У графа должен быть режим добавления рёбер");
        assertTrue(hasText(root, "Удалить"), "У графа должен быть режим удаления");
        assertTrue(hasText(root, "Сброс"), "У графа должен быть сброс масштаба");
        onFx(() -> click(root, "+"));
        onFx(() -> click(root, "−"));
        onFx(() -> click(root, "Сброс"));
        assertTrue(hasText(root, "+ Поверхность"), "Верхние действия notebook должны быть видны");
        onFx(() -> click(root, "+ Поверхность"));
        onFx(() -> {
            root.applyCss();
            root.layout();
        });
        assertTrue(hasText(root, "Поверхность 3"), "Notebook должен показать поверхность");
        AtomicReference<ScrollPane> notebookScroll = new AtomicReference<>();
        onFx(() -> {
            root.applyCss();
            root.layout();
            root.lookupAll(".scroll-pane").stream()
                    .filter(ScrollPane.class::isInstance)
                    .map(ScrollPane.class::cast)
                    .filter(scroll -> scroll.getVbarPolicy()
                            == ScrollPane.ScrollBarPolicy.ALWAYS)
                    .findFirst().ifPresent(notebookScroll::set);
        });
        assertNotNull(notebookScroll.get(), "Notebook должен иметь вертикальную прокрутку");
        onFx(() -> assertTrue(
                notebookScroll.get().getContent().getBoundsInLocal().getHeight()
                        > notebookScroll.get().getViewportBounds().getHeight(),
                "Содержимое блокнота должно прокручиваться по вертикали"));
    }

    @Test
    @Timeout(90)
    void mathWorkspaceLocalizesChrome() throws Exception {
        Assumptions.assumeFalse(java.awt.GraphicsEnvironment.isHeadless(),
                "Mathematics UI test требует графическую сессию");
        ensureToolkit();
        try {
            org.example.interviewlab.i18n.I18n.setLanguage("en");
            AtomicReference<Parent> english = new AtomicReference<>();
            onFx(() -> {
                ContentRepository content = ContentRepository.loadDefault();
                ProgressService progress = new ProgressService(
                        new ProgressStore(temp.resolve("en-progress")), content);
                AppContext context = new AppContext(content, progress,
                        new SolutionRunner(temp.resolve("en-runner")), temp);
                MathematicsLabView lab = new MathematicsLabView(context, new Navigator(context));
                Parent root = (Parent) lab.build();
                Scene scene = new Scene(root, 1280, 800);
                ThemeManager.apply(scene);
                lab.showLab(MathLab.LINEAR);
                root.applyCss();
                root.layout();
                english.set(root);
            });
            assertTrue(hasText(english.get(), "Matrices"), "EN: вкладка Matrices");
            assertTrue(hasText(english.get(), "Determinant"), "EN: вкладка Determinant");
            assertTrue(hasText(english.get(), "Solve"), "EN: кнопка Solve");
            assertTrue(hasText(english.get(), "Exact rational matrices"),
                    "EN: описание панели Linear Algebra");
            assertTrue(!hasText(english.get(), "Матрицы"),
                    "EN: русские вкладки не должны отображаться");

            org.example.interviewlab.i18n.I18n.setLanguage("ru");
            AtomicReference<Parent> russian = new AtomicReference<>();
            onFx(() -> {
                ContentRepository content = ContentRepository.loadDefault();
                ProgressService progress = new ProgressService(
                        new ProgressStore(temp.resolve("ru-progress")), content);
                AppContext context = new AppContext(content, progress,
                        new SolutionRunner(temp.resolve("ru-runner")), temp);
                MathematicsLabView lab = new MathematicsLabView(context, new Navigator(context));
                Parent root = (Parent) lab.build();
                Scene scene = new Scene(root, 1280, 800);
                ThemeManager.apply(scene);
                lab.showLab(MathLab.LINEAR);
                root.applyCss();
                root.layout();
                russian.set(root);
            });
            assertTrue(hasText(russian.get(), "Матрицы"), "RU: вкладка Матрицы");
            assertTrue(hasText(russian.get(), "Определитель"), "RU: вкладка Определитель");
            assertTrue(hasText(russian.get(), "Линейная алгебра / матричные вычисления"),
                    "RU: заголовок панели переведён");
            assertTrue(!hasText(russian.get(), "Linear Algebra / Matrix Lab"),
                    "RU: английский заголовок не должен отображаться");
            assertTrue(hasText(russian.get(), "ранг A"), "RU: кнопка rank A переведена");
            assertTrue(!hasText(russian.get(), "rank A"), "RU: rank A не должен отображаться");
        } finally {
            org.example.interviewlab.i18n.I18n.setLanguage("ru");
        }
    }

    private static boolean hasText(Parent root, String expected) {
        java.util.Set<String> texts = new java.util.LinkedHashSet<>();
        collectText(root, texts);
        return texts.stream().anyMatch(text -> text != null && text.contains(expected));
    }

    private static void collectText(javafx.scene.Node node, java.util.Set<String> texts) {
        if (node instanceof javafx.scene.control.Labeled labeled) {
            texts.add(labeled.getText());
        }
        if (node instanceof javafx.scene.control.TabPane tabs) {
            tabs.getTabs().forEach(tab -> texts.add(tab.getText()));
        }
        if (node instanceof javafx.scene.Parent parent) {
            parent.getChildrenUnmodifiable().forEach(child -> collectText(child, texts));
        }
    }

    private static void click(Parent root, String text) {
        Button button = root.lookupAll(".button").stream()
                .filter(Button.class::isInstance)
                .map(Button.class::cast)
                .filter(candidate -> text.equals(candidate.getText()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Кнопка не найдена: " + text));
        button.fire();
        root.applyCss();
        root.layout();
    }

    private static boolean textContains(Parent root, String expected) {
        return root.lookupAll(".text-area").stream()
                .filter(TextArea.class::isInstance)
                .map(TextArea.class::cast)
                .map(TextArea::getText)
                .anyMatch(text -> text != null && text.contains(expected));
    }

    private static void ensureToolkit() {
        try {
            Platform.startup(() -> {
            });
        } catch (IllegalStateException alreadyRunning) {
            // toolkit is initialized once per JVM
        }
    }

    @FunctionalInterface
    private interface FxTask {
        void run() throws Exception;
    }

    private static void onFx(FxTask task) throws Exception {
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                task.run();
            } catch (Throwable error) {
                failure.set(error);
            } finally {
                done.countDown();
            }
        });
        assertTrue(done.await(60, TimeUnit.SECONDS), "FX-задача не завершилась");
        if (failure.get() != null) {
            throw new AssertionError("Ошибка на JavaFX-потоке: " + failure.get(), failure.get());
        }
    }
}
