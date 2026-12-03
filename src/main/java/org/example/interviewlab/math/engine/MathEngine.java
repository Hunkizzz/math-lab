package org.example.interviewlab.math.engine;

import java.util.Map;

/**
 * Common contract for built-in and optional external mathematical engines.
 */
public interface MathEngine {

    String getName();

    boolean isAvailable();

    MathCapabilities getCapabilities();

    MathResult evaluate(MathRequest request);

    record MathCapabilities(boolean symbolic, boolean numeric, boolean matrices,
                            boolean plotting, boolean external) {
    }

    record MathRequest(String operation, String expression, Map<String, String> parameters) {
        public String parameter(String name, String fallback) {
            return parameters == null ? fallback : parameters.getOrDefault(name, fallback);
        }
    }

    record MathResult(String title, String output, boolean exact, boolean success,
                      String note) {
        public static MathResult ok(String title, String output, boolean exact) {
            return new MathResult(title, output, exact, true, "");
        }

        public static MathResult error(String message) {
            return new MathResult("Ошибка", message, false, false, message);
        }
    }
}
