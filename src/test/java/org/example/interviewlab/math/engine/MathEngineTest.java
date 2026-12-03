package org.example.interviewlab.math.engine;

import org.example.interviewlab.math.core.Expr;
import org.example.interviewlab.math.core.Symbolic;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MathEngineTest {

    private final BuiltInMathEngine builtIn = new BuiltInMathEngine();

    @Test
    void builtInEngineCoversDocumentedOperations() {
        MathEngine.MathResult derivative = builtIn.evaluate(new MathEngine.MathRequest(
                "derivative", "sin(x)^2", Map.of("variable", "x")));
        assertTrue(derivative.success());
        assertEquals(2 * Math.sin(1) * Math.cos(1),
                Expr.parse(derivative.output()).eval(Map.of("x", 1.0)), 1e-7);

        MathEngine.MathResult integral = builtIn.evaluate(new MathEngine.MathRequest(
                "integral", "1/(x^2+1)", Map.of("variable", "x")));
        assertTrue(integral.success());
        assertEquals(Math.atan(2),
                Expr.parse(integral.output()).eval(Map.of("x", 2.0)), 1e-7);

        MathEngine.MathResult solved = builtIn.evaluate(new MathEngine.MathRequest(
                "solve", "x^2 - 4 = 0", Map.of("variable", "x")));
        assertTrue(solved.success());
        assertTrue(solved.output().contains("2.0"));
    }

    @Test
    void externalEnginesFailHonestlyWhenMissing() {
        ExternalMathEngine octave = ExternalMathEngine.octave("definitely-missing-octave-binary");
        assertFalse(octave.isAvailable());
        MathEngine.MathResult result = octave.executeScript("disp(1)");
        assertFalse(result.success());
        assertTrue(result.output().contains("не найден"), result.output());

        assertFalse(builtIn.getCapabilities().external());
        assertTrue(builtIn.getCapabilities().symbolic());
        assertTrue(builtIn.getCapabilities().numeric());
    }

    @Test
    void builtInRejectsUnsupportedOperationInsteadOfFaking() {
        MathEngine.MathResult result = builtIn.evaluate(new MathEngine.MathRequest(
                "integrate-from-sage", "exp(-x^2)", Map.of()));
        assertFalse(result.success());
        assertTrue(result.output().contains("не поддерживает"));
        assertEquals(true, assertThrows().getMessage().contains("не поддерживается"));
    }

    private IllegalArgumentException assertThrows() {
        try {
            Symbolic.integrate(Expr.parse("x*cos(x)*exp(x)"), "x");
            throw new AssertionError("Ожидалась ошибка");
        } catch (IllegalArgumentException e) {
            return e;
        }
    }
}
