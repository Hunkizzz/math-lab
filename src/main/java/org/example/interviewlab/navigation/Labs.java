package org.example.interviewlab.navigation;

import java.util.ArrayList;
import java.util.List;

/**
 * Interactive labs attached to a section. Only implemented labs are listed — no dead links.
 */
public final class Labs {

    private Labs() {
    }

    public static List<LabLink> forSection(String section) {
        List<LabLink> labs = new ArrayList<>();
        switch (section) {
            case "collections" -> {
                labs.add(new LabLink("visualizers/hashmap-put", "HashMap Lab",
                        "Хеширование, коллизии, resize — на реальной модели структуры", "▤"));
                labs.add(new LabLink("collections-lab", "Collections Playground",
                        "Сравнение ArrayList / LinkedList / TreeMap / PriorityQueue по операциям", "◫"));
            }
            case "jvm" -> labs.add(new LabLink("jvm-lab", "Java Memory Lab",
                    "Stack frames, heap objects, ссылки, GC-достижимость", "⚙"));
            case "concurrency" -> labs.add(new LabLink("concurrency-lab", "Concurrency Lab",
                    "Потоки, interleaving, гонки, visibility, deadlock", "⚡"));
            case "spring" -> labs.add(new LabLink("spring-lab", "Spring Lab",
                    "Bean lifecycle, прокси, @Transactional и self-invocation", "❖"));
            case "databases" -> {
                labs.add(new LabLink("sql-playground", "SQL Playground",
                        "Реальные запросы, EXPLAIN, транзакции и уровни изоляции", "⌗"));
                labs.add(new LabLink("nosql-lab", "NoSQL & Redis Lab",
                        "Структуры данных, TTL, eviction, distributed lock", "◈"));
            }
            case "messaging" -> labs.add(new LabLink("messaging-lab", "Messaging Lab",
                    "Kafka partitions/offsets и RabbitMQ routing/ack — учебные симуляторы", "⇄"));
            case "kubernetes" -> labs.add(new LabLink("k8s-lab", "Kubernetes & Incident Lab",
                    "Кластер, probes, resources, rollout и диагностика инцидентов", "☸"));
            case "distributed" -> labs.add(new LabLink("distributed-lab", "Distributed Systems Lab",
                    "Репликация, кворум, CAP-компромиссы и частичные отказы", "⬡"));
            case "mathematics" -> labs.add(new LabLink("math-lab", "Mathematics Lab",
                    "Пошаговые алгоритмы высшей математики: Евклид, решето, Гаусс, Паскаль, градиент", "∑"));
            case "system-design", "architecture" -> labs.add(new LabLink("design-studio", "Architecture Studio",
                    "Диаграммы компонентов, связи и сохранение решений", "▣"));
            default -> {
            }
        }
        return labs;
    }

    public static List<LabLink> all() {
        List<LabLink> all = new ArrayList<>();
        for (Section section : Section.values()) {
            all.addAll(forSection(section.id()));
        }
        return all;
    }

    public record LabLink(String route, String title, String description, String icon) {
    }
}
