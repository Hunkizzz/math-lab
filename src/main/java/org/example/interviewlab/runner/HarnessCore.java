package org.example.interviewlab.runner;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Executes the tests of one {@link RunnerJob} against a compiled {@code Solution} class.
 *
 * <p>Used by the isolated child process for learner code and directly (in-process) for trusted
 * reference solutions during content validation.</p>
 */
public final class HarnessCore {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private HarnessCore() {
    }

    public static List<RunResult.TestOutcome> run(RunnerJob job, ClassLoader loader) {
        List<RunResult.TestOutcome> outcomes = new ArrayList<>();
        for (RunnerJob.TestSpec test : job.tests()) {
            outcomes.add(runOne(job, test, loader));
        }
        return outcomes;
    }

    private static RunResult.TestOutcome runOne(RunnerJob job, RunnerJob.TestSpec test, ClassLoader loader) {
        try {
            JsonNode input = MAPPER.readTree(test.input());
            if (!input.isArray()) {
                throw new IllegalArgumentException("Вход теста должен быть JSON-массивом аргументов");
            }
            Class<?> solutionClass = Class.forName("Solution", true, loader);
            var constructor = solutionClass.getDeclaredConstructor();
            // Learner code may declare the class package-private in the default package.
            constructor.setAccessible(true);
            Object solution = constructor.newInstance();
            Method method = findMethod(solutionClass, job.method(), input.size());
            method.setAccessible(true);
            Class<?>[] parameterTypes = method.getParameterTypes();
            Object[] arguments = new Object[parameterTypes.length];
            for (int i = 0; i < parameterTypes.length; i++) {
                arguments[i] = JsonValues.toParam(parameterTypes[i], input.get(i), loader);
            }
            Object result = method.invoke(solution, arguments);
            JsonNode actual;
            if (job.mutatesFirstArg()) {
                actual = JsonValues.fromResult(arguments[0], job.params().get(0), MAPPER);
            } else {
                actual = JsonValues.fromResult(result, job.returns(), MAPPER);
            }
            JsonNode expected = MAPPER.readTree(test.expected());
            boolean passed = JsonValues.matches(expected, actual, job.unordered());
            return new RunResult.TestOutcome(test.name(), passed, expected.toString(), actual.toString(),
                    null, test.visible());
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause() == null ? e : e.getCause();
            return new RunResult.TestOutcome(test.name(), false, test.expected(), "—",
                    cause.getClass().getSimpleName() + ": " + cause.getMessage(), test.visible());
        } catch (Throwable e) {
            return new RunResult.TestOutcome(test.name(), false, test.expected(), "—",
                    e.getClass().getSimpleName() + ": " + e.getMessage(), test.visible());
        }
    }

    private static Method findMethod(Class<?> solutionClass, String name, int parameterCount) {
        for (Method method : solutionClass.getDeclaredMethods()) {
            if (method.getName().equals(name) && method.getParameterCount() == parameterCount) {
                return method;
            }
        }
        throw new IllegalArgumentException("В классе Solution не найден метод " + name + " с "
                + parameterCount + " параметрами");
    }
}
