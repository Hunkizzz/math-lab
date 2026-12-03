package org.example.interviewlab.ui;

import java.util.Objects;

/**
 * Application colour theme. Palettes live in {@code css/dark.css} and {@code css/light.css}.
 */
public enum Theme {
    DARK("dark", "Тёмная"),
    LIGHT("light", "Светлая");

    private final String id;
    private final String label;

    Theme(String id, String label) {
        this.id = id;
        this.label = label;
    }

    public static Theme fromId(String id) {
        for (Theme theme : values()) {
            if (theme.id.equalsIgnoreCase(Objects.requireNonNullElse(id, ""))) {
                return theme;
            }
        }
        return DARK;
    }

    public String id() {
        return id;
    }

    public String label() {
        return label;
    }

    public Theme toggled() {
        return this == DARK ? LIGHT : DARK;
    }
}
