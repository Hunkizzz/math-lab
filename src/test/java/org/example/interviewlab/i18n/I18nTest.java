package org.example.interviewlab.i18n;

import org.example.interviewlab.navigation.Section;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class I18nTest {

    @AfterEach
    void reset() {
        I18n.setLanguage(I18n.RUSSIAN);
    }

    @Test
    void russianIsDefaultAndTranslatesChrome() {
        assertEquals(I18n.RUSSIAN, I18n.language());
        assertEquals("Главная", I18n.tr("section.dashboard"));
        assertEquals("Главная", Section.DASHBOARD.title());
        assertEquals("Алгоритмы", Section.ALGORITHMS.title());
        assertEquals("ОБЗОР", Section.DASHBOARD.group());
    }

    @Test
    void switchingToEnglishChangesTitlesAndBack() {
        I18n.setLanguage("en");
        assertEquals("Dashboard", I18n.tr("section.dashboard"));
        assertEquals("Algorithms", Section.ALGORITHMS.title());
        assertEquals("OVERVIEW", Section.DASHBOARD.group());

        I18n.setLanguage("ru");
        assertEquals("Главная", Section.DASHBOARD.title());
    }

    @Test
    void bothBundlesHaveTheSameKeys() {
        Set<String> ru = new TreeSet<>(I18n.keys("ru").keySet());
        Set<String> en = new TreeSet<>(I18n.keys("en").keySet());
        assertEquals(ru, en, "RU/EN bundles must stay in sync");
        assertTrue(ru.contains("prompt.search"));
        assertTrue(ru.contains("title.math-lab"));
    }

    @Test
    void missingKeyFallsBackToRussianThenToTheKey() {
        I18n.setLanguage("en");
        // Unknown keys are returned as-is instead of throwing.
        assertEquals("unknown.key", I18n.tr("unknown.key"));
        assertEquals("ru", I18n.normalize("ru-RU"));
        assertEquals("en", I18n.normalize("EN_gb"));
    }
}
