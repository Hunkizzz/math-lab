package org.example.interviewlab.interviews;

import org.example.interviewlab.content.ContentRepository;
import org.example.interviewlab.content.InterviewBankItem;
import org.example.interviewlab.content.Problem;
import org.example.interviewlab.content.SystemDesignTask;

import java.util.*;

/**
 * Builds interview sessions and produces an explainable score.
 *
 * <p>Correctness is separated from explanation quality and independence: theory answers are scored
 * by expected-keyword coverage, coding by real test results, and the result reports both the
 * breakdown and the missed areas.</p>
 */
public final class InterviewService {

    private final ContentRepository content;

    public InterviewService(ContentRepository content) {
        this.content = content;
    }

    private static List<String> combine(List<String> first, List<String> second) {
        List<String> merged = new ArrayList<>(first);
        merged.addAll(second);
        return merged;
    }

    /**
     * Fraction of expected keywords present in the answer, 0..100.
     */
    public static int coverage(List<String> keywords, String answer) {
        if (keywords.isEmpty() || answer == null || answer.isBlank()) {
            return 0;
        }
        String normalized = answer.toLowerCase(Locale.ROOT);
        long matched = keywords.stream()
                .filter(keyword -> !keyword.isBlank())
                .filter(keyword -> normalized.contains(keyword.toLowerCase(Locale.ROOT)))
                .count();
        return (int) Math.round(100.0 * matched / keywords.size());
    }

    public Session build(Mode mode, int level, int durationMinutes) {
        List<Item> items = new ArrayList<>();
        String category = switch (mode) {
            case MIXED -> null;
            case JAVA_CORE -> "Java Core";
            case JVM -> "JVM";
            case CONCURRENCY -> "Concurrency";
            case SPRING -> "Spring";
            case DATABASES -> "Databases";
            case MESSAGING -> "Messaging";
            case KUBERNETES -> "Kubernetes / SRE";
            case SYSTEM_DESIGN, ARCHITECTURE -> "System Design";
            case ALGORITHMS -> null;
        };

        if (mode == Mode.ALGORITHMS) {
            items.addAll(codeItems(level));
        } else {
            List<InterviewBankItem> pool = category == null
                    ? content.interviewBank()
                    : content.interviewBank(category);
            List<InterviewBankItem> selected = pool.stream()
                    .sorted(Comparator.comparingInt(item -> Math.abs(item.level() - level)))
                    .limit(5)
                    .toList();
            for (InterviewBankItem item : selected) {
                items.add(new Item(item.id(), item.category(),
                        "System Design".equals(item.category()) ? Kind.DESIGN : Kind.THEORY,
                        item.question(), item.answer(), item.keywords(), null));
            }
            if (category == null) {
                SystemDesignTask design = content.systemDesignTasks().stream()
                        .min(Comparator.comparingInt(task -> Math.abs(task.level() - level)))
                        .orElse(null);
                if (design != null) {
                    items.add(new Item(design.id(), "System Design", Kind.DESIGN,
                            design.prompt()
                                    + "\n\nСформулируйте требования, оценки, схему компонентов, "
                                    + "анализ отказов и минимум два компромисса.",
                            String.join("\n", design.tradeoffs()) + "\n\n" + String.join("\n", design.failureAnalysis()),
                            combine(design.checklist(), design.nonFunctional()), null));
                }
                items.addAll(codeItems(level));
            }
        }
        return new Session(mode.label(), level, durationMinutes, items);
    }

    private List<Item> codeItems(int level) {
        return content.problems().stream()
                .filter(Problem::executable)
                .filter(problem -> problem.signature().params().size() <= 2)
                .min(Comparator.comparingInt(problem -> Math.abs(problem.level() - level)))
                .map(problem -> List.of(new Item(problem.id(), "Algorithms", Kind.CODE,
                        "Реализуйте " + problem.title() + ". " + problem.statement().description(),
                        problem.solution().approach(),
                        List.of(), problem)))
                .orElse(List.of());
    }

    public Result evaluate(Session session, Map<String, Answer> answers) {
        Map<String, List<Integer>> byCategory = new LinkedHashMap<>();
        List<String> missed = new ArrayList<>();
        int theorySum = 0;
        int theoryCount = 0;
        int designSum = 0;
        int designCount = 0;
        int codeSum = 0;
        int codeCount = 0;

        for (Item item : session.items()) {
            Answer answer = answers.getOrDefault(item.id(), Answer.empty());
            int score;
            if (item.kind() == Kind.CODE) {
                score = answer.testsTotal() == 0 ? 0
                        : (int) Math.round(100.0 * answer.testsPassed() / answer.testsTotal());
                codeSum += score;
                codeCount++;
            } else {
                score = coverage(item.keywords(), answer.text());
                if (item.kind() == Kind.DESIGN) {
                    designSum += score;
                    designCount++;
                } else {
                    theorySum += score;
                    theoryCount++;
                }
            }
            if (score < 50) {
                missed.add(item.category());
            }
            byCategory.computeIfAbsent(item.category(), key -> new ArrayList<>()).add(score);
        }

        int theory = theoryCount == 0 ? 0 : theorySum / theoryCount;
        int design = designCount == 0 ? 0 : designSum / designCount;
        int code = codeCount == 0 ? 0 : codeSum / codeCount;

        double theoryWeight = theoryCount > 0 ? 0.55 : 0;
        double designWeight = designCount > 0 ? 0.2 : 0;
        double codeWeight = codeCount > 0 ? 0.25 : 0;
        double weightSum = theoryWeight + designWeight + codeWeight;
        int total = weightSum == 0 ? 0 : (int) Math.round(
                (theory * theoryWeight + design * designWeight + code * codeWeight) / weightSum);

        Map<String, Integer> competencies = new LinkedHashMap<>();
        byCategory.forEach((category, scores) ->
                competencies.put(category, (int) Math.round(scores.stream()
                        .mapToInt(Integer::intValue).average().orElse(0))));

        List<String> strengths = competencies.entrySet().stream()
                .filter(entry -> entry.getValue() >= 70)
                .map(Map.Entry::getKey).toList();
        List<String> weaknesses = competencies.entrySet().stream()
                .filter(entry -> entry.getValue() < 50)
                .map(Map.Entry::getKey).toList();

        List<String> notes = new ArrayList<>();
        notes.add("Теория и объяснение: " + theory + "/100");
        if (designCount > 0) {
            notes.add("Проектирование: " + design + "/100");
        }
        if (codeCount > 0) {
            notes.add("Код и тесты: " + code + "/100");
        }
        notes.add("Проверялась объяснимость: в ответе учитывались ключевые понятия, а не дословное совпадение.");
        if (!missed.isEmpty()) {
            notes.add("Пропущенные темы: " + String.join(", ", missed.stream().distinct().toList()));
        }
        return new Result(total, competencies, List.copyOf(strengths), List.copyOf(weaknesses),
                missed.stream().distinct().toList(), notes);
    }

    public enum Mode {
        MIXED("Mixed Senior Interview"),
        ALGORITHMS("Algorithms"),
        JAVA_CORE("Java Core"),
        JVM("JVM"),
        CONCURRENCY("Concurrency"),
        SPRING("Spring"),
        DATABASES("Databases"),
        MESSAGING("Messaging"),
        KUBERNETES("Kubernetes / SRE"),
        SYSTEM_DESIGN("System Design"),
        ARCHITECTURE("Software Architecture");

        private final String label;

        Mode(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    public enum Kind {
        THEORY, DESIGN, CODE
    }

    public record Item(String id, String category, Kind kind, String prompt, String reference,
                       List<String> keywords, Problem problem) {
        public Item {
            keywords = keywords == null ? List.of() : List.copyOf(keywords);
        }
    }

    public record Session(String mode, int level, int durationMinutes, List<Item> items) {
        public Session {
            items = items == null ? List.of() : List.copyOf(items);
        }
    }

    public record Answer(String text, int testsPassed, int testsTotal) {
        public static Answer empty() {
            return new Answer("", 0, 0);
        }
    }

    public record Result(int score, Map<String, Integer> competencies, List<String> strengths,
                         List<String> weaknesses, List<String> missedTopics, List<String> notes) {
    }
}
