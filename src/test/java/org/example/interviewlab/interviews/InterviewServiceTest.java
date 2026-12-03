package org.example.interviewlab.interviews;

import org.example.interviewlab.content.ContentRepository;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InterviewServiceTest {

    private final ContentRepository content = ContentRepository.loadDefault();
    private final InterviewService service = new InterviewService(content);

    @Test
    void coverageCountsExpectedKeywords() {
        assertEquals(100, InterviewService.coverage(java.util.List.of("heap", "stack"), "Heap and stack"));
        assertEquals(50, InterviewService.coverage(java.util.List.of("heap", "stack"), "only heap"));
        assertEquals(0, InterviewService.coverage(java.util.List.of(), "anything"));
    }

    @Test
    void mixedSessionHasTheoryDesignAndCode() {
        InterviewService.Session session = service.build(InterviewService.Mode.MIXED, 3, 45);
        assertFalse(session.items().isEmpty());
        assertTrue(session.items().stream().anyMatch(item -> item.kind() == InterviewService.Kind.THEORY));
        assertTrue(session.items().stream().anyMatch(item -> item.kind() == InterviewService.Kind.DESIGN));
        assertTrue(session.items().stream().anyMatch(item -> item.kind() == InterviewService.Kind.CODE));
        assertTrue(session.items().stream().filter(item -> item.kind() == InterviewService.Kind.CODE)
                .allMatch(item -> item.problem() != null));
    }

    @Test
    void emptyAnswersScoreZero() {
        InterviewService.Session session = service.build(InterviewService.Mode.JAVA_CORE, 3, 30);
        InterviewService.Result result = service.evaluate(session, Map.of());
        assertEquals(0, result.score());
        assertFalse(result.missedTopics().isEmpty());
    }

    @Test
    void completeAnswersScoreHigh() {
        InterviewService.Session session = service.build(InterviewService.Mode.JAVA_CORE, 3, 30);
        Map<String, InterviewService.Answer> answers = new LinkedHashMap<>();
        for (InterviewService.Item item : session.items()) {
            answers.put(item.id(), new InterviewService.Answer(String.join(" ", item.keywords()), 0, 0));
        }
        InterviewService.Result result = service.evaluate(session, answers);
        assertTrue(result.score() >= 90, "Ожидался высокий балл, получен " + result.score());
        assertTrue(result.weaknesses().isEmpty());
    }

    @Test
    void codeRoundUsesTestResults() {
        InterviewService.Session session = service.build(InterviewService.Mode.ALGORITHMS, 2, 30);
        InterviewService.Item code = session.items().stream()
                .filter(item -> item.kind() == InterviewService.Kind.CODE).findFirst().orElseThrow();
        InterviewService.Result failed = service.evaluate(session,
                Map.of(code.id(), new InterviewService.Answer("code", 0, 5)));
        assertEquals(0, failed.score());
        InterviewService.Result passed = service.evaluate(session,
                Map.of(code.id(), new InterviewService.Answer("code", 5, 5)));
        assertEquals(100, passed.score());
    }
}
