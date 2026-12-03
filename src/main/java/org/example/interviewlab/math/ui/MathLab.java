package org.example.interviewlab.math.ui;

/**
 * Navigation targets inside the mathematics workspace.
 */
public enum MathLab {
    OVERVIEW("Обзор", "Карта лаборатории и учебный маршрут"),
    LINEAR("Linear Algebra", "Матрицы, определители, системы, эрмитовы формы"),
    ANALYSIS_BASIC("Analysis — Basic", "Пределы, производные, графики"),
    ANALYSIS_ADVANCED("Analysis — Advanced", "ε-δ, Тейлор, ряды, Фурье"),
    CALCULUS("Integral Calculus", "Интегралы, кратные и криволинейные"),
    DISCRETE("Discrete Mathematics", "Комбинаторика, логика, графы"),
    ALGORITHMS("Fast Multiplication", "Карацуба, Штрассен, Виноград"),
    CAS("Formula Explorer / CAS", "Символьные и численные преобразования"),
    NOTEBOOK("Mathematical Notebook", "Текстовые и вычислительные ячейки"),
    ENGINES("Engines", "Встроенный движок, Octave, SageMath"),
    VISUALIZERS("Визуализаторы", "Пошаговые математические алгоритмы"),
    TOPICS("Темы и задачи", "Теория и практика раздела Mathematics");

    private final String title;
    private final String description;

    MathLab(String title, String description) {
        this.title = title;
        this.description = description;
    }

    public String title() {
        return title;
    }

    public String description() {
        return description;
    }
}
