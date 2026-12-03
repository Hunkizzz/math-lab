package org.example.interviewlab.content;

/**
 * Problem difficulty, deliberately independent from the preparation level.
 */
public enum Difficulty {
    EASY("Easy", "Лёгкая"),
    MEDIUM("Medium", "Средняя"),
    HARD("Hard", "Сложная"),
    EXPERT("Expert", "Экспертная");

    private final String label;
    private final String russian;

    Difficulty(String label, String russian) {
        this.label = label;
        this.russian = russian;
    }

    public String label() {
        return label;
    }

    public String russian() {
        return russian;
    }
}
