package org.example.interviewlab.progress;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Per-problem learning record.
 */
public class ProblemProgress {

    public int attempts;
    public int solvedCount;
    public int hintsUsed;
    public boolean solved;
    public int bestScore;
    public long bestTimeMs;
    public long lastAttemptEpochMs;
    public long lastSolvedEpochMs;
    public String lastMode = "GUIDED";
    public int testsPassed;
    public int testsTotal;
    public List<String> failedTests = new ArrayList<>();
    public Map<String, Integer> hintLevelsUsed = new LinkedHashMap<>();

    public void recordAttempt(String mode, boolean success, int score, long elapsedMs, int passed, int total) {
        attempts++;
        lastMode = mode;
        lastAttemptEpochMs = System.currentTimeMillis();
        testsPassed = passed;
        testsTotal = total;
        bestScore = Math.max(bestScore, score);
        if (success) {
            solved = true;
            solvedCount++;
            lastSolvedEpochMs = lastAttemptEpochMs;
            if (elapsedMs > 0 && (bestTimeMs == 0 || elapsedMs < bestTimeMs)) {
                bestTimeMs = elapsedMs;
            }
        }
    }
}
