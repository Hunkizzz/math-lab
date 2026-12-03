package org.example.interviewlab.progress;

import org.example.interviewlab.content.ContentRepository;
import org.example.interviewlab.content.Problem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProgressPersistenceTest {

    @TempDir
    Path temp;

    @Test
    void stateSurvivesRestart() {
        ProgressStore store = new ProgressStore(temp);
        store.state().xp = 777;
        store.state().completedTopics.add("java-core-oop");
        store.state().streak = 3;
        assertTrue(store.save());

        ProgressStore reloaded = new ProgressStore(temp);
        assertEquals(777, reloaded.state().xp);
        assertTrue(reloaded.state().completedTopics.contains("java-core-oop"));
        assertEquals(3, reloaded.state().streak);
    }

    @Test
    void corruptedFileIsBackedUpInsteadOfCrashing() throws Exception {
        Path file = temp.resolve("progress.json");
        java.nio.file.Files.writeString(file, "{not json");
        ProgressStore store = new ProgressStore(temp);
        assertNotNull(store.state(), "Повреждённый файл не должен ронять приложение");
        assertEquals(0, store.state().xp);
        try (var files = java.nio.file.Files.list(temp)) {
            assertTrue(files.anyMatch(path -> path.getFileName().toString().startsWith("progress.json.corrupt")),
                    "Ожидалась резервная копия повреждённого файла");
        }
    }

    @Test
    void solvingAProblemAwardsXpAndSchedulesReview() {
        ContentRepository content = ContentRepository.loadDefault();
        ProgressStore store = new ProgressStore(temp);
        ProgressService progress = new ProgressService(store, content);
        Problem problem = content.problem("two-sum").orElseThrow();

        int before = progress.gamification().xp();
        progress.recordProblemAttempt(problem, "PRACTICE", true, 100, 42_000, 5, 5, 0);

        assertTrue(progress.gamification().xp() > before, "XP должен вырасти");
        assertTrue(store.state().problems.get(problem.id()).solved);
        assertEquals(1, progress.solvedProblemCount());
        assertTrue(store.state().review.containsKey(problem.id()), "Успех должен создать элемент повторения");
        assertTrue(store.state().review.get(problem.id()).dueEpochMs > System.currentTimeMillis());
    }

    @Test
    void failureSchedulesAnEarlyReview() {
        ContentRepository content = ContentRepository.loadDefault();
        ProgressStore store = new ProgressStore(temp);
        ProgressService progress = new ProgressService(store, content);
        Problem problem = content.problem("binary-search").orElseThrow();

        progress.recordProblemAttempt(problem, "PRACTICE", false, 20, 10_000, 2, 5, 2);
        ReviewState review = store.state().review.get(problem.id());
        assertNotNull(review);
        assertTrue(review.dueEpochMs - System.currentTimeMillis() <= 11 * 60_000,
                "После ошибки повтор должен быть назначен в пределах ~10 минут");
        assertTrue(progress.weakProblems().stream().anyMatch(candidate -> candidate.id().equals(problem.id())));
    }

    @Test
    void levelsFollowXpThresholds() {
        ContentRepository content = ContentRepository.loadDefault();
        ProgressStore store = new ProgressStore(temp);
        GamificationService gamification = new GamificationService(store, content);

        store.state().xp = 0;
        assertEquals(1, gamification.level());
        store.state().xp = 300;
        assertEquals(2, gamification.level());
        store.state().xp = 900;
        assertEquals(3, gamification.level());
        store.state().xp = 1800;
        assertEquals(4, gamification.level());
        store.state().xp = 3300;
        assertEquals(5, gamification.level());
    }

    @Test
    void achievementsUnlockOnce() {
        ContentRepository content = ContentRepository.loadDefault();
        ProgressStore store = new ProgressStore(temp);
        GamificationService gamification = new GamificationService(store, content);
        store.state().problems.put("two-sum", solvedProgress());

        assertTrue(gamification.checkAchievements().stream()
                .anyMatch(achievement -> achievement.code().equals("first-algorithm")));
        assertTrue(gamification.checkAchievements().isEmpty(), "Повторно достижение не выдаётся");
        assertTrue(gamification.isUnlocked("first-algorithm"));
    }

    private ProblemProgress solvedProgress() {
        ProblemProgress progress = new ProblemProgress();
        progress.solved = true;
        progress.solvedCount = 1;
        return progress;
    }

    @Test
    void reviewIntervalsGrowOnSuccessAndResetOnFailure() {
        ProgressStore store = new ProgressStore(temp);
        ReviewService review = new ReviewService(store);
        review.schedule("two-sum", "problem", 5);
        int first = store.state().review.get("two-sum").intervalDays;
        review.schedule("two-sum", "problem", 5);
        int second = store.state().review.get("two-sum").intervalDays;
        assertTrue(second > first, "Интервал должен расти");

        review.schedule("two-sum", "problem", 1);
        assertEquals(0, store.state().review.get("two-sum").repetitions);
        assertEquals(1, store.state().review.get("two-sum").lapses);
    }
}
