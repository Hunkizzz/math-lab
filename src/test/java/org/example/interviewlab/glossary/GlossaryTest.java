package org.example.interviewlab.glossary;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GlossaryTest {

    @Test
    void loadsCuratedTermsAndFindsThemCaseInsensitively() {
        assertTrue(Glossary.entries().size() >= 40, "Ожидается не менее 40 терминов");
        assertTrue(Glossary.find("JMM").isPresent());
        assertTrue(Glossary.find("jmm").isPresent());
        assertEquals("concurrency-jmm", Glossary.find("happens-before").orElseThrow().topicId());
    }

    @Test
    void allTermsAreUniqueAndHaveDefinitions() {
        Set<String> seen = new HashSet<>();
        for (Glossary.Entry entry : Glossary.entries()) {
            assertTrue(seen.add(entry.term().toLowerCase()), "Дубликат термина: " + entry.term());
            assertFalse(entry.definition().isBlank(), "Пустое определение: " + entry.term());
            assertTrue(entry.definition().length() > 40, "Слишком короткое определение: " + entry.term());
        }
    }

    @Test
    void patternMatchesWholeWordsOnly() {
        var matcher = Glossary.pattern().matcher("JMM и MVCC, но не JMMX и не xMVCC");
        int count = 0;
        while (matcher.find()) {
            count++;
        }
        assertEquals(2, count);
    }
}
