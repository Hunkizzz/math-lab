package org.example.interviewlab.spring;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.example.interviewlab.ui.Ui;

import java.util.List;

/**
 * Spring internals lab: bean lifecycle, proxy-based AOP and transaction boundaries.
 *
 * <p>Scenario steps are teaching models of Spring's documented behaviour (proxy interception,
 * self-invocation, propagation). No Spring container is started.</p>
 */
public final class SpringLabView {

    public Node build() {
        VBox page = Ui.page();
        Label title = Ui.label("Spring Lab", "h1");
        Label subtitle = Ui.label("Жизненный цикл бина, прокси и границы транзакций. Модель объясняет "
                + "поведение Spring, но не запускает контейнер: это учебная симуляция.", "muted");
        subtitle.setWrapText(true);
        subtitle.setMaxWidth(1000);

        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getTabs().addAll(
                new Tab("Bean lifecycle", player(lifecycle())),
                new Tab("Proxy и self-invocation", player(proxy())),
                new Tab("Транзакции", player(transactions())));
        VBox.setVgrow(tabs, Priority.ALWAYS);
        tabs.setPrefHeight(600);
        page.getChildren().addAll(title, subtitle, tabs);
        return Ui.scroll(page);
    }

    private List<Stage> lifecycle() {
        return List.of(
                new Stage("1. Загрузка определений",
                        "ApplicationContext читает конфигурацию и создаёт BeanDefinition: класс, scope, "
                                + "зависимости, init/destroy методы.", List.of("BeanDefinition: orderService")),
                new Stage("2. Instantiation",
                        "Контейнер вызывает конструктор (или фабричный метод). Бин существует, но "
                                + "зависимости ещё не внедрены.", List.of("orderService: создан")),
                new Stage("3. Populate properties",
                        "Внедрение зависимостей: конструктор, сеттеры, поля. Для constructor injection "
                                + "этот этап фактически совпадает с созданием.", List.of("repository: внедрён")),
                new Stage("4. Aware-интерфейсы",
                        "BeanNameAware, BeanFactoryAware, ApplicationContextAware — бин получает доступ "
                                + "к инфраструктуре контейнера.", List.of("setBeanName(\"orderService\")")),
                new Stage("5. BeanPostProcessor: before",
                        "postProcessBeforeInitialization: здесь работают @PostConstruct-обработчики, "
                                + "прокси и кастомные BPP.", List.of("@PostConstruct ещё не вызван")),
                new Stage("6. Initialization",
                        "afterPropertiesSet (InitializingBean) → init-method. Валидация конфигурации, "
                                + "прогрев кэшей.", List.of("afterPropertiesSet()", "init-method")),
                new Stage("7. BeanPostProcessor: after",
                        "postProcessAfterInitialization — типичное место создания AOP-прокси. Именно поэтому "
                                + "self-invocation не проходит через прокси.", List.of("создан прокси orderService")),
                new Stage("8. Ready",
                        "Бин в контейнере, прокси отдаётся потребителям. Singleton создаётся при старте "
                                + "(eager) или по запросу (lazy).", List.of("context.getBean(OrderService.class)")),
                new Stage("9. Destruction",
                        "@PreDestroy → destroy (DisposableBean) → destroy-method при закрытии контекста.",
                        List.of("@PreDestroy", "destroy()")));
    }

    private List<Stage> proxy() {
        return List.of(
                new Stage("1. Внешний вызов",
                        "Клиент вызывает orderService.placeOrder(). Переменная содержит прокси, а не "
                                + "исходный объект.", List.of("client → proxy")),
                new Stage("2. Перехват",
                        "Прокси (JDK dynamic proxy или CGLIB) применяет advice: транзакция, логирование, "
                                + "@Cacheable.", List.of("proxy: before-advice")),
                new Stage("3. Открытие транзакции",
                        "@Transactional advice открывает транзакцию до входа в целевой метод.",
                        List.of("TransactionInterceptor: begin")),
                new Stage("4. Вызов target",
                        "Прокси вызывает метод реального объекта. Только здесь выполняется бизнес-логика.",
                        List.of("target.placeOrder()")),
                new Stage("5. Self-invocation",
                        "Внутри target вызывается this.validate() — это прямой вызов, прокси не участвует. "
                                + "@Transactional на validate() игнорируется.", List.of("this.validate() — без прокси")),
                new Stage("6. Завершение",
                        "После target прокси коммитит или откатывает транзакцию, затем применяет "
                                + "after-advice.", List.of("commit / rollback")),
                new Stage("7. Вывод",
                        "Для нового поведения нужен вызов через прокси: вынести метод в другой бин, "
                                + "использовать self-injection или TransactionTemplate.",
                        List.of("другой бин → proxy → новая транзакция")));
    }

    private List<Stage> transactions() {
        return List.of(
                new Stage("1. REQUIRED (внешний)",
                        "Внешний метод @Transactional(REQUIRED) открывает транзакцию T1.",
                        List.of("T1: begin")),
                new Stage("2. REQUIRED (внутренний)",
                        "Внутренний бин с REQUIRED присоединяется к T1: новой транзакции нет.",
                        List.of("T1: участвует")),
                new Stage("3. Исключение во внутреннем",
                        "RuntimeException помечает T1 rollback-only. Даже если внешний метод поймал "
                                + "исключение, коммит даст UnexpectedRollbackException.",
                        List.of("T1: rollback-only")),
                new Stage("4. REQUIRES_NEW",
                        "Если внутренний объявлен REQUIRES_NEW, он приостанавливает T1 и открывает T2.",
                        List.of("T1: suspended", "T2: begin")),
                new Stage("5. Откат T2",
                        "Падение внутреннего откатывает только T2 — внешняя T1 может продолжить работу.",
                        List.of("T2: rollback", "T1: active")),
                new Stage("6. NESTED",
                        "NESTED использует savepoint: откат внутреннего возвращает T1 к savepoint, "
                                + "не уничтожая её.", List.of("savepoint: before inner")),
                new Stage("7. Self-invocation",
                        "При вызове через this @Transactional не применяется вообще — ни REQUIRED, "
                                + "ни REQUIRES_NEW не сработают.", List.of("нет advice → нет транзакции")),
                new Stage("8. Проверка",
                        "Rollback по умолчанию только для RuntimeException/Error; checked-исключение "
                                + "требует rollbackFor или явного setRollbackOnly.",
                        List.of("rollbackFor = CheckedException.class")));
    }

    private Node player(List<Stage> stages) {
        VBox box = new VBox(10);
        box.setPadding(new javafx.geometry.Insets(10));
        Label progress = Ui.label("", "muted", "small");
        Label title = Ui.label("", "h2");
        Label detail = Ui.label("", "small");
        detail.setWrapText(true);
        VBox rows = new VBox(4);
        final int[] index = {0};

        GridPane table = new GridPane();
        table.setHgap(20);
        table.setVgap(4);

        Runnable render = () -> {
            Stage stage = stages.get(index[0]);
            progress.setText("Шаг " + (index[0] + 1) + " из " + stages.size());
            title.setText(stage.title());
            detail.setText(stage.detail());
            table.getChildren().clear();
            rows.getChildren().clear();
            int row = 0;
            for (String line : stage.rows()) {
                Label label = Ui.label(line, "mono", "small");
                label.setWrapText(true);
                table.add(label, 0, row++);
            }
        };

        HBox controls = new HBox(8,
                Ui.button("← Назад", () -> {
                    if (index[0] > 0) {
                        index[0]--;
                        render.run();
                    }
                }),
                Ui.button("Вперёд →", () -> {
                    if (index[0] < stages.size() - 1) {
                        index[0]++;
                        render.run();
                    }
                }),
                Ui.button("Сначала", () -> {
                    index[0] = 0;
                    render.run();
                }));
        controls.setAlignment(Pos.CENTER_LEFT);
        render.run();

        VBox state = new VBox(6, Ui.label("Состояние контейнера / транзакции", "h3"), table);
        state.getStyleClass().add("card");
        box.getChildren().addAll(progress, title, detail, state, controls);
        return box;
    }

    private record Stage(String title, String detail, List<String> rows) {
    }
}
