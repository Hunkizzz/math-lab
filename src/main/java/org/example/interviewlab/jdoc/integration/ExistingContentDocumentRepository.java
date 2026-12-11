package org.example.interviewlab.jdoc.integration;

import org.example.interviewlab.content.ContentRepository;
import org.example.interviewlab.content.Problem;
import org.example.interviewlab.content.Topic;
import org.example.interviewlab.jdoc.model.Block;
import org.example.interviewlab.jdoc.model.DocRef;
import org.example.interviewlab.jdoc.model.Document;
import org.example.interviewlab.jdoc.model.DocumentDescriptor;
import org.example.interviewlab.jdoc.model.DocumentMetadata;
import org.example.interviewlab.jdoc.model.Inline;
import org.example.interviewlab.jdoc.storage.DocumentRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Read-only adapter over the existing topic and problem catalogue. Existing entities keep their
 * own models and services; JDoc simply projects them into documents on demand.
 *
 * <p>IDs are stable and namespaced: {@code topic:<topic-id>} and {@code problem:<problem-id>}.
 * Nothing is copied or migrated, so edits to the source JSON automatically appear in JDoc.</p>
 */
public final class ExistingContentDocumentRepository implements DocumentRepository {

    private final ContentRepository content;
    private final Map<String, DocumentDescriptor> descriptors = new LinkedHashMap<>();
    private final Map<String, Document> cache = new LinkedHashMap<>();

    public ExistingContentDocumentRepository(ContentRepository content) {
        this.content = content;
        index();
    }

    private void index() {
        for (Topic topic : content.topics()) {
            String id = "topic:" + topic.id();
            descriptors.put(id, new DocumentDescriptor(id, topic.title(),
                    "Темы · " + topic.section(), topic.tags(), topic.summary(),
                    "existing", true));
        }
        for (Problem problem : content.problems()) {
            String id = "problem:" + problem.id();
            descriptors.put(id, new DocumentDescriptor(id, problem.title(),
                    "Задачи · " + problem.category(), problem.tags(),
                    problem.statement().description(), "existing", true));
        }
    }

    @Override
    public List<DocumentDescriptor> descriptors() {
        return List.copyOf(descriptors.values());
    }

    @Override
    public Optional<Document> find(String id) {
        if (id == null) {
            return Optional.empty();
        }
        Document cached = cache.get(id);
        if (cached != null) {
            return Optional.of(cached);
        }
        Document document = null;
        if (id.startsWith("topic:")) {
            document = content.topic(id.substring("topic:".length()))
                    .map(this::topicDocument).orElse(null);
        } else if (id.startsWith("problem:")) {
            document = content.problem(id.substring("problem:".length()))
                    .map(this::problemDocument).orElse(null);
        }
        if (document != null) {
            cache.put(id, document);
            return Optional.of(document);
        }
        return Optional.empty();
    }

    private Document topicDocument(Topic topic) {
        String prefix = "topic-" + topic.id();
        List<Block> blocks = new ArrayList<>();
        AtomicInteger sequence = new AtomicInteger();
        blocks.add(new Block.Heading("overview", topic.title(), 1, "overview"));
        blocks.add(Block.paragraph(topic.summary()));
        for (Topic.Section section : topic.sections()) {
            blocks.add(new Block.Heading(next(prefix, sequence), section.heading(), 2,
                    "h-" + sequence.get()));
            blocks.addAll(MarkdownBlocks.parse(section.body(), prefix));
        }
        if (!topic.questions().isEmpty()) {
            blocks.add(new Block.Heading(next(prefix, sequence), "Вопросы интервьюера", 2,
                    "questions"));
            for (Topic.Question question : topic.questions()) {
                List<Block> answer = new ArrayList<>();
                answer.add(new Block.Paragraph(next(prefix, sequence),
                        InlineParser.parse(question.answer())));
                blocks.add(new Block.Collapsible(next(prefix, sequence), question.question(),
                        answer, false));
            }
        }
        if (!topic.practiceProblemIds().isEmpty()) {
            blocks.add(new Block.Heading(next(prefix, sequence), "Практика", 2, "practice"));
            for (String problemId : topic.practiceProblemIds()) {
                blocks.add(new Block.Exercise(next(prefix, sequence), problemId, "", false));
            }
        }
        if (!topic.related().isEmpty()) {
            blocks.add(new Block.Heading(next(prefix, sequence), "Связанные темы", 2, "related"));
            for (String related : topic.related()) {
                blocks.add(new Block.LinkBlock(next(prefix, sequence), related,
                        DocRef.document("topic:" + related), null));
            }
        }
        return new Document("topic:" + topic.id(), topic.title(), Document.CURRENT_SCHEMA,
                new DocumentMetadata(topic.summary(), "ru", "published", "existing/topic", Map.of()),
                topic.tags(), "Темы · " + topic.section(), blocks);
    }

    private Document problemDocument(Problem problem) {
        String prefix = "problem-" + problem.id();
        List<Block> blocks = new ArrayList<>();
        AtomicInteger sequence = new AtomicInteger();
        blocks.add(new Block.Heading("overview", problem.title(), 1, "overview"));
        blocks.addAll(MarkdownBlocks.parse(problem.statement().description(), prefix));

        blocks.add(new Block.Heading(next(prefix, sequence), "Формат", 2, "format"));
        if (!problem.statement().input().isBlank()) {
            blocks.add(Block.paragraph("Вход: " + problem.statement().input()));
        }
        if (!problem.statement().output().isBlank()) {
            blocks.add(Block.paragraph("Выход: " + problem.statement().output()));
        }
        if (!problem.statement().constraints().isEmpty()) {
            List<Block.ListItem> items = problem.statement().constraints().stream()
                    .map(Block.ListItem::new).toList();
            blocks.add(new Block.ListBlock(next(prefix, sequence), false, items));
        }
        if (!problem.statement().examples().isEmpty()) {
            List<List<String>> rows = new ArrayList<>();
            for (Problem.Example example : problem.statement().examples()) {
                rows.add(List.of(example.input(), example.output(), example.explanation()));
            }
            blocks.add(new Block.TableBlock(next(prefix, sequence), "Примеры",
                    List.of("Вход", "Выход", "Объяснение"), rows));
        }
        if (!problem.statement().edgeCases().isEmpty()) {
            blocks.add(new Block.Callout(next(prefix, sequence), "warning", "Краевые случаи",
                    problem.statement().edgeCases().stream().map(Inline.Text::new)
                            .map(Inline.class::cast).toList()));
        }
        if (!problem.hints().isEmpty()) {
            blocks.add(new Block.Heading(next(prefix, sequence), "Подсказки", 2, "hints"));
            for (Problem.Hint hint : problem.hints()) {
                List<Block> body = List.of(Block.paragraph(hint.text()));
                blocks.add(new Block.Collapsible(next(prefix, sequence),
                        hint.order() + ". " + hint.title(), body, false));
            }
        }
        Problem.SolutionDoc solution = problem.solution();
        if (!solution.code().isBlank()) {
            blocks.add(new Block.Heading(next(prefix, sequence), "Решение", 2, "solution"));
            blocks.add(new Block.CodeBlock(next(prefix, sequence), "java", solution.code()));
        }
        if (!solution.approach().isBlank()) {
            blocks.add(new Block.Heading(next(prefix, sequence), "Подход", 2, "approach"));
            blocks.addAll(MarkdownBlocks.parse(solution.approach(), prefix));
        }
        blocks.add(new Block.Action(next(prefix, sequence), "Открыть задачу в тренажёре",
                "app.open-problem", Map.of("id", problem.id()), "primary"));
        if (!problem.related().isEmpty()) {
            blocks.add(new Block.Heading(next(prefix, sequence), "Связанные задачи", 2, "related"));
            for (String related : problem.related()) {
                blocks.add(new Block.LinkBlock(next(prefix, sequence), related,
                        DocRef.document("problem:" + related), null));
            }
        }
        return new Document("problem:" + problem.id(), problem.title(), Document.CURRENT_SCHEMA,
                new DocumentMetadata(problem.statement().description(), "ru", "published",
                        "existing/problem", Map.of("difficulty", problem.difficulty().name())),
                problem.tags(), "Задачи · " + problem.category(), blocks);
    }

    private static String next(String prefix, AtomicInteger sequence) {
        return prefix + "-" + sequence.incrementAndGet();
    }
}
