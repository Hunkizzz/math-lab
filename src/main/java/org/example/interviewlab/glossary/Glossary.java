package org.example.interviewlab.glossary;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Small built-in glossary used for in-text term navigation.
 *
 * <p>Terms are highlighted inside topic/interview Markdown; a click opens a definition popup.
 * The glossary is data ({@code content/glossary.json}) and can be extended without code changes.</p>
 */
public final class Glossary {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final List<Entry> ENTRIES = load();
    private static final Map<String, Entry> BY_LOWER = index();
    private static final Pattern PATTERN = buildPattern();
    private Glossary() {
    }

    public static List<Entry> entries() {
        return ENTRIES;
    }

    public static Optional<Entry> find(String term) {
        return term == null ? Optional.empty()
                : Optional.ofNullable(BY_LOWER.get(term.toLowerCase(Locale.ROOT)));
    }

    /**
     * Matches any known term as a whole word, case-insensitively.
     */
    public static Pattern pattern() {
        return PATTERN;
    }

    private static Pattern buildPattern() {
        if (ENTRIES.isEmpty()) {
            return Pattern.compile("(?!)");
        }
        List<Entry> sorted = new ArrayList<>(ENTRIES);
        sorted.sort(Comparator.comparingInt((Entry entry) -> entry.term().length()).reversed());
        String alternatives = sorted.stream()
                .map(Entry::term)
                .map(Pattern::quote)
                .reduce((left, right) -> left + "|" + right)
                .orElse("(?!)");
        return Pattern.compile("(?iu)(?<![\\p{L}\\p{N}_])(" + alternatives + ")(?![\\p{L}\\p{N}_])");
    }

    private static List<Entry> load() {
        try (InputStream stream = Glossary.class.getResourceAsStream("/content/glossary.json")) {
            if (stream == null) {
                return List.of();
            }
            List<Entry> loaded = MAPPER.readValue(stream, new TypeReference<List<Entry>>() {
            });
            return List.copyOf(loaded);
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось прочитать glossary.json", e);
        }
    }

    private static Map<String, Entry> index() {
        Map<String, Entry> map = new LinkedHashMap<>();
        for (Entry entry : ENTRIES) {
            map.put(entry.term().toLowerCase(Locale.ROOT), entry);
        }
        return map;
    }

    public record Entry(String term, String definition, String topicId) {
    }
}
