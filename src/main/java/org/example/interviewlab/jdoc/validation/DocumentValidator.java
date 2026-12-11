package org.example.interviewlab.jdoc.validation;

import org.example.interviewlab.jdoc.model.Block;
import org.example.interviewlab.jdoc.model.DocRef;
import org.example.interviewlab.jdoc.model.Document;
import org.example.interviewlab.jdoc.model.Inline;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * Structural and cross-reference validation. It has no JavaFX or storage dependency; the
 * repository supplies predicates for resolvable references, actions, and assets.
 */
public final class DocumentValidator {

    private static final Pattern ID = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._:-]*");

    private final Predicate<DocRef> referenceExists;
    private final Predicate<String> actionExists;
    private final Predicate<String> assetExists;

    public DocumentValidator(Predicate<DocRef> referenceExists,
                             Predicate<String> actionExists,
                             Predicate<String> assetExists) {
        this.referenceExists = referenceExists == null ? ref -> false : referenceExists;
        this.actionExists = actionExists == null ? id -> false : actionExists;
        this.assetExists = assetExists == null ? path -> true : assetExists;
    }

    public static DocumentValidator permissive() {
        return new DocumentValidator(ref -> true, id -> true, path -> true);
    }

    public ValidationResult validate(Document document) {
        List<ValidationIssue> issues = new ArrayList<>();
        if (document == null) {
            return new ValidationResult(List.of(new ValidationIssue(
                    Severity.ERROR, "document.null", "Документ отсутствует", "")));
        }
        if (!ID.matcher(document.id()).matches()) {
            issues.add(error("id.invalid",
                    "ID должен содержать только буквы, цифры, '.', '_', ':' или '-'",
                    "id"));
        }
        if (document.title().isBlank()) {
            issues.add(error("title.blank", "Заголовок обязателен", "title"));
        }
        if (document.schemaVersion() > Document.CURRENT_SCHEMA) {
            issues.add(error("schema.future",
                    "Схема " + document.schemaVersion() + " новее поддерживаемой "
                            + Document.CURRENT_SCHEMA, "schemaVersion"));
        }
        Set<String> blockIds = new HashSet<>();
        Set<String> anchors = new HashSet<>();
        validateBlocks(document.blocks(), "blocks", blockIds, anchors, issues, document.id());
        return new ValidationResult(issues);
    }

    private void validateBlocks(List<Block> blocks, String path, Set<String> blockIds,
                                Set<String> anchors, List<ValidationIssue> issues,
                                String documentId) {
        for (int i = 0; i < blocks.size(); i++) {
            Block block = blocks.get(i);
            String blockPath = path + "[" + i + "]";
            if (block == null) {
                issues.add(error("block.null", "Пустой блок", blockPath));
                continue;
            }
            if (block.id() != null && !block.id().isBlank()
                    && !blockIds.add(block.id())) {
                issues.add(warning("block.duplicate-id",
                        "Повторяющийся id блока: " + block.id(), blockPath));
            }
            switch (block) {
                case Block.Heading heading -> {
                    if (heading.text().isBlank()) {
                        issues.add(error("heading.blank", "Заголовок пуст", blockPath));
                    }
                    if (heading.anchor() != null && !anchors.add(heading.anchor())) {
                        issues.add(error("anchor.duplicate",
                                "Повторяющийся anchor: " + heading.anchor(), blockPath));
                    }
                }
                case Block.Paragraph paragraph -> validateInlines(paragraph.inlines(), blockPath + ".inlines",
                        issues, documentId);
                case Block.ListBlock list -> list.items().forEach(item -> {
                    if (item.text().isBlank()) {
                        issues.add(warning("list.blank-item", "Пустой пункт списка", blockPath));
                    }
                });
                case Block.TableBlock table -> {
                    for (int r = 0; r < table.rows().size(); r++) {
                        if (table.rows().get(r).size() != table.headers().size()) {
                            issues.add(warning("table.row-width",
                                    "Строка " + r + " не совпадает по ширине с заголовком",
                                    blockPath + ".rows[" + r + "]"));
                        }
                    }
                }
                case Block.CodeBlock code -> {
                    if (code.code().isBlank()) {
                        issues.add(warning("code.blank", "Пустой блок кода", blockPath));
                    }
                }
                case Block.ImageBlock image -> {
                    if (image.src().isBlank()) {
                        issues.add(error("image.src", "Не указан src изображения", blockPath));
                    } else if (!assetExists.test(image.src())) {
                        issues.add(error("image.missing",
                                "Ассет не найден: " + image.src(), blockPath));
                    }
                }
                case Block.LinkBlock link -> {
                    if (link.target() != null) {
                        checkReference(link.target(), blockPath + ".target", issues);
                    } else if (link.url() == null) {
                        issues.add(error("link.target", "У ссылки нет target или url", blockPath));
                    }
                }
                case Block.Callout callout -> validateInlines(callout.body(),
                        blockPath + ".body", issues, documentId);
                case Block.Quote quote -> validateInlines(quote.body(),
                        blockPath + ".body", issues, documentId);
                case Block.Collapsible collapsible -> validateBlocks(collapsible.blocks(),
                        blockPath + ".blocks", blockIds, anchors, issues, documentId);
                case Block.EmbeddedDocument embedded -> {
                    if (embedded.document() == null) {
                        issues.add(error("embedded.target", "Не указан встроенный документ", blockPath));
                    } else {
                        checkReference(embedded.document(), blockPath + ".document", issues);
                    }
                }
                case Block.Exercise exercise -> {
                    if (exercise.problemId().isBlank()) {
                        issues.add(error("exercise.problem", "Не указан problemId", blockPath));
                    } else {
                        checkReference(DocRef.document("problem:" + exercise.problemId()),
                                blockPath + ".problemId", issues);
                    }
                }
                case Block.Quiz quiz -> {
                    if (quiz.options().isEmpty()) {
                        issues.add(error("quiz.options", "У квиза нет вариантов", blockPath));
                    } else if (quiz.correctIndex() < 0 || quiz.correctIndex() >= quiz.options().size()) {
                        issues.add(error("quiz.correct", "correctIndex вне диапазона", blockPath));
                    }
                }
                case Block.Action action -> {
                    if (action.actionId().isBlank()) {
                        issues.add(error("action.id", "Не указан actionId", blockPath));
                    } else if (!actionExists.test(action.actionId())) {
                        issues.add(error("action.unknown",
                                "Действие не зарегистрировано: " + action.actionId(), blockPath));
                    }
                }
                case Block.Adapter adapter -> {
                    if (adapter.sourceType().isBlank() || adapter.sourceId().isBlank()) {
                        issues.add(error("adapter.source",
                                "Adapter требует sourceType и sourceId", blockPath));
                    }
                }
            }
        }
    }

    private void validateInlines(List<Inline> inlines, String path,
                                 List<ValidationIssue> issues, String documentId) {
        for (int i = 0; i < inlines.size(); i++) {
            Inline inline = inlines.get(i);
            if (inline instanceof Inline.Link link && link.target() != null) {
                checkReference(link.target(), path + "[" + i + "]", issues);
            }
        }
    }

    private void checkReference(DocRef reference, String path, List<ValidationIssue> issues) {
        if (reference == null) {
            return;
        }
        if (!referenceExists.test(reference)) {
            issues.add(error("reference.unresolved",
                    "Ссылка не разрешается: " + reference.uri(), path));
        }
    }

    private static ValidationIssue error(String code, String message, String path) {
        return new ValidationIssue(Severity.ERROR, code, message, path);
    }

    private static ValidationIssue warning(String code, String message, String path) {
        return new ValidationIssue(Severity.WARNING, code, message, path);
    }
}
