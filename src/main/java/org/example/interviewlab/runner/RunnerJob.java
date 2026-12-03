package org.example.interviewlab.runner;

import java.util.List;

/**
 * Serialised job handed to the isolated runner process.
 */
public record RunnerJob(
        String problemId,
        String method,
        List<String> params,
        String returns,
        boolean unordered,
        boolean mutatesFirstArg,
        List<TestSpec> tests) {

    public RunnerJob {
        params = params == null ? List.of() : List.copyOf(params);
        tests = tests == null ? List.of() : List.copyOf(tests);
    }

    public record TestSpec(String name, String input, String expected, boolean visible) {
    }
}
