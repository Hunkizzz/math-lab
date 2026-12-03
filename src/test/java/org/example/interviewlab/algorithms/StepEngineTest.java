package org.example.interviewlab.algorithms;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.visualization.Scene;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Step engine guarantees: forward/backward symmetry, exact state restoration, seek. */
class StepEngineTest {

    static Stream<Visualizer> visualizers() {
        return Visualizers.catalog().stream();
    }

    @ParameterizedTest
    @MethodSource("visualizers")
    void everyVisualizerProducesAReversibleTrace(Visualizer visualizer) {
        visualizer.initialize(visualizer.defaultInput());
        int total = visualizer.totalSteps();
        assertTrue(total >= 2, visualizer.id() + ": трассировка должна содержать минимум 2 шага");

        List<Scene> forward = new ArrayList<>();
        forward.add(visualizer.currentState());
        int index = 0;
        while (visualizer.hasNextStep()) {
            visualizer.nextStep();
            index++;
            forward.add(visualizer.currentState());
        }
        assertEquals(total - 1, index, visualizer.id() + ": число шагов не совпало с total");
        assertFalse(visualizer.hasNextStep());

        // Walk back to the beginning and compare every state with the recorded forward pass.
        for (int i = total - 1; i >= 0; i--) {
            assertEquals(i, visualizer.currentIndex(), visualizer.id() + ": неверный индекс при откате");
            assertSame(forward.get(i), visualizer.currentState(),
                    visualizer.id() + ": состояние при откате должно быть тем же immutable-объектом, шаг " + i);
            assertNotNull(visualizer.currentStep().title(), visualizer.id() + ": шаг без заголовка");
            assertNotNull(visualizer.currentStep().explanation(), visualizer.id() + ": шаг без объяснения");
            if (i > 0) {
                visualizer.previousStep();
            }
        }
        assertFalse(visualizer.hasPreviousStep());

        // Seek to the middle and verify the state matches the forward trace.
        visualizer.seek(total / 2);
        assertEquals(total / 2, visualizer.currentIndex(), visualizer.id() + ": seek");
        assertSame(forward.get(total / 2), visualizer.currentState(), visualizer.id() + ": seek state");

        visualizer.reset();
        assertEquals(0, visualizer.currentIndex(), visualizer.id() + ": reset");
        assertSame(forward.get(0), visualizer.currentState(), visualizer.id() + ": reset state");
    }

    @Test
    void invalidInputIsReportedNotIgnored() {
        Visualizer binarySearch = Visualizers.create("binary-search");
        boolean failed = false;
        try {
            binarySearch.initialize("[3, 13, 2]; 5");
        } catch (IllegalArgumentException e) {
            failed = true;
            assertTrue(e.getMessage().contains("отсортирован"), "Сообщение должно объяснять проблему: "
                    + e.getMessage());
        }
        assertTrue(failed, "Невалидный ввод должен приводить к понятной ошибке");
    }

    @Test
    void changingInputRecomputesTheTrace() {
        Visualizer visualizer = Visualizers.create("binary-search");
        visualizer.initialize("[1, 2, 3, 4, 5]; 5");
        int first = visualizer.totalSteps();
        visualizer.initialize("[1, 2, 3, 4, 5, 6, 7, 8, 9]; 9");
        int second = visualizer.totalSteps();
        assertTrue(second > first, "Для большего массива ожидается больше шагов");
        assertEquals(0, visualizer.currentIndex(), "После нового ввода трассировка начинается с начала");
        Step<Scene> step = visualizer.currentStep();
        assertNotNull(step.state());
    }
}
