package org.example.interviewlab.progress;

import org.example.interviewlab.content.ContentRepository;
import org.example.interviewlab.content.Problem;
import org.example.interviewlab.content.Topic;

import java.time.LocalDate;
import java.util.*;

/**
 * Read/write facade over {@link ProgressStore} used by every view and lab.
 */
public final class ProgressService {

    private final ProgressStore store;
    private final ContentRepository content;
    private final GamificationService gamification;
    private final ReviewService review;

    public ProgressService(ProgressStore store, ContentRepository content) {
        this.store = store;
        this.content = content;
        this.gamification = new GamificationService(store, content);
        this.review = new ReviewService(store);
    }

    public ProgressStore store() {
        return store;
    }

    public ProgressState state() {
        return store.state();
    }

    public GamificationService gamification() {
        return gamification;
    }

    public ReviewService review() {
        return review;
    }

    public List<Achievement> achievements() {
        return Achievements.all();
    }

    // ------------------------------------------------------------------ events

    public void markTopicCompleted(String topicId) {
        synchronized (store.lock()) {
            ProgressState state = store.state();
            boolean added = state.completedTopics.add(topicId);
            if (added) {
                gamification.awardXp(8, "topic");
                touchActivity();
            }
            gamification.checkAchievements();
            store.save();
        }
    }

    public void toggleTopicCompleted(String topicId) {
        synchronized (store.lock()) {
            if (!store.state().completedTopics.remove(topicId)) {
                store.state().completedTopics.add(topicId);
            }
            store.save();
        }
    }

    public void recordProblemAttempt(Problem problem, String mode, boolean success, int score,
                                     long elapsedMs, int passed, int total, int hintsUsed) {
        synchronized (store.lock()) {
            ProgressState state = store.state();
            ProblemProgress progress = state.problem(problem.id());
            progress.recordAttempt(mode, success, score, elapsedMs, passed, total);
            progress.hintsUsed = Math.max(progress.hintsUsed, hintsUsed);
            if (success) {
                int base = switch (mode) {
                    case "INTERVIEW" -> 45;
                    case "PRACTICE" -> 30;
                    default -> 12;
                };
                int penalty = Math.min(40, hintsUsed * 8);
                int gained = Math.max(5, base - penalty);
                gamification.awardXp(gained, "problem");
                review.schedule(problem.id(), "problem", hintsUsed > 2 ? 3 : 5);
                touchActivity();
            } else {
                review.schedule(problem.id(), "problem", hintsUsed > 0 ? 2 : 1);
                touchActivity();
            }
            gamification.checkAchievements();
            store.save();
        }
    }

    public void recordQuizResult(String itemId, int quality) {
        synchronized (store.lock()) {
            review.schedule(itemId, "topic", quality);
            if (quality >= 3) {
                gamification.awardXp(6, "review");
            }
            touchActivity();
            gamification.checkAchievements();
            store.save();
        }
    }

    public void recordInterview(InterviewRecord record) {
        synchronized (store.lock()) {
            store.state().interviews.add(record);
            gamification.awardXp(80 + record.score / 2, "interview");
            touchActivity();
            gamification.checkAchievements();
            store.save();
        }
    }

    public void recordVisualizerRun(String visualizerId) {
        synchronized (store.lock()) {
            ProgressState state = store.state();
            int runs = state.counters.merge("visualizer:" + visualizerId, 1, Integer::sum);
            if (runs == 1) {
                gamification.awardXp(4, "visualizer");
            }
            touchActivity();
            gamification.checkAchievements();
            store.save();
        }
    }

    public void incrementCounter(String key, int amount) {
        synchronized (store.lock()) {
            store.state().counters.merge(key, amount, Integer::sum);
            gamification.checkAchievements();
            store.save();
        }
    }

    public int counter(String key) {
        return store.state().counters.getOrDefault(key, 0);
    }

    public void saveDesign(String designId, String json) {
        synchronized (store.lock()) {
            store.state().savedDesigns.put(designId, json);
            gamification.awardXp(15, "design");
            store.state().counters.merge("design:saved", 1, Integer::sum);
            touchActivity();
            gamification.checkAchievements();
            store.save();
        }
    }

    public Optional<String> savedDesign(String designId) {
        return Optional.ofNullable(store.state().savedDesigns.get(designId));
    }

    private void touchActivity() {
        ProgressState state = store.state();
        String today = LocalDate.now().toString();
        if (!today.equals(state.lastActiveDay)) {
            LocalDate last = state.lastActiveDay == null || state.lastActiveDay.isBlank()
                    ? null : LocalDate.parse(state.lastActiveDay);
            if (last != null && last.plusDays(1).equals(LocalDate.now())) {
                state.streak++;
            } else {
                state.streak = 1;
            }
            state.lastActiveDay = today;
        }
    }

    // ------------------------------------------------------------------ analytics

    public int overallPercent() {
        int topics = content.topics().size();
        int problems = content.problems().size();
        int total = topics + problems;
        if (total == 0) {
            return 0;
        }
        int done = store.state().completedTopics.size() + solvedProblemCount();
        return (int) Math.round(100.0 * done / total);
    }

    public int solvedProblemCount() {
        return (int) store.state().problems.values().stream().filter(progress -> progress.solved).count();
    }

    public Map<String, Integer> sectionProgress() {
        Map<String, Integer> result = new LinkedHashMap<>();
        for (String section : content.sections()) {
            List<Topic> topics = content.topicsBySection(section);
            if (topics.isEmpty()) {
                continue;
            }
            long done = topics.stream().filter(topic -> store.state().completedTopics.contains(topic.id())).count();
            result.put(section, (int) Math.round(100.0 * done / topics.size()));
        }
        return result;
    }

    public List<Problem> weakProblems() {
        List<Problem> weak = new ArrayList<>();
        for (Problem problem : content.problems()) {
            ProblemProgress progress = store.state().problems.get(problem.id());
            if (progress != null && progress.attempts > 0 && !progress.solved) {
                weak.add(problem);
            }
        }
        weak.sort(Comparator.comparingLong(p -> {
            ProblemProgress progress = store.state().problems.get(p.id());
            return progress == null ? 0 : -progress.attempts;
        }));
        return weak.stream().limit(6).toList();
    }

    public List<Topic> nextTopics() {
        List<Topic> candidates = new ArrayList<>();
        for (Topic topic : content.topics()) {
            if (store.state().completedTopics.contains(topic.id())) {
                continue;
            }
            boolean ready = topic.prerequisites().stream()
                    .allMatch(prerequisite -> store.state().completedTopics.contains(prerequisite));
            if (ready) {
                candidates.add(topic);
            }
        }
        candidates.sort(Comparator
                .comparingInt((Topic topic) -> topic.levels().isEmpty() ? 5 : topic.levels().get(0))
                .thenComparing(topic -> sectionProgress().getOrDefault(topic.section(), 0)));
        return candidates;
    }

    public Optional<Problem> recommendedProblem() {
        List<Problem> unsolved = content.problems().stream()
                .filter(problem -> {
                    ProblemProgress progress = store.state().problems.get(problem.id());
                    return progress == null || !progress.solved;
                })
                .toList();
        if (unsolved.isEmpty()) {
            return Optional.empty();
        }
        int userLevel = gamification.level();
        return unsolved.stream()
                .min(Comparator
                        .comparingInt((Problem problem) -> Math.abs(problem.level() - userLevel))
                        .thenComparingInt(Problem::level))
                .or(() -> Optional.of(unsolved.get(0)));
    }

    public List<ReviewState> dueReviews() {
        return review.due(50);
    }

    public int reviewDueCount() {
        return review.dueCount();
    }
}
