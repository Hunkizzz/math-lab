package org.example.interviewlab.content;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.module.paramnames.ParameterNamesModule;

import java.io.IOException;
import java.io.InputStream;
import java.util.*;

/**
 * Loads the whole study catalogue from JSON resources.
 *
 * <p>The catalogue is pure data: adding topics or problems means adding JSON and listing the file
 * in {@code content/manifest.json}. Navigation, search, progress and the workspace are generic.</p>
 */
public final class ContentRepository {

    private static final String MANIFEST = "content/manifest.json";

    private final ContentManifest manifest;
    private final Map<String, Topic> topics;
    private final Map<String, Problem> problems;
    private final List<LearningStage> stages;
    private final List<SystemDesignTask> systemDesign;
    private final List<IncidentScenario> incidents;
    private final List<InterviewBankItem> interviewBank;

    private ContentRepository(ContentManifest manifest,
                              Map<String, Topic> topics,
                              Map<String, Problem> problems,
                              List<LearningStage> stages,
                              List<SystemDesignTask> systemDesign,
                              List<IncidentScenario> incidents,
                              List<InterviewBankItem> interviewBank) {
        this.manifest = manifest;
        this.topics = topics;
        this.problems = problems;
        this.stages = stages;
        this.systemDesign = systemDesign;
        this.incidents = incidents;
        this.interviewBank = interviewBank;
    }

    public static ObjectMapper mapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new ParameterNamesModule());
        mapper.registerModule(new JavaTimeModule());
        mapper.enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        mapper.enable(DeserializationFeature.READ_UNKNOWN_ENUM_VALUES_USING_DEFAULT_VALUE);
        return mapper;
    }

    public static ContentRepository loadDefault() {
        return load(path -> {
            InputStream stream = ContentRepository.class.getClassLoader().getResourceAsStream(path);
            if (stream == null) {
                throw new IllegalStateException("Content resource not found on classpath: " + path);
            }
            return stream;
        });
    }

    /**
     * Loads from any resource provider; used by tests to load a temporary catalogue.
     */
    public static ContentRepository load(ResourceProvider provider) {
        ObjectMapper mapper = mapper();
        try {
            ContentManifest manifest;
            try (InputStream stream = provider.open(MANIFEST)) {
                manifest = mapper.readValue(stream, ContentManifest.class);
            }

            Map<String, Topic> topics = new LinkedHashMap<>();
            for (String path : manifest.topics()) {
                for (Topic topic : readList(mapper, provider, path, new TypeReference<List<Topic>>() {
                })) {
                    put(topics, topic.id(), topic, path);
                }
            }

            Map<String, Problem> problems = new LinkedHashMap<>();
            for (String path : manifest.problems()) {
                for (Problem problem : readList(mapper, provider, path, new TypeReference<List<Problem>>() {
                })) {
                    put(problems, problem.id(), problem, path);
                }
            }

            List<LearningStage> stages = manifest.learningPath() == null ? List.of()
                    : readList(mapper, provider, manifest.learningPath(), new TypeReference<List<LearningStage>>() {
            });
            List<SystemDesignTask> systemDesign = manifest.systemDesign() == null ? List.of()
                    : readList(mapper, provider, manifest.systemDesign(), new TypeReference<List<SystemDesignTask>>() {
            });
            List<IncidentScenario> incidents = manifest.incidents() == null ? List.of()
                    : readList(mapper, provider, manifest.incidents(), new TypeReference<List<IncidentScenario>>() {
            });
            List<InterviewBankItem> interviewBank = manifest.interviewBank() == null ? List.of()
                    : readList(mapper, provider, manifest.interviewBank(), new TypeReference<List<InterviewBankItem>>() {
            });

            return new ContentRepository(manifest, topics, problems, List.copyOf(stages),
                    List.copyOf(systemDesign), List.copyOf(incidents), List.copyOf(interviewBank));
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load content catalogue: " + e.getMessage(), e);
        }
    }

    private static <T> void put(Map<String, T> target, String id, T value, String source) {
        if (id == null || id.isBlank()) {
            throw new IllegalStateException("Blank id in " + source);
        }
        if (target.putIfAbsent(id, value) != null) {
            throw new IllegalStateException("Duplicate id '" + id + "' in " + source);
        }
    }

    private static <T> List<T> readList(ObjectMapper mapper, ResourceProvider provider,
                                        String path, TypeReference<List<T>> type) throws IOException {
        try (InputStream stream = provider.open(path)) {
            List<T> values = mapper.readValue(stream, type);
            return values == null ? List.of() : values;
        }
    }

    public ContentManifest manifest() {
        return manifest;
    }

    // ------------------------------------------------------------------ queries

    public List<Topic> topics() {
        return List.copyOf(topics.values());
    }

    public List<Problem> problems() {
        return List.copyOf(problems.values());
    }

    public Optional<Topic> topic(String id) {
        return Optional.ofNullable(topics.get(id));
    }

    public Optional<Problem> problem(String id) {
        return Optional.ofNullable(problems.get(id));
    }

    public List<Topic> topicsBySection(String section) {
        return topics.values().stream().filter(topic -> section.equals(topic.section())).toList();
    }

    public List<String> sections() {
        List<String> sections = new ArrayList<>();
        for (Topic topic : topics.values()) {
            if (!sections.contains(topic.section())) {
                sections.add(topic.section());
            }
        }
        return sections;
    }

    public List<Problem> problemsByCategory() {
        List<Problem> sorted = new ArrayList<>(problems.values());
        sorted.sort(Comparator.comparing(Problem::category).thenComparingInt(Problem::level)
                .thenComparing(Problem::title));
        return sorted;
    }

    public List<String> categories() {
        List<String> categories = new ArrayList<>();
        for (Problem problem : problemsByCategory()) {
            if (!categories.contains(problem.category())) {
                categories.add(problem.category());
            }
        }
        return categories;
    }

    public List<Problem> problemsByLevel(int level) {
        return problems.values().stream().filter(problem -> problem.level() == level).toList();
    }

    public List<LearningStage> stages() {
        return stages;
    }

    public List<SystemDesignTask> systemDesignTasks() {
        return systemDesign;
    }

    public Optional<SystemDesignTask> systemDesignTask(String id) {
        return systemDesign.stream().filter(task -> task.id().equals(id)).findFirst();
    }

    public List<IncidentScenario> incidents() {
        return incidents;
    }

    public Optional<IncidentScenario> incident(String id) {
        return incidents.stream().filter(scenario -> scenario.id().equals(id)).findFirst();
    }

    public List<InterviewBankItem> interviewBank() {
        return interviewBank;
    }

    public List<InterviewBankItem> interviewBank(String category) {
        return interviewBank.stream().filter(item -> item.category().equalsIgnoreCase(category)).toList();
    }

    public List<SearchHit> search(String query) {
        String needle = query == null ? "" : query.strip().toLowerCase(Locale.ROOT);
        if (needle.isEmpty()) {
            return List.of();
        }
        List<SearchHit> hits = new ArrayList<>();
        for (Topic topic : topics.values()) {
            String haystack = (topic.title() + " " + topic.summary() + " " + String.join(" ", topic.tags()))
                    .toLowerCase(Locale.ROOT);
            String body = topic.sections().toString().toLowerCase(Locale.ROOT);
            if (haystack.contains(needle) || body.contains(needle)) {
                hits.add(new SearchHit("topic", topic.id(), topic.title(), topic.summary()));
            }
        }
        for (Problem problem : problems.values()) {
            String haystack = (problem.title() + " " + problem.category() + " " + String.join(" ", problem.tags())
                    + " " + problem.statement().description()).toLowerCase(Locale.ROOT);
            if (haystack.contains(needle)) {
                hits.add(new SearchHit("problem", problem.id(), problem.title(),
                        problem.category() + " · " + problem.difficulty().russian()));
            }
        }
        for (SystemDesignTask task : systemDesign) {
            if ((task.title() + " " + task.prompt()).toLowerCase(Locale.ROOT).contains(needle)) {
                hits.add(new SearchHit("design", task.id(), task.title(), "System Design"));
            }
        }
        for (IncidentScenario scenario : incidents) {
            if ((scenario.title() + " " + scenario.summary()).toLowerCase(Locale.ROOT).contains(needle)) {
                hits.add(new SearchHit("incident", scenario.id(), scenario.title(), "Incident Lab"));
            }
        }
        hits.sort(Comparator.comparing(SearchHit::kind).thenComparing(SearchHit::title));
        return hits;
    }

    // ------------------------------------------------------------------ search

    public List<Problem> related(String problemId) {
        Problem problem = problems.get(problemId);
        if (problem == null) {
            return List.of();
        }
        List<Problem> related = new ArrayList<>();
        for (String id : problem.related()) {
            Problem candidate = problems.get(id);
            if (candidate != null) {
                related.add(candidate);
            }
        }
        return related;
    }

    public List<Topic> prerequisitesOf(Problem problem) {
        List<Topic> result = new ArrayList<>();
        for (String prerequisite : problem.prerequisites()) {
            Topic topic = topics.get(prerequisite);
            if (topic != null) {
                result.add(topic);
            }
        }
        return result;
    }

    /**
     * Abstraction over classpath/disk so tests can load fixtures.
     */
    @FunctionalInterface
    public interface ResourceProvider {
        InputStream open(String path) throws IOException;
    }

    public record SearchHit(String kind, String id, String title, String subtitle) {
    }
}
