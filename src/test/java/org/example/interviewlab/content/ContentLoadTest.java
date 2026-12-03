package org.example.interviewlab.content;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ContentLoadTest {

    @Test
    void catalogueLoadsAndPassesStructuralValidation() {
        ContentRepository repository = ContentRepository.loadDefault();
        assertFalse(repository.topics().isEmpty(), "Ожидались темы в каталоге");
        assertFalse(repository.problems().isEmpty(), "Ожидались задачи в каталоге");

        ContentValidator validator = new ContentValidator(repository);
        List<String> errors = validator.validate();
        assertTrue(errors.isEmpty(), () -> "Каталог содержит ошибки:\n" + String.join("\n", errors));
    }
}
