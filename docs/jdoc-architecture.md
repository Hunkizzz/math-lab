# JDoc architecture

## Existing application assessment

The application is a single Gradle module (`java-interview-lab`) using Java 21, JavaFX 21, Jackson 2.18 and JUnit 5. It already has:

- `AppContext` for explicit service wiring (no DI framework).
- `ContentRepository` loading a JSON catalogue through `content/manifest.json`.
- Typed domain records for `Topic`, `Problem`, learning path, system-design tasks, incidents and interview-bank entries.
- Route-based `Navigator` + `ViewRouter`, with shell-level history and a JavaFX content host.
- `ProgressService` with a saved-design JSON slot, `Ui`/`Cards` helpers, and a Markdown view for existing bodies.
- Existing content is authored in Russian and must remain valid for the current learning views.

The existing JSON is not a document format: topics have sections/questions and problems have statements, hints, tests and solutions. Converting them into generic blocks at rest would duplicate data and break those domain workflows. JDoc therefore uses **read-only adapters** over the real repositories and keeps its own editable documents separate.

## Components

```
jdoc/
  model/          Document, Block sealed hierarchy, Inline, DocRef
  validation/     DocumentValidator, issues and severities
  storage/        DocumentRepository, classpath/file/composite implementations
  integration/    MarkdownBlocks, InlineParser, ExistingContentDocumentRepository
  engine/         DocumentEngine, DocumentResolver, action registry
  ui/             JDocView, JDocStudioView, BlockDialog
  ui/render/      RendererRegistry, JDocRenderer, StandardBlockRenderers
```

- **Model** is framework-free and immutable. JSON is only a persistence format.
- **Storage** is lazily loaded and cached. User documents live under `~/.java-interview-lab/jdoc/` (or `interviewlab.home`), one file per document plus a manifest. Built-in JSON documents come from `content/jdoc/`.
- **Engine** resolves IDs/anchors, validates references, computes backlinks, searches all documents and coordinates save operations. It has no JavaFX imports.
- **Renderer registry** maps each sealed block variant to one independent renderer. Adding a block requires a model variant, a JSON subtype registration and a renderer registration.
- **Action registry** is an explicit allow-list. JSON supplies only an action ID and string arguments; no scripts, reflection or arbitrary methods are reachable.
- **Viewer** owns explorer, tabs, history, search and the optional TOC/backlinks inspector.
- **Studio** edits the same typed model, validates with the same validator and previews with the same renderer.

## Existing content integration

`ExistingContentDocumentRepository` projects real topics and problems on demand:

- `topic:<id>` from `ContentRepository.topic(id)`
- `problem:<id>` from `ContentRepository.problem(id)`

The source JSON is not changed. Topic sections are parsed into JDoc blocks by `MarkdownBlocks`; questions become collapsible blocks, practice IDs become exercise blocks, and related IDs become document references. Problems become headings, statement paragraphs, tables of examples, hint accordions, code and a controlled `app.open-problem` action. The original topic/problem views still work and remain the authoritative services.

The built-in `jdoc` and `jdoc-authoring` documents are meta-documentation for the subsystem, not a replacement for educational content.

## Compatibility and risks

- Stable IDs are namespaced (`topic:`, `problem:`, user IDs). Renaming a source ID is a breaking reference change; validation reports it.
- Existing content is read-only in JDoc. Edits continue through its current workflow; JDoc only adds navigation and embedding.
- Search/backlinks index adapter documents lazily in memory. At current catalogue size (about 100 entries) this is simpler than adding Lucene/SQLite; it can be replaced behind `DocumentEngine` if needed.
- The schema version is stored on every document. A future schema bumps `CURRENT_SCHEMA` and migrates on load/save; a document newer than the running schema is rejected with `schema.future`.
- Missing assets, unknown action IDs, broken references and duplicate anchors are validation errors; invalid JSON is reported by the repository without crashing the application.
