package org.example.interviewlab.progress;

/**
 * Spaced-repetition state for one review item.
 *
 * <p>A deliberately small SM-2 variant: no "perfect recall" magic, just growing intervals and a
 * fixed ease factor. The goal is to resurface weak material, not to model memory precisely.</p>
 */
public class ReviewState {

    public String itemId = "";
    public String kind = "problem";
    public int repetitions;
    public int lapses;
    public double ease = 2.5;
    public int intervalDays = 1;
    public long dueEpochMs;
    public long lastReviewedEpochMs;
    public int lastQuality;

    public boolean due(long now) {
        return dueEpochMs <= now;
    }
}
