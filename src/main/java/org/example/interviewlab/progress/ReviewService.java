package org.example.interviewlab.progress;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Spaced repetition scheduling.
 *
 * <p>Intervals grow on success and reset on failure, so weak material comes back soon while
 * mastered material fades out. The rules are intentionally simple and explainable in the UI.</p>
 */
public final class ReviewService {

    private static final long MINUTE = TimeUnit.MINUTES.toMillis(1);
    private static final long DAY = TimeUnit.DAYS.toMillis(1);

    private final ProgressStore store;

    public ReviewService(ProgressStore store) {
        this.store = store;
    }

    /**
     * Records a review result. Quality 0..5, where 3+ means "recalled".
     */
    public void schedule(String itemId, String kind, int quality) {
        ProgressState state = store.state();
        ReviewState review = state.review.computeIfAbsent(itemId, key -> {
            ReviewState created = new ReviewState();
            created.itemId = key;
            return created;
        });
        review.kind = kind;
        review.lastQuality = quality;
        review.lastReviewedEpochMs = System.currentTimeMillis();

        if (quality < 3) {
            review.repetitions = 0;
            review.lapses++;
            review.intervalDays = 1;
            review.dueEpochMs = review.lastReviewedEpochMs + 10 * MINUTE;
            return;
        }
        review.repetitions++;
        if (review.repetitions == 1) {
            review.intervalDays = 1;
        } else if (review.repetitions == 2) {
            review.intervalDays = 3;
        } else {
            double factor = 1.6 + (quality - 3) * 0.15;
            review.intervalDays = Math.max(review.intervalDays + 1,
                    (int) Math.round(review.intervalDays * factor));
        }
        review.intervalDays = Math.min(review.intervalDays, 120);
        review.dueEpochMs = review.lastReviewedEpochMs + review.intervalDays * DAY;
    }

    public void completeReview(String itemId, int quality) {
        synchronized (store.lock()) {
            schedule(itemId, store.state().review.getOrDefault(itemId, new ReviewState()).kind, quality);
            store.state().counters.merge("review:done", 1, Integer::sum);
            if (quality >= 3) {
                store.state().xp += 6;
                String today = java.time.LocalDate.now().toString();
                store.state().dailyXp.merge(today, 6, Integer::sum);
            }
            store.save();
        }
    }

    public List<ReviewState> due(int limit) {
        long now = System.currentTimeMillis();
        return store.state().review.values().stream()
                .filter(state -> state.due(now))
                .sorted(Comparator.comparingLong(state -> state.dueEpochMs))
                .limit(Math.max(0, limit))
                .toList();
    }

    public int dueCount() {
        long now = System.currentTimeMillis();
        return (int) store.state().review.values().stream().filter(state -> state.due(now)).count();
    }

    public String describe(ReviewState review) {
        return review.repetitions == 0
                ? "новая / требует повтора"
                : "интервал " + review.intervalDays + " дн · повторений " + review.repetitions;
    }
}
