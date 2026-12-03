package org.example.interviewlab.progress;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Result of one mock interview session.
 */
public class InterviewRecord {

    public String id = "";
    public String mode = "MIXED";
    public String date = "";
    public int score;
    public int durationMinutes;
    public int questions;
    public Map<String, Integer> competencies = new LinkedHashMap<>();
    public List<String> strengths = new ArrayList<>();
    public List<String> weaknesses = new ArrayList<>();
    public List<String> missedTopics = new ArrayList<>();
    public List<String> notes = new ArrayList<>();

    public String summaryLine() {
        return date + " · " + mode + " · " + score + "/100";
    }
}
