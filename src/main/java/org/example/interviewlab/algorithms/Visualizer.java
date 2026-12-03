package org.example.interviewlab.algorithms;

import org.example.interviewlab.stepengine.StepwiseAlgorithm;
import org.example.interviewlab.visualization.Scene;

/**
 * A step-by-step visualisation of one algorithm.
 *
 * <p>Input is a plain string so the UI can offer a single input box for every visualiser. Each
 * implementation documents its own format through {@link #inputHint()} and {@link #defaultInput()}.
 * A fresh instance is created for every workspace so traces never leak between runs.</p>
 */
public interface Visualizer extends StepwiseAlgorithm<String, Scene> {

    String id();

    String title();

    String category();

    /**
     * Preparation level this visualiser is most useful for (1..5).
     */
    int level();

    String summary();

    String inputHint();

    String defaultInput();

    /**
     * Reference Java implementation shown next to the animation.
     */
    String code();

    String complexity();

    /**
     * Honest note about what the visualisation does or does not model.
     */
    default String caveat() {
        return "Визуализируется реальная трассировка приведённой реализации на вашем вводе; "
                + "показанные состояния — это фактические значения переменных, а не заранее записанная анимация.";
    }
}
