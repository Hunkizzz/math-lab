package org.example.interviewlab.runner;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.List;

/**
 * Entry point of the child JVM that executes learner code.
 *
 * <p>It prints a single {@code RESULT:{json}} line and always exits with status 0 so that the
 * parent can distinguish a failing test from a crashed process.</p>
 */
public final class RunnerMain {

    private RunnerMain() {
    }

    public static void main(String[] args) {
        ObjectMapper mapper = new ObjectMapper();
        try {
            Path jobPath = Path.of(args[0]);
            Path classes = Path.of(args[1]);
            RunnerJob job = mapper.readValue(jobPath.toFile(), RunnerJob.class);
            List<RunResult.TestOutcome> outcomes;
            try (URLClassLoader loader = new URLClassLoader(new URL[]{classes.toUri().toURL()},
                    RunnerMain.class.getClassLoader())) {
                outcomes = HarnessCore.run(job, loader);
            }
            System.out.println("RESULT:" + mapper.writeValueAsString(toJson(mapper, outcomes, null)));
        } catch (Throwable error) {
            try {
                System.out.println("RESULT:" + mapper.writeValueAsString(
                        toJson(mapper, List.of(), error.getClass().getSimpleName() + ": " + error.getMessage())));
            } catch (Exception ignored) {
                System.out.println("RESULT:{\"runtimeError\":\"fatal\"}");
            }
        }
    }

    static JsonNode toJson(ObjectMapper mapper, List<RunResult.TestOutcome> outcomes, String runtimeError) {
        ObjectNode root = mapper.createObjectNode();
        if (runtimeError != null) {
            root.put("runtimeError", runtimeError);
        }
        ArrayNode array = root.putArray("outcomes");
        for (RunResult.TestOutcome outcome : outcomes) {
            ObjectNode node = array.addObject();
            node.put("name", outcome.name());
            node.put("passed", outcome.passed());
            node.put("expected", outcome.expected());
            node.put("actual", outcome.actual());
            if (outcome.error() != null) {
                node.put("error", outcome.error());
            }
            node.put("visible", outcome.visible());
        }
        return root;
    }
}
