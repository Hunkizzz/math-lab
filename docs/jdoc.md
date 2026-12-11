# JDoc

JDoc is the application's integrated knowledge workspace. It combines a document explorer and tabs with references, backlinks, search and actions that can open real application screens.

## Opening JDoc

Use the **JDoc** item in the sidebar, or route `#/jdoc` through the normal navigator. Existing topics and problems are available under `Темы · …` and `Задачи · …`; they are read-only projections and remain owned by the existing catalogue.

## Document format

A document is one JSON file plus an entry in `manifest.json`. It contains:

- `id`, `title`, `schemaVersion`
- metadata (`summary`, `locale`, `status`, `source`, custom attributes)
- `tags`, `category`
- ordered `blocks`

All IDs are stable and independent of file paths. References use `id#anchor` or the explicit `jdoc:id#anchor` form. Adapter references use `topic:<id>` and `problem:<id>`.

## Blocks

The initial schema implements:

heading, paragraph, list, table, code, image, link, callout, quote, collapsible, embedded document, exercise, quiz, action and adapter.

Paragraphs, quotes and callouts use typed inline runs: plain text, bold, italic, highlight, inline code, links and math expressions. The legacy Markdown subset is parsed into the same model by `InlineParser`/`MarkdownBlocks`; no HTML is stored.

## Actions

Actions are registered in `JDocActions.standard(...)`. Current IDs:

- `app.open-topic` (`id`)
- `app.open-problem` (`id`)
- `app.open-math-lab`
- `app.open-visualizer` (`id`)
- `jdoc.open-document` (`id`)
- `progress.toggle-topic` (`id`)

Unknown IDs and missing required arguments fail gracefully. A document can never execute arbitrary Java code.

## Adding a block type

1. Add a record variant to the sealed `Block` interface.
2. Register its JSON name in `@JsonSubTypes`.
3. Implement a `BlockRenderer` and register it in `StandardBlockRenderers.registry()`.
4. Add editor fields to `BlockDialog` if the Studio should edit it.
5. Add a model/round-trip and renderer test.

## Storage

User documents are stored under the application home:

```
<java-interview-lab-home>/jdoc/
  manifest.json
  <document-id>.json
  assets/
```

Writes are atomic; the manifest is updated with explorer metadata. Built-in documents are classpath resources under `src/main/resources/content/jdoc/`. User content is never mixed into progress state.

## Validation

Before saving, JDoc checks ID syntax, title, schema, duplicate block IDs/anchors, links, embedded documents, exercises, actions, image assets, quiz indexes and table row widths. A save with errors is rejected and the issues are shown in Studio. Unresolved references are reported rather than silently dropped.

## Current limitations

- No visual graph canvas; backlinks are shown as a list.
- Image assets are referenced by path; there is no drag-and-drop upload UI yet.
- Search is an in-memory index, intentionally avoiding a new search server.
- The Studio is a structured block editor with a raw JSON escape hatch, not a WYSIWYG editor.
- Existing content is projected read-only; editing the underlying source catalogue remains the existing content workflow.

## Next phase

Add a graph view over backlinks/tags, asset upload, draft/published publishing workflow, and a background index with a persistent SQLite/Lucene option if the catalogue grows substantially.
