package org.example.interviewlab.progress;

import org.example.interviewlab.content.ContentRepository;
import org.example.interviewlab.content.Problem;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * XP, levels and achievement evaluation.
 *
 * <p>XP rewards independent work: solving a problem in practice mode gives more than watching a
 * guided walkthrough, and every hint slightly reduces the reward without blocking progress.</p>
 */
public final class GamificationService {

    private static final int[] LEVEL_FLOORS = {0, 300, 900, 1800, 3300};
    private static final String[] LEVEL_NAMES = {
            "Foundation", "Strong Middle", "Senior Engineer", "Staff / Architect", "Expert Interview"};

    private final ProgressStore store;
    private final ContentRepository content;

    public GamificationService(ProgressStore store, ContentRepository content) {
        this.store = store;
        this.content = content;
    }

    private static boolean hasTag(Problem problem, String tag) {
        return problem.tags().stream().anyMatch(value -> value.equalsIgnoreCase(tag))
                || problem.category().toLowerCase().contains(tag.toLowerCase());
    }

    public int xp() {
        return store.state().xp;
    }

    public int level() {
        int xp = xp();
        int level = 1;
        for (int i = 1; i < LEVEL_FLOORS.length; i++) {
            if (xp >= LEVEL_FLOORS[i]) {
                level = i + 1;
            }
        }
        return level;
    }

    public String levelTitle() {
        return LEVEL_NAMES[level() - 1];
    }

    public int levelFloor() {
        return LEVEL_FLOORS[level() - 1];
    }

    public int nextLevelFloor() {
        int level = level();
        return level >= LEVEL_FLOORS.length ? LEVEL_FLOORS[LEVEL_FLOORS.length - 1] : LEVEL_FLOORS[level];
    }

    public double levelProgress() {
        int level = level();
        if (level >= LEVEL_FLOORS.length) {
            return 1.0;
        }
        int floor = LEVEL_FLOORS[level - 1];
        int next = LEVEL_FLOORS[level];
        return (xp() - floor) / (double) (next - floor);
    }

    public void awardXp(int amount, String reason) {
        if (amount <= 0) {
            return;
        }
        ProgressState state = store.state();
        state.xp += amount;
        String today = LocalDate.now().toString();
        state.dailyXp.merge(today, amount, Integer::sum);
        state.counters.merge("xp:" + reason, amount, Integer::sum);
    }

    /**
     * Evaluates every rule and returns the achievements unlocked by this call.
     */
    public List<Achievement> checkAchievements() {
        List<Achievement> unlocked = new ArrayList<>();
        for (Achievement achievement : Achievements.all()) {
            if (store.state().achievements.contains(achievement.code())) {
                continue;
            }
            if (achievement.rule().test(store.state(), content)) {
                store.state().achievements.add(achievement.code());
                store.state().xp += 25;
                String today = LocalDate.now().toString();
                store.state().dailyXp.merge(today, 25, Integer::sum);
                unlocked.add(achievement);
            }
        }
        return unlocked;
    }

    public List<Achievement> all() {
        return Achievements.all();
    }

    public List<Achievement> unlockedAchievements() {
        return Achievements.all().stream()
                .filter(achievement -> store.state().achievements.contains(achievement.code()))
                .toList();
    }

    public boolean isUnlocked(String code) {
        return store.state().achievements.contains(code);
    }

    public long solvedWithTag(String tag) {
        return store.state().problems.entrySet().stream()
                .filter(entry -> entry.getValue().solved)
                .map(entry -> content.problem(entry.getKey()).orElse(null))
                .filter(problem -> problem != null)
                .filter(problem -> hasTag(problem, tag))
                .count();
    }
}
