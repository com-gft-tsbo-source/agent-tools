---
id: T-01M7MWR2BA5AAF4ZFV9R4MQZ5K
handle: T-0024
type: task
title: Draw the Document graph with at-doc graph
status: done
revision: 5
created: 2026-11-17T13:57:05.532622900Z
updated: 2026-11-18T15:20:50.527600600Z
author: agent:meta
refs:
  - id: T-01M7MWQPEEKFPXQWQF9ABTQ3SR
    rel: depends-on
group: p2
role: coder
template: work-on-task
review: human
rework: 0
attempts: 0
blockers: []
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/052-the-document-graph.md
  - name: task-graph
    glob: architecture/roadmap/tickets/051-the-task-graph.md
  - name: fields
    glob: architecture/roadmap/tickets/049-filter-expressions.md
  - name: output-fields
    glob: architecture/roadmap/tickets/050-output-fields-and-print-templates.md
  - name: enhancements
    glob: architecture/roadmap/tickets/048-query-output-and-graph-enhancements.md
  - name: references
    glob: architecture/roadmap/tickets/016-extensible-frontmatter-and-references.md
  - name: queries
    glob: architecture/roadmap/tickets/017-document-queries.md
  - name: cli-mapping
    glob: architecture/roadmap/tickets/004-openapi-cli-mapping.md
  - name: phase
    glob: architecture/roadmap/phase-2-specs-and-documents.md
  - name: tools-guide
    glob: tools/CLAUDE.md
  - name: doc-contract
    glob: tools/doc/src/main/resources/openapi.yaml
  - name: graph-model
    glob: tools/common/src/main/java/com/gft/tsbo/agenttools/common/domain/graph/*.java
  - name: task-graph-code
    glob: tools/task/src/main/java/com/gft/tsbo/agenttools/task/usecase/TaskGraph.java
  - name: adr-cli
    id: ADR-0002
    min-status: approved
outputs:
  - path: tools/doc/src/main/resources/openapi.yaml
  - path: tools/doc/src/main/java/com/gft/tsbo/agenttools/doc/usecase/DocumentGraph.java
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/domain/graph/GraphStyles.java
  - path: tools/task/src/main/java/com/gft/tsbo/agenttools/task/usecase/TaskGraph.java
  - path: tools/doc/src/test/java/com/gft/tsbo/agenttools/doc/GraphCliTest.java
  - path: tools/CLAUDE.md
---
Build `at-doc graph`: a Mermaid `flowchart LR` of the Documents in `at-doc`'s store and their refs, selected like `at-doc list`. Every rule is in 'The Document graph' (input decision); where an older ticket differs, it wins. Read it first, together with 'The Task graph' (input task-graph), whose output, `x-cli-fence` and `common.domain.graph` model this command reuses, and phase-2 deliverable 10 (input phase). `at-task graph` (`TaskGraph`, `GraphCliTest`) is the pattern to follow.

## Scope

1. **Contract** (decision item 1, input doc-contract): a `graph` operation tagged `at-doc` with the query parameters `type` (repeatable, `x-cli-values: doc-types`), `filter` (repeatable, `x-cli-values: doc-filter`) and `all`, defined as in `find`/`list`; a `200` response `{mermaid: string}` with `x-cli-text: mermaid` and `x-cli-fence: mermaid`. Not `x-cli-objects`, no `limit`/`offset`, no ref, `covers` or `grep` filters. Not tagged `at-spec`.
2. **Style catalogue in common** (decision item 5): one catalogue of graph classes and their default styles in `common.domain.graph` (`GraphStyles`), holding the classes of `TaskGraph.STYLES` (moved there, defaults unchanged) and the new node classes `draft`, `review`, `approved`, `superseded`, `missing` and edge classes `derives-from`, `implements`, `supersedes`, `reviews`, `rel`. `stub` and the `depends-on` edge keep one default for both graphs. `common.graph.styles.<class>` is checked against the whole catalogue: a class of the other graph is accepted, a name outside the catalogue is exit 2 naming the key. `at-task graph` uses the catalogue; its output does not change.
3. **Document graph in at-doc** (decision items 2 to 4, 6), a use case over the store (`DocumentGraph`), the handler thin:
   - The selection is the one `list` makes for the same `--type`, `--filter` and `--all` (reuse its query, without limits). Every selected Document is a node `<Handle>: <title>`, classed by its status if that is `draft`, `review`, `approved` or `superseded`, in a subgraph per Document Type.
   - One edge per ref of a drawn Document, from it to the target, labelled with the rel; edge class = the rel for the five built-in rels, `rel` for a rel declared by `x-rels`; `supersedes` thick, all others solid.
   - A target not drawn is a stub: labelled with the ref's `id` as stored, class `stub`, in the subgraph of the type its prefix names, never expanded. Refs by Handle and by ID to a store Document resolve to one node; refs to other stores (Tasks, Groups, Sets, Loops, Runs) are not resolved. A target of a type `at-doc` stores that is not in the store also gets class `missing`. Refs from undrawn Documents into the selection are not drawn.

## Tests

Test-first. Unit tests in common for the catalogue: an override of a class only the other graph draws is accepted, an unknown name is exit 2; the existing Mermaid and task graph tests stay green. End to end through CliHarness in a scratch Workspace (new `GraphCliTest` in the doc Tool): ADRs and specs with `depends-on`, `implements` and `derives-from` refs in type subgraphs with status classes; `--type` repeated; `--filter` with a stub for a ref target outside it; a `supersedes` chain, the superseded Document a stub without `--all` and a drawn node with it; a `reviews` ref to a Task (stub in a `task` subgraph, labelled by Handle, once by ID); a ref by Handle and one by ID to the same store Document giving one node; a dangling ref to a missing store Document (`missing`); a Workspace Type Extension rel (class `rel`); an override in the Workspace config of a Task graph class and a Document graph class, both accepted by `at-doc graph` and `at-task graph`, and an unknown class (exit 2); `--format text`, `md` (fenced) and `json`; `--format fields:` refused (exit 2). Check the `--format md` output by eye on the repo's own docs if possible.

## History

- 2026-11-17T13:57:05.511534800Z agent:meta — created
- 2026-11-18T13:31:05.689061600Z agent:meta — updated description, inputs, outputs
- 2026-11-18T14:46:34.791534600Z agent:coder [open → in-progress] — started
- 2026-11-18T14:50:41.815130800Z agent:coder — GraphStyles catalogue in common (TaskGraph.STYLES moved, overrides checked against both graphs' classes); at-doc graph: contract, DocumentGraph (status classes, type subgraphs, rel edges, stubs, missing, rel class for x-rels), Documents.select; GraphCliTest (13 cases), GraphStylesTest; tools/CLAUDE.md; tests green.
- 2026-11-18T14:51:41.199118800Z agent:coder [in-progress → in-review] — finished: at-doc graph draws the Documents and their refs as Mermaid per ticket 052 (DocumentGraph in at-doc, one GraphStyles catalogue in common for both graphs); reviewer: Documents.select is a new package-private hook reusing list's selection, TaskGraph.STYLES moved unchanged into GraphStyles so at-task graph output is identical, Task stubs keep long ID labels on the six old REVIEWs, and the branch p2/doc-graph sits on p2/plan-doc-graph (PR 48 not yet merged).; waiting for review
- 2026-11-18T15:20:50.527600600Z human:tsbo [in-review → done] — approved in REVIEW-0020
