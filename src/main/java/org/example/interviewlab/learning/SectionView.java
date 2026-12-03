package org.example.interviewlab.learning;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.example.interviewlab.AppContext;
import org.example.interviewlab.content.Problem;
import org.example.interviewlab.content.Topic;
import org.example.interviewlab.navigation.Labs;
import org.example.interviewlab.navigation.Navigator;
import org.example.interviewlab.navigation.Section;
import org.example.interviewlab.ui.Cards;
import org.example.interviewlab.ui.Ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Generic section page: study topics, attached labs and related practice.
 */
public final class SectionView {

    private static final Map<String, String> DESCRIPTIONS = Map.ofEntries(
            Map.entry("java-core", "Язык и его контракты: ООП, generics и стирание типов, исключения, "
                    + "equals/hashCode, иммутабельность, Stream API. То, о чём спрашивают в первые 20 минут."),
            Map.entry("collections", "Collections Framework изнутри: стоимость операций, хеширование, resize, "
                    + "красно-чёрные деревья, кучи и конкурентные коллекции."),
            Map.entry("jvm", "Устройство виртуальной машины: загрузка классов, память, сборка мусора, bytecode и JIT. "
                    + "Здесь начинаются ответы уровня Senior."),
            Map.entry("concurrency", "Java Memory Model, happens-before, синхронизация, атомики, пулы потоков, "
                    + "CompletableFuture и диагностика deadlock/livelock."),
            Map.entry("spring", "IoC, жизненный цикл бинов, прокси и AOP, границы транзакций, MVC и тестирование. "
                    + "Причины, а не только аннотации."),
            Map.entry("databases", "SQL, JOIN-алгоритмы, индексы, планы запросов, MVCC и уровни изоляции, "
                    + "NoSQL и Redis. С проверкой на реальной встроенной БД."),
            Map.entry("messaging", "Kafka и RabbitMQ: гарантии доставки, партиционирование, offset, "
                    + "идемпотентность, Outbox и обработка отказов."),
            Map.entry("distributed", "CAP и PACELC, модели согласованности, репликация, шардирование, консенсус "
                    + "и паттерны устойчивости."),
            Map.entry("kubernetes", "Pods, Deployments, probes, requests/limits, autoscaling, сеть и SRE-практики: "
                    + "SLI/SLO, error budget, инциденты."),
            Map.entry("system-design", "Декомпозиция требований, оценка нагрузки, кэширование, выбор хранилищ "
                    + "и защита trade-offs перед интервьюером."),
            Map.entry("architecture", "C4, DDD, границы сервисов, миграция монолита, версионирование API "
                    + "и безопасность архитектуры."),
            Map.entry("algorithms", "Паттерны алгоритмических интервью с пошаговой визуализацией."),
            Map.entry("mathematics", "Инженерная математика: НОД и Безу, модульная арифметика, решето, метод Гаусса, комбинаторика, численные методы и оптимизация — как исполняемые алгоритмы."));

    private final Section section;
    private final AppContext context;
    private final Navigator navigator;

    public SectionView(Section section, AppContext context, Navigator navigator) {
        this.section = section;
        this.context = context;
        this.navigator = navigator;
    }

    public Node build() {
        VBox page = Ui.page();
        page.getChildren().add(header());

        List<Labs.LabLink> labs = Labs.forSection(section.id());
        if (!labs.isEmpty()) {
            page.getChildren().add(labsCard(labs));
        }

        if ("system-design".equals(section.id())) {
            page.getChildren().add(designTasks());
        }

        List<Topic> topics = context.content().topicsBySection(section.id());
        VBox topicList = new VBox(10);
        topicList.getChildren().add(Ui.label("Темы", "h2"));
        if (topics.isEmpty()) {
            topicList.getChildren().add(Cards.emptyState("Темы не найдены",
                    "Для этого раздела пока нет материалов.", List.of()));
        } else {
            for (Topic topic : topics) {
                topicList.getChildren().add(Cards.topicCard(topic, context, navigator));
            }
        }
        page.getChildren().add(topicList);

        List<Problem> problems = relatedProblems();
        if (!problems.isEmpty()) {
            VBox practice = new VBox(10);
            practice.getChildren().add(Ui.label("Практика", "h2"));
            for (Problem problem : problems.stream().limit(5).toList()) {
                practice.getChildren().add(Cards.problemCard(problem, context, navigator));
            }
            practice.getChildren().add(Ui.ghost("Все задачи →", () -> navigator.navigate("algorithms")));
            page.getChildren().add(practice);
        }

        page.getChildren().add(questionsCard(topics));
        return Ui.scroll(page);
    }

    private Node header() {
        List<Topic> topics = context.content().topicsBySection(section.id());
        long done = topics.stream()
                .filter(topic -> context.progress().state().completedTopics.contains(topic.id()))
                .count();
        double fraction = topics.isEmpty() ? 0 : done / (double) topics.size();

        Label title = Ui.label(section.title(), "h1");
        Label description = Ui.label(DESCRIPTIONS.getOrDefault(section.id(),
                "Материалы раздела и практические задания."), "muted");
        description.setWrapText(true);
        description.setMaxWidth(900);
        var bar = Ui.progress(fraction);
        HBox meta = new HBox(10, Ui.chip("Тем: " + topics.size()),
                Ui.chip("Изучено: " + done, done > 0 ? "ok" : ""),
                Ui.chip("Прогресс: " + Math.round(fraction * 100) + "%", "accent"));
        meta.setAlignment(Pos.CENTER_LEFT);
        return new VBox(8, title, description, meta, bar);
    }

    private Node labsCard(List<Labs.LabLink> labs) {
        VBox card = Ui.card();
        card.getChildren().add(Ui.label("Интерактивные лаборатории", "h2"));
        HBox row = new HBox(10);
        for (Labs.LabLink lab : labs) {
            VBox box = new VBox(4,
                    Ui.label(lab.icon() + "  " + lab.title(), "card-title"),
                    Ui.label(lab.description(), "muted", "small"));
            box.getStyleClass().add("card-flat");
            box.setPrefWidth(330);
            box.setStyle("-fx-cursor: hand;");
            box.setOnMouseClicked(event -> navigator.navigate(lab.route()));
            HBox.setHgrow(box, Priority.ALWAYS);
            row.getChildren().add(box);
        }
        card.getChildren().add(row);
        return card;
    }

    private Node designTasks() {
        VBox card = Ui.card();
        card.getChildren().add(Ui.label("Задания System Design", "h2"));
        for (var task : context.content().systemDesignTasks().stream().limit(8).toList()) {
            HBox row = new HBox(8,
                    Ui.levelBadge(task.level()),
                    Ui.label(task.title(), "card-title"),
                    Ui.hSpacer(),
                    Ui.chip(task.functional().size() + " требований"));
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("card-flat");
            row.setStyle("-fx-cursor: hand;");
            row.setOnMouseClicked(event -> navigator.navigate("design/" + task.id()));
            card.getChildren().add(row);
        }
        card.getChildren().add(Ui.ghost("Все задания →", () -> navigator.navigate("design-studio")));
        return card;
    }

    private List<Problem> relatedProblems() {
        List<Problem> result = new ArrayList<>();
        for (Problem problem : context.content().problemsByCategory()) {
            if (ProblemSections.sectionOf(problem).equals(section.id())) {
                result.add(problem);
            }
        }
        return result;
    }

    private Node questionsCard(List<Topic> topics) {
        VBox card = Ui.card();
        card.getChildren().add(Ui.label("Вопросы интервьюера из этого раздела", "h2"));
        int count = 0;
        for (Topic topic : topics) {
            for (Topic.Question question : topic.questions()) {
                if (count++ >= 6) {
                    break;
                }
                Label q = Ui.label("• " + question.question(), "small");
                q.setWrapText(true);
                card.getChildren().add(q);
            }
            if (count >= 6) {
                break;
            }
        }
        if (count == 0) {
            card.getChildren().add(Ui.label("Вопросы появятся вместе с темами.", "muted", "small"));
        }
        return card;
    }
}
