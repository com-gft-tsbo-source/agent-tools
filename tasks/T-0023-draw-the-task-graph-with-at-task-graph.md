---
id: T-01M7MWR1AEJ2NP9PHBE6BM18TS
handle: T-0023
type: task
title: Draw the Task graph with at-task graph
status: done
revision: 5
created: 2026-11-17T13:57:04.482917000Z
updated: 2026-11-18T12:04:54.499761300Z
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
    glob: architecture/roadmap/tickets/051-the-task-graph.md
  - name: fields
    glob: architecture/roadmap/tickets/049-filter-expressions.md
  - name: output-fields
    glob: architecture/roadmap/tickets/050-output-fields-and-print-templates.md
  - name: enhancements
    glob: architecture/roadmap/tickets/048-query-output-and-graph-enhancements.md
  - name: outputs
    glob: architecture/roadmap/tickets/041-outputs-as-a-contract.md
  - name: task-model
    glob: architecture/roadmap/tickets/007-task-model.md
  - name: sets
    glob: architecture/roadmap/tickets/012-sets-and-iteration.md
  - name: raw-text
    glob: architecture/roadmap/tickets/021-raw-text-output.md
  - name: cli-mapping
    glob: architecture/roadmap/tickets/004-openapi-cli-mapping.md
  - name: cli-conventions
    glob: architecture/roadmap/tickets/005-cli-conventions.md
  - name: phase
    glob: architecture/roadmap/phase-2-specs-and-documents.md
  - name: tools-guide
    glob: tools/CLAUDE.md
  - name: task-contract
    glob: tools/task/src/main/resources/openapi.yaml
  - name: adr-cli
    id: ADR-0002
    min-status: approved
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
  - path: tools/task/src/main/java/com/gft/tsbo/agenttools/task/usecase/TaskGraph.java
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/domain/graph/Graph.java
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/domain/graph/Mermaid.java
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/adapter/cli/Cli.java
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/domain/contract/ContractChecks.java
  - path: tools/task/src/test/java/com/gft/tsbo/agenttools/task/GraphCliTest.java
  - path: tools/CLAUDE.md
---
Build `at-task graph`: a Mermaid `flowchart LR` of the Tasks, Sets and Loops, their dependencies, inputs and outputs, selected by a Filter Expression. Every rule is in 'The Task graph' (input decision); where an older ticket differs, it wins. Read it first, together with phase-2 deliverable 10 (input phase), 'Filter Expressions' (input fields), whose `--filter` and `common.domain.filter` the command reuses as `at-task list` does, and 'Outputs as a contract' (input outputs) and 'Sets and iteration' (input sets) for the shapes of inputs and outputs.

## Scope

1. **Contract and output** (decision items 1, 2): a `graph` operation in the task contract with a repeatable `filter` query parameter (`x-cli-values: task-filter`, as `list`), the booleans `inputs` and `outputs`, a `200` response `{mermaid: string}` with `x-cli-text: mermaid`, and the new generic extension `x-cli-fence: mermaid`. Not `x-cli-objects`, no `limit`/`offset`.
2. **`x-cli-fence` in common**: the contract model reads it; the startup contract checks reject it on an operation without `x-cli-text`; with `--format md`, `Cli` wraps the raw `x-cli-text` output in a fenced block of that language; `--format text` stays bare and JSON unchanged. Document it in tools/CLAUDE.md next to `x-cli-text`.
3. **Graph model in common** (decision items 10, 11): a small model (nodes with id, label, shape and class; edges with kind, style class and optional label; subgraphs) and its Mermaid writer, both codebase-agnostic so `at-doc graph` (T-0024) reuses them. The writer escapes labels, writes every style once at the end as one `classDef` line per node class and one `linkStyle <positions>` line per edge class (positions grouped), and only for classes that occur. Built-in default styles per class; `common.graph.styles.<class>` from the layered config overrides them; an unknown class is exit 2 naming the key.
4. **Task graph in at-task** (decision items 3 to 9), a use case over the read model, the handler thin:
   - Work nodes for the selected entries, labelled `<Handle>: <title>`, styled by derived `state`, own shapes for Sets and Loops, one subgraph per Group key.
   - Stub nodes (Handle only, class `stub`) for entries outside the filter that an edge needs: `depends-on` targets, writers of what a drawn Task reads, owners of drawn outputs.
   - Edges: `depends-on` solid; `for-each`, `generates`, `updates` and an Instance Task's `derives-from` its Loop as labelled `structural` edges.
   - `--outputs`: file nodes per `path`, Document nodes per `id` (`<Handle>: <title>` through the `Documents` port), `{type, kind?}` outputs as the Documents deriving from the Task or a `placeholder` node. The owner (first writer in Planned Order over the whole Task List) gets a thick `owns` edge, co-writers a solid `writes` edge labelled with their position (2, 3, ...); an output with several writers is `shared`.
   - `--inputs`: dotted `reads` edges from Document nodes (`{id}`), from glob nodes (`{glob}`, connected to every drawn `path` output they match, without walking the file system) and from the Loop (`{from: L-...}`).
   - Derived dependencies: every writer of a file or Document a Task reads (glob match on a `path` output, an `{id}` input of a Document the writer enriches or that derives from it) gives a dotted `derived` edge to the reader, direct without `--inputs`, through the node with `--inputs`; drawn next to an explicit `depends-on`, never to the Task itself; `against-order` when the reader comes before the writer in Planned Order. No lint change.
   - Inputs and outputs are read rendered as `Readiness` reads them, falling back to the raw frontmatter on a `RenderException`.

## Tests

Test-first. Unit tests in common for the Mermaid writer (label escaping, subgraphs, edge styles, `linkStyle` position grouping, only occurring classes, config overrides, unknown class exit 2) and the `x-cli-fence` contract check. End to end through CliHarness in a scratch Workspace: the whole graph without a filter; `--filter` with stubs for a `depends-on` target outside it; Group subgraphs; a Set and a Loop with its Instances; `--outputs` with an owner and two numbered co-writers on one `path` (class `shared`), an `enrich` target and a `{type}` output before and after its Document exists; `--inputs` with a glob matching a drawn output, an `{id}` input and a `from` input; a derived dependency without `--inputs` (direct) and with it (through the node), next to an explicit `depends-on`, and one against Planned Order; a style override from the Workspace config and an unknown class (exit 2); `--format text`, `md` (fenced) and `json`; `--format fields:` refused (exit 2). Check the `--format md` output by eye in a renderer if possible.

## History

- 2026-11-17T13:57:04.459317200Z agent:meta — created
- 2026-11-18T10:38:11.786345500Z agent:meta — updated description, inputs, outputs
- 2026-11-18T10:46:26.502944500Z agent:coder [open → in-progress] — started
- 2026-11-18T10:51:09.297439200Z agent:coder — common: x-cli-fence (Operation, LoadContract, ContractChecks, Cli fences x-cli-text in md); domain.graph.Graph and Mermaid (subgraphs, shapes, one style line per class, linkStyle positions, common.graph.styles overrides, unknown class exit 2); tests green.
- 2026-11-18T10:57:48.554308800Z agent:coder — at-task graph: contract (x-cli-text/x-cli-fence mermaid, --filter, --inputs, --outputs), usecase.TaskGraph (work nodes by state in Group subgraphs, stubs, depends-on and structural edges, owners and numbered co-writers, glob/id/from inputs, derived and against-order dependencies, rendered inputs/outputs with raw fallback), TaskList.graph with Mermaid.styles; GraphCliTest (12 cases); tools/CLAUDE.md; mvn verify green; md output checked on the repo's Task List.
- 2026-11-18T10:57:51.171129800Z agent:coder [in-progress → in-review] — finished: at-task graph draws the Task graph as Mermaid per ticket 051 (x-cli-fence in common, Graph and Mermaid in common.domain.graph, TaskGraph in at-task); reviewer: ReadModel.derived and filter are now package-private, a drawn output always pulls in its owner (as a stub if unselected), structural edges point in the rel's direction (Loop for-each Set, Instance derives-from Loop) while depends-on points from dependency to dependent, hyphenated classes are written as in_progress etc. in Mermaid, and on the repo's own list done Tasks reading tools/CLAUDE.md by glob show many against-order edges.; waiting for review
- 2026-11-18T12:04:54.499761300Z human:tsbo [in-review → done] — approved in REVIEW-0019
