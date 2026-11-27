---
id: TICKET-01M8EGSPYCPKQBGJP71S3E67CN
handle: TICKET-0051
type: ticket
title: The Task graph
status: resolved
revision: 1
created: 2026-11-27T12:48:31.692735100Z
updated: 2026-11-27T12:48:31.692735100Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY19G1NDKP9Y44GX52Y
    rel: depends-on
    handle: TICKET-0004
  - id: TICKET-01M8EGSPY114FAAGFYNH0W3WTX
    rel: depends-on
    handle: TICKET-0005
  - id: TICKET-01M8EGSPY1J6GFH9ZEFGKX4NDA
    rel: depends-on
    handle: TICKET-0007
  - id: TICKET-01M8EGSPY1J6CBXDHV5HQZHCXN
    rel: depends-on
    handle: TICKET-0012
  - id: TICKET-01M8EGSPY4J9HT5G7TBYJ2MQM7
    rel: depends-on
    handle: TICKET-0021
  - id: TICKET-01M8EGSPYBCWJQSRCRRSXHQBSS
    rel: depends-on
    handle: TICKET-0041
  - id: TICKET-01M8EGSPYCF1KSTWN9BE9F96DS
    rel: depends-on
    handle: TICKET-0048
  - id: TICKET-01M8EGSPYCA78SWKQ8HQY8DPT5
    rel: depends-on
    handle: TICKET-0049
  - id: TICKET-01M8EGSPYCATPG8AR32SW15YWV
    rel: depends-on
    handle: TICKET-0050
  - id: TICKET-01M8EGSPY19G1NDKP9Y44GX52Y
    rel: amends
    handle: TICKET-0004
  - id: TICKET-01M8EGSPY114FAAGFYNH0W3WTX
    rel: amends
    handle: TICKET-0005
  - id: TICKET-01M8EGSPY4J9HT5G7TBYJ2MQM7
    rel: amends
    handle: TICKET-0021
kind: grilling
gist: '`at-task graph [--filter …] [--inputs] [--outputs]` writes a Mermaid `flowchart
  LR` (`x-cli-text`, fenced in md by the new `x-cli-fence`): Tasks, Sets, Loops by
  state in Group subgraphs, stubs for edges leaving the filter; `depends-on` solid;
  files and Documents with an owner (first writer in Planned Order, thick edge) and
  numbered co-writers; dotted derived dependencies from inputs, flagged when against
  Planned Order; one style line per class, overridable by `common.graph.styles.<class>`
  (T-0023).'
resolved: 2026-11-27T12:48:31.612000100Z
---
# The Task graph

## Question

[Query, output and graph enhancements in P2](TICKET-0048-query-output-and-graph-enhancements-in-p.md) gives `at-task` a `graph` command (T-0023): a Mermaid graph of the Tasks, their `depends-on` and their inputs and outputs, selected by a [Filter Expression](TICKET-0049-filter-expressions.md). Inputs are globs, Document ids or a Loop's outputs; outputs are paths, Document types or `enrich` targets ([Outputs as a contract](TICKET-0041-outputs-as-a-contract.md)). Sets and Loops carry `depends-on` too ([Sets and iteration](TICKET-0012-sets-and-iteration.md)). The dispatcher prints a command's text form generically, and the response may be one raw text property ([Raw text output of one response field](TICKET-0021-raw-text-output-of-one-response-field.md)). What does the graph draw, how are files shared between Tasks shown, how is it styled, and how does it reach the reader?

## Resolution

> Amended by [The Document graph](TICKET-0052-the-document-graph.md): the style classes and their defaults form one catalogue in `common`, shared by both graphs; `common.graph.styles.<class>` is checked against the whole catalogue (item 10), so a class only `at-doc graph` draws is no exit 2 in `at-task graph`.

Grilled with the human while detailing T-0023. Amends [OpenAPI to CLI mapping](TICKET-0004-openapi-to-cli-mapping.md), [CLI conventions](TICKET-0005-cli-conventions.md) and [Raw text output of one response field](TICKET-0021-raw-text-output-of-one-response-field.md). No new terms in `CONTEXT.md`: the owner of an output is a drawing rule of `graph`, not a domain term. No ADR.

1. **Command**: `at-task graph [--filter '<expr>']… [--inputs] [--outputs]` writes a `flowchart LR`. `--filter` works as in `at-task list` (repeatable, AND-combined, same fields); without it every Task, Set and Loop is drawn, `done` and `cancelled` included, as `list` shows them. No `--limit`, `--offset` or direction flag. The command is not marked `x-cli-objects`, so `--format fields:` and `print:` are refused (exit 2).
2. **Output**: the response is `{mermaid: "<text>"}` with `x-cli-text: mermaid`, so `--format text` prints the bare graph and `--format json` the object. A new generic operation extension `x-cli-fence: <language>` wraps the `x-cli-text` output in a fenced code block of that language with `--format md` (```` ```mermaid ````), so the graph renders when pasted into Markdown. The startup contract check rejects `x-cli-fence` on an operation without `x-cli-text`. `at-doc graph` (T-0024) reuses it.
3. **Work nodes**: every selected Task, Set and Loop is a node labelled `<Handle>: <title>` (the full title), styled by its derived `state` (`ready`, `waiting`, `blocked`, `in-progress`, `in-review`, `done`, `cancelled`); Sets and Loops have their own node shapes. Each Group is a `subgraph`, from the entries' `group` key.
4. **Stubs**: an entry outside the filter that an edge of a drawn entry needs (a `depends-on` target, a writer of a file a drawn Task reads, the owner of a drawn file) is a stub node, labelled with its Handle only and styled `stub`; it is never expanded further.
5. **Work edges**, always drawn:
   - `depends-on` between Tasks, Sets and Loops: a solid edge.
   - Labelled edges in the light `structural` style: a Loop's `for-each` Set, a Set's generator (`generates`, from `generator.task` or `generator.outputs-of`), an Update Task's `updates`, and an Instance Task's `derives-from` its Loop.
6. **Outputs** (`--outputs`):
   - A `path` output is a file node, one per path, labelled with the path. An `{id, mode: enrich}` output is a Document node, one per Document `id`, labelled `<Handle>: <title>` through the `Documents` port.
   - A `{type, kind?}` output is drawn as the Documents that already derive from the Task; until one exists, a `placeholder` node `new <type> (<kind>)` that belongs to that Task alone.
   - **Owner**: the first entry in Planned Order naming a file or Document as its output, over the whole Task List, not only the selected entries, so the owner does not change with the filter. The owner's edge is thick (`==>`).
   - **Co-writers**: every further entry naming the same output gets a solid edge labelled with its position among the writers in Planned Order (`-->|2|`, `-->|3|`). A file or Document with more than one writer is styled `shared`.
7. **Inputs** (`--inputs`): dotted edges from the input to the Task.
   - An `{id}` input is the Document node of that id (shared with outputs).
   - A `{glob}` input is its own node labelled with the glob, connected by a dotted edge to every `path` output node of the drawn graph it matches. The file system is not expanded.
   - A `{from: L-…}` input is a dotted edge from the Loop.
8. **Derived dependencies**: a Task B depends on a Task A when B reads what A writes: one of B's glob inputs matches a `path` output of A, or one of B's `{id}` inputs is a Document A enriches or that derives from A. Every writer of the read file or Document (owner and co-writers) gives such a dependency.
   - Drawn in the light `derived` style (dotted). Without `--inputs` as a direct edge `A -.-> B`; with `--inputs` through the file or Document node (writer edge, then the dotted input edge).
   - Drawn even when B has an explicit `depends-on` on A, next to the solid edge, never instead of it. Never from a Task to itself.
   - A writer outside the filter is a stub (item 4).
   - **Against Planned Order**: a derived dependency whose reader comes before its writer in Planned Order is styled `against-order` (a warning colour). The lint warning for an input without a matching `depends-on` ([Task model](TICKET-0007-task-model.md)) stays out of scope.
9. **Rendering inputs and outputs**: inputs and outputs are read rendered, as readiness reads them; when rendering fails, the raw frontmatter is used.
10. **Styles**: all styling stands in one block at the end of the graph, one line per style class: `classDef <class> …` for nodes and `linkStyle <positions> …` for edges (the Tool groups the positions of each edge class into one line), so a colour changed by hand is one line. Edge ids of Mermaid 11 (`e1@-->`) are not used, since renderers lag behind.
    - Node classes: one per state (`ready`, `waiting`, `blocked`, `in-progress`, `in-review`, `done`, `cancelled`), `stub`, `set`, `loop`, `file`, `document`, `placeholder`, `shared`. Edge classes: `depends-on`, `owns`, `writes`, `reads`, `derived`, `against-order`, `structural`. Only classes that occur are written.
    - The built-in defaults are overridden per class in the config: `common.graph.styles.<class>: "<Mermaid style>"` (user or Workspace config, environment, `--config`), shared with `at-doc graph`. An unknown class name is exit 2 naming the key.
11. **Mechanism**: the graph model (nodes, edges, classes, subgraphs) and its Mermaid writer, with the `linkStyle` grouping and the styles from the config, live in `common`, so `at-doc graph` reuses them; `at-task` builds the Task graph from its read model.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/051-the-task-graph.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.612000100Z r1 agent:author — imported
