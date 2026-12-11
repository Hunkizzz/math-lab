package org.example.interviewlab.navigation;

import javafx.scene.Node;
import org.example.interviewlab.AppContext;
import org.example.interviewlab.algorithms.AlgorithmsView;
import org.example.interviewlab.algorithms.VisualizerWorkspace;
import org.example.interviewlab.collections.CollectionsLabView;
import org.example.interviewlab.concurrency.ConcurrencyLabView;
import org.example.interviewlab.dashboard.DashboardView;
import org.example.interviewlab.databases.NoSqlLabView;
import org.example.interviewlab.databases.SqlPlaygroundView;
import org.example.interviewlab.distributed.DistributedLabView;
import org.example.interviewlab.i18n.I18n;
import org.example.interviewlab.interviews.InterviewsView;
import org.example.interviewlab.jvm.JvmLabView;
import org.example.interviewlab.kubernetes.IncidentLabView;
import org.example.interviewlab.kubernetes.KubernetesLabView;
import org.example.interviewlab.learning.*;
import org.example.interviewlab.mathematics.MathematicsLabView;
import org.example.interviewlab.messaging.MessagingLabView;
import org.example.interviewlab.progress.ProgressView;
import org.example.interviewlab.progress.ReviewView;
import org.example.interviewlab.spring.SpringLabView;
import org.example.interviewlab.systemdesign.ArchitectureStudio;
import org.example.interviewlab.systemdesign.SystemDesignView;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

/**
 * Maps a route string to a view. This is the only place that knows concrete view classes, so a
 * new screen is one method plus one case — navigation, history and the shell stay untouched.
 */
public final class ViewRouter {

    private ViewRouter() {
    }

    public static Navigator.Navigation build(String route, AppContext context, Navigator navigator) {
        if (route == null || route.isBlank()) {
            route = "dashboard";
        }
        if (route.startsWith("topics/")) {
            String id = route.substring("topics/".length());
            var topic = context.content().topic(id);
            if (topic.isPresent()) {
                return new Navigator.Navigation(route, new TopicView(topic.get(), context, navigator).build(),
                        topic.get().title(), "Тема · уровень " + topic.get().primaryLevelLabel());
            }
            return notFound(route, context, navigator, "Тема не найдена");
        }
        if (route.startsWith("problems/")) {
            String id = route.substring("problems/".length());
            var problem = context.content().problem(id);
            if (problem.isPresent()) {
                return new Navigator.Navigation(route,
                        new ProblemWorkspace(problem.get(), context, navigator).build(),
                        problem.get().title(),
                        problem.get().category() + " · уровень " + problem.get().level());
            }
            return notFound(route, context, navigator, "Задача не найдена");
        }
        if (route.startsWith("visualizers/")) {
            String id = route.substring("visualizers/".length());
            if (org.example.interviewlab.algorithms.Visualizers.has(id)) {
                var visualizer = org.example.interviewlab.algorithms.Visualizers.create(id);
                return new Navigator.Navigation(route, new VisualizerWorkspace(id, context).build(),
                        visualizer.title(), "Лаборатория · " + visualizer.category());
            }
            return notFound(route, context, navigator, "Визуализатор не найден");
        }
        if (route.startsWith("search/")) {
            String query = URLDecoder.decode(route.substring("search/".length()), StandardCharsets.UTF_8);
            return new Navigator.Navigation(route, new SearchView(query, context, navigator).build(),
                    I18n.tr("title.search"), "Результаты по запросу «" + query + "»");
        }
        if (route.startsWith("design/")) {
            String id = route.substring("design/".length());
            var task = context.content().systemDesignTask(id);
            if (task.isPresent()) {
                return new Navigator.Navigation(route,
                        new SystemDesignView(context, navigator, task.get()).build(),
                        task.get().title(), Section.SYSTEM_DESIGN.title() + " · уровень " + task.get().level());
            }
            return notFound(route, context, navigator, "Задание не найдено");
        }
        if (route.startsWith("incidents/")) {
            String id = route.substring("incidents/".length());
            var incident = context.content().incident(id);
            if (incident.isPresent()) {
                return new Navigator.Navigation(route,
                        new IncidentLabView(incident.get(), context, navigator).build(),
                        incident.get().title(), I18n.tr("title.incident") + " · " + incident.get().service());
            }
            return notFound(route, context, navigator, "Инцидент не найден");
        }

        return switch (route) {
            case "dashboard" -> new Navigator.Navigation(route,
                    new DashboardView(context, navigator).build(), I18n.tr("title.dashboard"),
                    "Обзор подготовки: уровень, прогресс и следующий шаг");
            case "path" -> new Navigator.Navigation(route,
                    new LearningPathView(context, navigator).build(), I18n.tr("title.path"),
                    "Карта обучения и зависимости тем");
            case "algorithms" -> new Navigator.Navigation(route,
                    new AlgorithmsView(context, navigator).build(), I18n.tr("title.algorithms"),
                    "Визуализаторы и каталог задач");
            case "sandbox" -> new Navigator.Navigation(route,
                    new org.example.interviewlab.sandbox.SandboxView(context).build(),
                    I18n.tr("title.sandbox"),
                    "Свободный Java-код: выполнение в песочнице с лимитами");
            case "progress" -> new Navigator.Navigation(route,
                    new ProgressView(context, navigator).build(), I18n.tr("title.progress"),
                    "Статистика подготовки, достижения и диагностика");
            case "review" -> new Navigator.Navigation(route,
                    new ReviewView(context, navigator).build(), I18n.tr("title.review"),
                    "Интервальное повторение");
            case "sql-playground" -> new Navigator.Navigation(route,
                    new SqlPlaygroundView(context).build(), I18n.tr("title.sql-playground"),
                    "Запросы, EXPLAIN и транзакции на встроенной H2");
            case "messaging-lab" -> new Navigator.Navigation(route,
                    new MessagingLabView().build(), I18n.tr("title.messaging-lab"),
                    "Kafka и RabbitMQ: partitions, offsets, ack, DLQ");
            case "k8s-lab" -> new Navigator.Navigation(route,
                    new KubernetesLabView(context, navigator).build(), I18n.tr("title.k8s-lab"),
                    "Кластер, probes, resources и инциденты");
            case "design-studio" -> new Navigator.Navigation(route,
                    new ArchitectureStudio(context, navigator, null).build(), I18n.tr("title.design-studio"),
                    "Диаграммы компонентов и сохранение решений");
            case "system-design" -> new Navigator.Navigation(route,
                    new SystemDesignView(context, navigator, null).build(), I18n.tr("title.system-design"),
                    "Задания на проектирование систем");
            case "math-lab" -> new Navigator.Navigation(route,
                    new MathematicsLabView(context, navigator).build(), I18n.tr("title.math-lab"),
                    "Матрицы, пределы, Тейлор, интегралы, CAS, notebook");
            case "jdoc" -> new Navigator.Navigation(route,
                    new org.example.interviewlab.jdoc.ui.JDocView(context, navigator).build(),
                    I18n.tr("title.jdoc"),
                    "Документы, связи, поиск и действия приложения");
            case "interviews" -> new Navigator.Navigation(route,
                    new InterviewsView(context, navigator).build(), I18n.tr("title.interviews"),
                    "Таймер, теория, проектирование и живой код");
            case "collections-lab" -> new Navigator.Navigation(route,
                    new CollectionsLabView(context, navigator).build(), I18n.tr("title.collections-lab"),
                    "Стоимость операций и рост ArrayList");
            case "jvm-lab" -> new Navigator.Navigation(route,
                    new JvmLabView(context).build(), I18n.tr("title.jvm-lab"),
                    "Stack, heap, string pool, boxing, pass-by-value");
            case "concurrency-lab" -> new Navigator.Navigation(route,
                    new ConcurrencyLabView(context).build(), I18n.tr("title.concurrency-lab"),
                    "Race condition, deadlock и visibility");
            case "spring-lab" -> new Navigator.Navigation(route,
                    new SpringLabView().build(), I18n.tr("title.spring-lab"),
                    "Bean lifecycle, прокси и транзакции");
            case "distributed-lab" -> new Navigator.Navigation(route,
                    new DistributedLabView().build(), I18n.tr("title.distributed-lab"),
                    "Репликация, кворум и CAP-компромисс");
            case "nosql-lab" -> new Navigator.Navigation(route,
                    new NoSqlLabView().build(), I18n.tr("title.nosql-lab"),
                    "TTL, eviction и модели данных");
            default -> section(route, context, navigator);
        };
    }

    private static Navigator.Navigation section(String route, AppContext context, Navigator navigator) {
        Section target = Section.byId(route);
        if (target == Section.DASHBOARD && !route.equals("dashboard")) {
            return new Navigator.Navigation("dashboard",
                    new DashboardView(context, navigator).build(), I18n.tr("title.dashboard"), "Обзор подготовки");
        }
        return new Navigator.Navigation(route, new SectionView(target, context, navigator).build(),
                target.title(), sectionSubtitle(target));
    }

    private static String sectionSubtitle(Section section) {
        return switch (section) {
            case JAVA_CORE -> "Язык, контракты и Stream API";
            case COLLECTIONS -> "Структуры данных и их стоимость";
            case JVM -> "Классы, память, GC, bytecode";
            case CONCURRENCY -> "JMM, синхронизация, пулы потоков";
            case SPRING -> "IoC, прокси, транзакции";
            case DATABASES -> "SQL, индексы, MVCC, NoSQL";
            case MESSAGING -> "Kafka, RabbitMQ, гарантии доставки";
            case DISTRIBUTED -> "CAP, репликация, консенсус";
            case KUBERNETES -> "Workloads, resources, SRE";
            case SYSTEM_DESIGN -> "Требования, оценки, архитектура";
            case MATHEMATICS -> "Линейная алгебра, анализ, дискретная математика";
            case ARCHITECTURE -> "C4, DDD, границы сервисов";
            default -> "Учебные материалы";
        };
    }

    private static Navigator.Navigation notFound(String route, AppContext context, Navigator navigator,
                                                 String message) {
        Node view = new SectionView(Section.DASHBOARD, context, navigator).build();
        return new Navigator.Navigation(route, view, "Не найдено", message);
    }
}
