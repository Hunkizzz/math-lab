package org.example.interviewlab.progress;

import java.util.List;

/**
 * The achievement catalogue. Rules are pure predicates, so they are easy to test.
 */
public final class Achievements {

    private static final List<Achievement> ALL = List.of(
            new Achievement("first-algorithm", "First Algorithm",
                    "Решить первую алгоритмическую задачу", "◆",
                    (state, content) -> solved(state) >= 1),
            new Achievement("problem-solver-10", "Problem Solver",
                    "Решить 10 задач", "◈",
                    (state, content) -> solved(state) >= 10),
            new Achievement("algorithm-master", "Algorithm Master",
                    "Решить 25 задач", "✦",
                    (state, content) -> solved(state) >= 25),
            new Achievement("tree-explorer", "Tree Explorer",
                    "Решить задачу по деревьям", "🌳",
                    (state, content) -> state.problems.entrySet().stream()
                            .filter(entry -> entry.getValue().solved)
                            .map(entry -> content.problem(entry.getKey()).orElse(null))
                            .anyMatch(problem -> problem != null
                                    && (problem.category().toLowerCase().contains("tree")
                                    || problem.tags().contains("tree")))),
            new Achievement("concurrency-detective", "Concurrency Detective",
                    "Разобрать happens-before и решить задачу по конкурентности", "⚡",
                    (state, content) -> state.completedTopics.contains("concurrency-jmm")
                            && state.problems.entrySet().stream()
                            .filter(entry -> entry.getValue().solved)
                            .map(entry -> content.problem(entry.getKey()).orElse(null))
                            .anyMatch(problem -> problem != null
                                    && (problem.tags().contains("concurrency")
                                    || problem.category().toLowerCase().contains("concurrency")))),
            new Achievement("sql-investigator", "SQL Investigator",
                    "Пройти три сценария в SQL Playground", "⌗",
                    (state, content) -> state.counters.getOrDefault("sql:scenarios", 0) >= 3),
            new Achievement("distributed-systems-engineer", "Distributed Systems Engineer",
                    "Изучить три темы по распределённым системам", "⬡",
                    (state, content) -> state.completedTopics.stream()
                            .filter(id -> id.startsWith("dist-")).count() >= 3),
            new Achievement("k8s-operator", "Kubernetes Operator",
                    "Изучить три темы Kubernetes", "☸",
                    (state, content) -> state.completedTopics.stream()
                            .filter(id -> id.startsWith("k8s-")).count() >= 3),
            new Achievement("incident-commander", "Incident Commander",
                    "Успешно разобрать три production-инцидента", "⚠",
                    (state, content) -> state.counters.getOrDefault("incident:solved", 0) >= 3),
            new Achievement("system-designer", "System Designer",
                    "Сохранить архитектурную схему", "▤",
                    (state, content) -> state.counters.getOrDefault("design:saved", 0) >= 1),
            new Achievement("senior-interview-ready", "Senior Interview Ready",
                    "Пройти mock interview на 75+ баллов", "★",
                    (state, content) -> state.interviews.stream().anyMatch(record -> record.score >= 75)),
            new Achievement("architecture-master", "Architecture Master",
                    "Пройти архитектурное интервью на 80+ баллов", "♛",
                    (state, content) -> state.interviews.stream()
                            .anyMatch(record -> record.mode.contains("ARCHITECT") && record.score >= 80)),
            new Achievement("streak-7", "Consistent Engineer",
                    "Заниматься 7 дней подряд", "▲",
                    (state, content) -> state.streak >= 7),
            new Achievement("review-master", "Review Master",
                    "Закрыть 20 задач в Review Queue", "↻",
                    (state, content) -> state.counters.getOrDefault("review:done", 0) >= 20),
            new Achievement("polyglot-engineer", "Full Stack of Knowledge",
                    "Изучить темы минимум в пяти разных разделах", "❖",
                    (state, content) -> state.completedTopics.stream()
                            .map(id -> content.topic(id).map(topic -> topic.section()).orElse(""))
                            .filter(section -> !section.isBlank())
                            .distinct().count() >= 5)
    );

    private Achievements() {
    }

    public static List<Achievement> all() {
        return ALL;
    }

    private static long solved(ProgressState state) {
        return state.problems.values().stream().filter(progress -> progress.solved).count();
    }
}
