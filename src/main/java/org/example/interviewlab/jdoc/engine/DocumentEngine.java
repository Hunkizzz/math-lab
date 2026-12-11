package org.example.interviewlab.jdoc.engine;

import org.example.interviewlab.jdoc.model.Block;
import org.example.interviewlab.jdoc.model.DocRef;
import org.example.interviewlab.jdoc.model.Document;
import org.example.interviewlab.jdoc.model.DocumentDescriptor;
import org.example.interviewlab.jdoc.model.Inline;
import org.example.interviewlab.jdoc.model.SearchHit;
import org.example.interviewlab.jdoc.storage.DocumentRepository;
import org.example.interviewlab.jdoc.validation.DocumentValidator;
import org.example.interviewlab.jdoc.validation.ValidationIssue;
import org.example.interviewlab.jdoc.validation.ValidationResult;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Application-facing facade over storage, resolution, validation, relationships and search.
 * It deliberately has no JavaFX imports; the workspace only consumes these methods.
 */
public final class DocumentEngine {

    private final DocumentRepository repository;
    private final JDocActionRegistry actions;
    private final DocumentResolver resolver;
    private final DocumentValidator validator;
    private final Map<String, List<DocumentDescriptor>> backlinks = new LinkedHashMap<>();
    private final Map<String, Document> indexedDocuments = new LinkedHashMap<>();
    private boolean indexReady;
    private String lastError = "";

    public DocumentEngine(DocumentRepository repository, JDocActionRegistry actions) {
        this.repository = repository;
        this.actions = actions;
        this.resolver = new DocumentResolver(repository);
        this.validator = new DocumentValidator(resolver::resolves, actions::has,
                path -> repository.asset(path).isPresent());
    }

    public DocumentRepository repository() {
        return repository;
    }

    public DocumentResolver resolver() {
        return resolver;
    }

    public JDocActionRegistry actions() {
        return actions;
    }

    public List<DocumentDescriptor> documents() {
        return repository.descriptors().stream()
                .sorted(Comparator.comparing(DocumentDescriptor::category)
                        .thenComparing(DocumentDescriptor::title, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    public Optional<DocumentDescriptor> descriptor(String id) {
        return documents().stream().filter(descriptor -> descriptor.id().equals(id)).findFirst();
    }

    public Optional<Document> document(String id) {
        Optional<Document> document = resolver.resolve(id);
        if (document.isEmpty() && !repository.lastError().isBlank()) {
            lastError = repository.lastError();
        }
        return document;
    }

    public Optional<byte[]> asset(String path) {
        return repository.asset(path);
    }

    public ValidationResult validate(Document document) {
        return validator.validate(document);
    }

    public Document save(Document document) throws IOException {
        ValidationResult result = validate(document);
        if (result.hasErrors()) {
            throw new InvalidDocumentException(result);
        }
        repository.save(document);
        refresh();
        return document;
    }

    /** Rebuilds the lazy relationship/search index after a save or an external file change. */
    public void refresh() {
        indexedDocuments.clear();
        backlinks.clear();
        indexReady = false;
        lastError = "";
    }

    public List<DocumentDescriptor> backlinks(String id) {
        ensureIndex();
        return backlinks.getOrDefault(id, List.of());
    }

    public List<SearchHit> search(String query) {
        String normalized = query == null ? "" : query.strip().toLowerCase(Locale.ROOT);
        if (normalized.isBlank()) {
            return List.of();
        }
        ensureIndex();
        List<String> tokens = List.of(normalized.split("\\s+"));
        List<SearchHit> hits = new ArrayList<>();
        for (DocumentDescriptor descriptor : documents()) {
            Document document = indexedDocuments.get(descriptor.id());
            if (document == null) {
                continue;
            }
            String title = document.title().toLowerCase(Locale.ROOT);
            String summary = document.metadata().summary().toLowerCase(Locale.ROOT);
            String tags = String.join(" ", document.tags()).toLowerCase(Locale.ROOT);
            String body = text(document).toLowerCase(Locale.ROOT);
            boolean matches = tokens.stream().allMatch(token -> title.contains(token)
                    || summary.contains(token) || tags.contains(token) || body.contains(token));
            if (!matches) {
                continue;
            }
            double score = 0;
            for (String token : tokens) {
                if (title.contains(token)) {
                    score += 8;
                }
                if (tags.contains(token)) {
                    score += 3;
                }
                if (summary.contains(token)) {
                    score += 2;
                }
                if (body.contains(token)) {
                    score += 1;
                }
            }
            hits.add(new SearchHit(document.id(), document.title(), document.category(),
                    snippet(body, tokens.get(0)), score));
        }
        return hits.stream().sorted(Comparator.comparingDouble(SearchHit::score).reversed()
                .thenComparing(SearchHit::title)).limit(60).toList();
    }

    public List<Block.Heading> headings(Document document) {
        List<Block.Heading> headings = new ArrayList<>();
        collectHeadings(document.blocks(), headings);
        return headings;
    }

    public String lastError() {
        return lastError.isBlank() ? repository.lastError() : lastError;
    }

    private void ensureIndex() {
        if (indexReady) {
            return;
        }
        indexReady = true;
        for (DocumentDescriptor descriptor : documents()) {
            Document document = repository.find(descriptor.id()).orElse(null);
            if (document == null) {
                continue;
            }
            indexedDocuments.put(descriptor.id(), document);
            for (String target : references(document)) {
                backlinks.computeIfAbsent(target, key -> new ArrayList<>()).add(descriptor);
            }
        }
    }

    private static void collectHeadings(List<Block> blocks, List<Block.Heading> headings) {
        for (Block block : blocks) {
            if (block instanceof Block.Heading heading) {
                headings.add(heading);
            } else if (block instanceof Block.Collapsible collapsible) {
                collectHeadings(collapsible.blocks(), headings);
            }
        }
    }

    private static Set<String> references(Document document) {
        Set<String> result = new LinkedHashSet<>();
        collectReferences(document.blocks(), result);
        return result;
    }

    private static void collectReferences(List<Block> blocks, Set<String> result) {
        for (Block block : blocks) {
            switch (block) {
                case Block.LinkBlock link -> add(link.target(), result);
                case Block.EmbeddedDocument embedded -> add(embedded.document(), result);
                case Block.Exercise exercise -> {
                    if (!exercise.problemId().isBlank()) {
                        result.add("problem:" + exercise.problemId());
                    }
                }
                case Block.Callout callout -> collectInlineReferences(callout.body(), result);
                case Block.Quote quote -> collectInlineReferences(quote.body(), result);
                case Block.Paragraph paragraph ->
                        collectInlineReferences(paragraph.inlines(), result);
                case Block.Collapsible collapsible ->
                        collectReferences(collapsible.blocks(), result);
                case Block.Adapter adapter -> {
                    if (!adapter.sourceId().isBlank()) {
                        result.add(adapter.sourceType() + ":" + adapter.sourceId());
                    }
                }
                default -> {
                }
            }
        }
    }

    private static void collectInlineReferences(List<Inline> inlines, Set<String> result) {
        for (Inline inline : inlines) {
            if (inline instanceof Inline.Link link) {
                add(link.target(), result);
            }
        }
    }

    private static void add(DocRef reference, Set<String> result) {
        if (reference != null) {
            result.add(reference.documentId());
        }
    }

    private static String text(Document document) {
        StringBuilder builder = new StringBuilder();
        appendBlocks(document.blocks(), builder);
        return builder.toString();
    }

    private static void appendBlocks(List<Block> blocks, StringBuilder builder) {
        for (Block block : blocks) {
            switch (block) {
                case Block.Heading heading -> builder.append(heading.text()).append('\n');
                case Block.Paragraph paragraph -> appendInlines(paragraph.inlines(), builder);
                case Block.ListBlock list -> list.items().forEach(item ->
                        builder.append(item.text()).append('\n'));
                case Block.TableBlock table -> {
                    builder.append(String.join(" ", table.headers())).append('\n');
                    table.rows().forEach(row -> builder.append(String.join(" ", row)).append('\n'));
                }
                case Block.CodeBlock code -> builder.append(code.code()).append('\n');
                case Block.ImageBlock image -> builder.append(image.alt()).append(' ')
                        .append(image.caption()).append('\n');
                case Block.LinkBlock link -> builder.append(link.text()).append('\n');
                case Block.Callout callout -> {
                    builder.append(callout.title()).append('\n');
                    appendInlines(callout.body(), builder);
                }
                case Block.Quote quote -> appendInlines(quote.body(), builder);
                case Block.Collapsible collapsible -> {
                    builder.append(collapsible.title()).append('\n');
                    appendBlocks(collapsible.blocks(), builder);
                }
                case Block.EmbeddedDocument embedded -> builder.append(embedded.document().documentId())
                        .append('\n');
                case Block.Exercise exercise -> builder.append(exercise.problemId()).append('\n');
                case Block.Quiz quiz -> {
                    builder.append(quiz.question()).append('\n');
                    quiz.options().forEach(option -> builder.append(option).append('\n'));
                }
                case Block.Action action -> builder.append(action.label()).append('\n');
                case Block.Adapter adapter -> builder.append(adapter.title()).append(' ')
                        .append(adapter.sourceId()).append('\n');
            }
        }
    }

    private static void appendInlines(List<Inline> inlines, StringBuilder builder) {
        for (Inline inline : inlines) {
            switch (inline) {
                case Inline.Text text -> builder.append(text.text());
                case Inline.Bold bold -> builder.append(bold.text());
                case Inline.Italic italic -> builder.append(italic.text());
                case Inline.Highlight highlight -> builder.append(highlight.text());
                case Inline.Code code -> builder.append(code.text());
                case Inline.Link link -> builder.append(link.text());
                case Inline.Math math -> builder.append(math.expression());
            }
            builder.append(' ');
        }
        builder.append('\n');
    }

    private static String snippet(String body, String token) {
        int index = body.indexOf(token);
        if (index < 0) {
            return body.length() <= 180 ? body : body.substring(0, 180) + "…";
        }
        int start = Math.max(0, index - 70);
        int end = Math.min(body.length(), index + 130);
        return (start > 0 ? "…" : "") + body.substring(start, end).replace('\n', ' ')
                + (end < body.length() ? "…" : "");
    }

    /** Thrown when a save is attempted with unresolved references or invalid structure. */
    public static final class InvalidDocumentException extends RuntimeException {
        @java.io.Serial
        private static final long serialVersionUID = 1L;

        private final transient ValidationResult result;

        public InvalidDocumentException(ValidationResult result) {
            super("Документ не прошёл валидацию: " + result.errors());
            this.result = result;
        }

        public ValidationResult result() {
            return result;
        }

        public List<ValidationIssue> issues() {
            return result.issues();
        }
    }
}
