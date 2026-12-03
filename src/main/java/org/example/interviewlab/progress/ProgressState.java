package org.example.interviewlab.progress;

import java.util.*;

/**
 * Persisted user state.
 *
 * <p>A plain mutable POJO on purpose: it is a serialisation format, not domain logic. Services
 * mutate it under a lock and save atomically; views read snapshots.</p>
 */
public class ProgressState {

    public String version = "1";
    public int xp;
    public String theme = "DARK";
    /**
     * UI language tag: "ru" (default) or "en". Content itself stays Russian.
     */
    public String locale = "ru";
    public String editorTheme = "dark";
    public String lastRoute = "dashboard";
    public boolean showHintsByDefault = true;
    public int lastLevelFilter;

    public Set<String> completedTopics = new LinkedHashSet<>();
    public Map<String, ProblemProgress> problems = new LinkedHashMap<>();
    public List<InterviewRecord> interviews = new ArrayList<>();
    public Set<String> achievements = new LinkedHashSet<>();
    public Map<String, Integer> dailyXp = new LinkedHashMap<>();
    public String lastActiveDay = "";
    public int streak;
    public Map<String, ReviewState> review = new LinkedHashMap<>();
    public Map<String, Integer> counters = new LinkedHashMap<>();
    public Map<String, String> notes = new LinkedHashMap<>();
    public Map<String, String> savedDesigns = new LinkedHashMap<>();

    public ProblemProgress problem(String id) {
        return problems.computeIfAbsent(id, key -> new ProblemProgress());
    }

    public int todayXp() {
        return dailyXp.getOrDefault(java.time.LocalDate.now().toString(), 0);
    }

    public Map<String, ProblemProgress> problemsView() {
        return Map.copyOf(problems);
    }
}
