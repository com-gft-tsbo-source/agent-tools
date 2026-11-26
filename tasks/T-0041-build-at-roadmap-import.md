---
id: T-01M841PPWJ11QN251T5SB7V6ME
handle: T-0041
type: task
title: Build the roadmap import-batch operation
status: done
revision: 6
created: 2026-11-23T11:12:20.387307000Z
updated: 2026-11-26T12:20:02.335918100Z
author: agent:meta
refs:
  - id: T-01M841PMFE9RQQ4ZJK85CRF10F
    rel: depends-on
    handle: T-0040
group: p2b
role: coder
template: work-on-task
review: human
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/099-detailing-the-roadmap-import.md
  - name: p2b
    glob: architecture/roadmap/tickets/076-detailing-p2b.md
  - name: contract
    glob: architecture/roadmap/tickets/059-the-roadmap-contract.md
  - name: store
    glob: architecture/roadmap/tickets/084-detailing-the-roadmap-store.md
  - name: doc-import
    glob: architecture/roadmap/tickets/023-spec-adr-tool-and-document-store.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
outputs:
  - path: tools/roadmap/src/main/resources/openapi.yaml
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/domain/document/RelativeLinks.java
  - path: tools/CLAUDE.md
rework: 0
attempts: 0
blockers: []
---
Add the leaf operation `import-batch` to `at-roadmap`, as [Detailing the roadmap import](architecture/roadmap/tickets/099-detailing-the-roadmap-import.md) items 2 to 4 decide (input `decision`). It is the one way into the roadmap store for Documents that already have a past: `at-wayfinder import` (T-0058) maps wayfinder Markdown and calls it through `context.call`; `at-roadmap` stays the only writer of its store ([Spec, ADR Tool and document store](architecture/roadmap/tickets/023-spec-adr-tool-and-document-store.md) item 10, input `doc-import`).

Scope:

- `openapi.yaml`: `import-batch`, a POST with `x-leaf`, no `x-agent`, tags `[at-roadmap]`; request body `{dry-run, documents: [{key, source, type, handle?, title, status, fields, refs: [{rel, key | id | handle}], body, history: [{at, text}]}]}` (on the CLI `--body`); response `{documents: [{key, handle, renumbered, id, path}]}`; exit 5 `rejected` with `documents: [{key, violations}]`. The startup contract check stays green.
- A use case in `tools/roadmap` (beside `Tickets` and `Maps`): a `map` only `active`, a `ticket` `open`, `resolved`, `out-of-scope` or `withdrawn`, never `claimed`; the Tool fields `gist`, `reason` and `resolved` (default: now) may be set; refs by `key` name a Document of the batch, the rest are resolved as `Writes.otherRefs` does; the `part-of` ref first and only, as `ticket create` orders them. Every Document and History entry carries the current author; the `history` entries are appended in order at their `at`, then `imported` at now, through `common`'s `History.append`.
- Checks, all before anything is written: `RoadmapPolicy`'s lint rules as errors ([The roadmap contract](architecture/roadmap/tickets/059-the-roadmap-contract.md) item 9, input `contract`; [Detailing the roadmap store](architecture/roadmap/tickets/084-detailing-the-roadmap-store.md), input `store`), `TicketKind.driverProblem`, `Blocking`'s cycle check over the batch and the store, the statuses above. A wished `handle` is kept if free and not retired, else `nextHandle` and `renumbered`, as `at-doc import` does (`doc.usecase.Imports.assignHandles`). Then `DocumentStore.check` and `createAll`; `dry-run` stops after the check and still returns the Handles and paths.
- Links: each body is rebased with `RelativeLinks.relocate` from its `source` directory to its new file's, the batch's sources moving with their files. Move `RelativeLinks` and `RelativeLinksTest` from `tools/doc` (`doc.domain`) to `common.domain.document`; `at-doc import` uses it from there, unchanged.
- `tools/CLAUDE.md`, "The Tools so far": `import-batch` in `at-roadmap`'s line, `RelativeLinks` in `common`.

Tests, test-first through `CliHarness` in a scratch Workspace (`RoadmapFixture`), the input from a JSON file the test writes: a Map with dated History and resolved, open and out-of-scope tickets (`gist`, `reason`, `resolved` given and defaulted); `part-of` first; `amends` and `depends-on` refs by key; a wished Handle kept, a gap kept, a taken one renumbered; refused with nothing written: a cycle, a resolved ticket without `gist`, a `claimed` ticket, a non-`active` Map, a driver on a non-errand, an errand without one, a ref to an unknown key; links between the batch's files followed, other relative links rebased; `dry-run` writing nothing; `ticket show` of an imported ticket whose body names its amender adding no computed "Amended by" line; `lint` clean after an import; the `--format md` output; `at-doc import`'s tests green after the move.

## History

- 2026-11-23T11:12:20.367534100Z agent:meta — created
- 2026-11-26T11:45:38.009053900Z r2 agent:meta — updated title, description, inputs, outputs
- 2026-11-26T11:46:49.939466200Z r3 agent:meta — updated description
- 2026-11-26T11:54:49.674988800Z r4 agent:coder [open → in-progress] — started
- 2026-11-26T11:59:57.739001200Z agent:coder — x-leaf dropped by the human's decision (note in 099). Contract import-batch, use case roadmap.usecase.Imports, RoadmapPolicy.issues and Blocking.cycles opened for unstored Documents, RelativeLinks moved to common; ImportCliTest (22 tests) green.
- 2026-11-26T12:04:43.474308600Z r5 agent:coder [in-progress → in-review] — finished: import-batch writes mapped Maps and tickets all or none (roadmap.usecase.Imports, without x-leaf by the human's decision noted in 099), RelativeLinks moved to common; reviewers should also look at RoadmapPolicy.issues and Blocking.cycles, opened for unstored Documents, and ImportCliTest.; waiting for review
- 2026-11-26T12:20:02.335918100Z r6 human:tsbo [in-review → done] — approved in REVIEW-0052
