package org.example.interviewlab.sandbox;

import javafx.concurrent.Task;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.example.interviewlab.AppContext;
import org.example.interviewlab.i18n.I18n;
import org.example.interviewlab.ui.Ui;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Visible Java playground: write a {@code Main}, feed stdin and execute it in the sandbox.
 * This is the user-facing counterpart of the isolation used by the test runner.
 */
public final class SandboxView {

    private final AppContext context;
    private final CodeSandbox sandbox;
    private final TextArea editor = new TextArea();
    private final TextArea stdin = new TextArea();
    private final TextArea output = new TextArea();
    private final Label status = new Label();
    private final Button run = Ui.primary(I18n.tr("sandbox.run"), this::execute);
    private final Map<String, String> examples = new LinkedHashMap<>();

    public SandboxView(AppContext context) {
        this.context = context;
        this.sandbox = new CodeSandbox(context.home().resolve("sandbox"));
        examples.put("Hello + stdin", """
                public class Main {
                    public static void main(String[] args) {
                        System.out.println("Привет из песочницы!");
                        System.out.println("args: " + java.util.Arrays.toString(args));
                    }
                }""");
        examples.put("Коллекции", """
                import java.util.*;
                
                public class Main {
                    public static void main(String[] args) {
                        Map<String, Integer> counts = new TreeMap<>();
                        for (String word : "java spring kafka java jvm kafka java".split(" ")) {
                            counts.merge(word, 1, Integer::sum);
                        }
                        counts.forEach((word, count) -> System.out.println(word + " = " + count));
                    }
                }""");
        examples.put("Streams", """
                import java.util.*;
                import java.util.stream.*;
                
                public class Main {
                    public static void main(String[] args) {
                        List<String> names = List.of("Ada", "Alan", "Grace", "Barbara");
                        Map<Integer, List<String>> byLength = names.stream()
                                .collect(Collectors.groupingBy(String::length, TreeMap::new, Collectors.toList()));
                        byLength.forEach((length, group) -> System.out.println(length + " -> " + group));
                    }
                }""");
        examples.put("Многопоточность", """
                import java.util.concurrent.atomic.AtomicInteger;
                
                public class Main {
                    public static void main(String[] args) throws Exception {
                        AtomicInteger counter = new AtomicInteger();
                        Thread first = new Thread(() -> { for (int i = 0; i < 10_000; i++) counter.incrementAndGet(); });
                        Thread second = new Thread(() -> { for (int i = 0; i < 10_000; i++) counter.incrementAndGet(); });
                        first.start(); second.start(); first.join(); second.join();
                        System.out.println("counter = " + counter.get());
                    }
                }""");
    }

    public Node build() {
        VBox page = Ui.page();
        page.setMaxWidth(900);

        Label title = Ui.label(I18n.tr("title.sandbox"), "h1");
        Label subtitle = Ui.label(I18n.tr("sandbox.subtitle"), "muted");
        subtitle.setWrapText(true);
        subtitle.setMaxWidth(Double.MAX_VALUE);

        boolean docker = sandbox.dockerActive();
        Label mode = Ui.label(sandbox.modeLabel(), docker ? "ok-text" : "warn-text", "small");
        mode.setWrapText(true);
        mode.setMaxWidth(Double.MAX_VALUE);

        editor.setPrefRowCount(14);
        editor.setWrapText(false);
        editor.getStyleClass().add("mono");
        editor.setId("sandbox-editor");
        editor.setText(examples.values().iterator().next());

        ComboBox<String> exampleBox = new ComboBox<>();
        exampleBox.getItems().addAll(examples.keySet());
        exampleBox.setValue(examples.keySet().iterator().next());
        exampleBox.setOnAction(event -> {
            String code = examples.get(exampleBox.getValue());
            if (code != null) {
                editor.setText(code);
            }
        });

        stdin.setPromptText(I18n.tr("sandbox.stdin"));
        stdin.setPrefRowCount(2);
        stdin.getStyleClass().add("mono");

        output.setEditable(false);
        output.setWrapText(false);
        output.setPrefRowCount(10);
        output.getStyleClass().add("mono");
        output.setId("sandbox-output");
        output.setPromptText(I18n.tr("sandbox.output"));

        run.setId("sandbox-run");
        run.setOnAction(event -> execute());
        Button clear = Ui.button(I18n.tr("sandbox.clear"), () -> {
            output.clear();
            status.setText("");
        });
        HBox actions = new HBox(10, run, clear, status);
        actions.setAlignment(Pos.CENTER_LEFT);

        VBox editorCard = Ui.card(
                new HBox(10, Ui.label(I18n.tr("sandbox.examples"), "small"), exampleBox, Ui.hSpacer(), mode),
                editor,
                Ui.label(I18n.tr("sandbox.stdin"), "h3"),
                stdin,
                actions,
                Ui.label(I18n.tr("sandbox.output"), "h3"),
                output);
        VBox.setVgrow(output, Priority.ALWAYS);
        page.getChildren().addAll(title, subtitle, editorCard,
                Ui.label(I18n.tr("sandbox.limits"), "muted", "small"));
        return Ui.scroll(page);
    }

    private void execute() {
        String source = editor.getText();
        String input = stdin.getText();
        run.setDisable(true);
        output.clear();
        status.setText(I18n.tr("sandbox.running"));
        status.getStyleClass().setAll("muted", "small");

        Task<CodeSandbox.Result> task = new Task<>() {
            @Override
            protected CodeSandbox.Result call() {
                return sandbox.run(source, input);
            }
        };
        task.setOnSucceeded(event -> {
            CodeSandbox.Result result = task.getValue();
            output.setText(result.output());
            String prefix = result.compileError()
                    ? I18n.tr("sandbox.compileError")
                    : I18n.tr("sandbox.done");
            status.setText(prefix + " · " + result.durationMs() + " мс · "
                    + (result.timedOut() ? I18n.tr("sandbox.timeout") : result.mode()));
            status.getStyleClass().setAll(result.compileError() ? "error-text" : "ok-text", "small");
            run.setDisable(false);
        });
        task.setOnFailed(event -> {
            output.setText(String.valueOf(task.getException()));
            status.setText(I18n.tr("sandbox.failed"));
            status.getStyleClass().setAll("error-text", "small");
            run.setDisable(false);
        });
        Thread thread = new Thread(task, "java-sandbox");
        thread.setDaemon(true);
        thread.start();
    }
}
