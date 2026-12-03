package org.example.interviewlab.content;

/**
 * The five preparation levels. Topics may appear on several levels with different depth.
 */
public enum Level {
    FOUNDATION(1, "Foundation", "Синтаксис, ООП, базовые структуры данных, SQL и HTTP"),
    STRONG_MIDDLE(2, "Strong Middle", "Collections, Stream API, SOLID, деревья, графы, индексы"),
    SENIOR(3, "Senior Engineer", "JVM, память, конкурентность, БД, брокеры, Spring internals"),
    ARCHITECT(4, "Staff / Architect", "Требования, trade-offs, распределённые системы, Kubernetes, SRE"),
    EXPERT(5, "Expert Interview", "Инциденты, миграции, code review, защита архитектуры");

    private final int number;
    private final String title;
    private final String description;

    Level(int number, String title, String description) {
        this.number = number;
        this.title = title;
        this.description = description;
    }

    public static Level of(int number) {
        for (Level level : values()) {
            if (level.number == number) {
                return level;
            }
        }
        throw new IllegalArgumentException("Unknown level: " + number);
    }

    public int number() {
        return number;
    }

    public String title() {
        return title;
    }

    public String description() {
        return description;
    }
}
