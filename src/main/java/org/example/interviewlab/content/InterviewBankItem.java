package org.example.interviewlab.content;

import java.util.List;

/**
 * A theory question used by the interview simulator.
 */
public record InterviewBankItem(
        String id,
        String category,
        int level,
        String type,
        String question,
        String answer,
        List<String> keywords,
        List<String> followUps) {

    public InterviewBankItem {
        keywords = keywords == null ? List.of() : List.copyOf(keywords);
        followUps = followUps == null ? List.of() : List.copyOf(followUps);
        type = type == null || type.isBlank() ? "THEORY" : type;
    }

    /**
     * Expected-answer keywords are used for explainable scoring, not for exact matching.
     */
    public int matchedKeywords(String candidate) {
        if (candidate == null || candidate.isBlank() || keywords.isEmpty()) {
            return 0;
        }
        String normalized = candidate.toLowerCase();
        int matched = 0;
        for (String keyword : keywords) {
            if (!keyword.isBlank() && normalized.contains(keyword.toLowerCase())) {
                matched++;
            }
        }
        return matched;
    }
}
