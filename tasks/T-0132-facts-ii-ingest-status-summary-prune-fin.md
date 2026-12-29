---
id: T-01M9TANRHF1T1TFPBPGC3F71RQ
handle: T-0132
type: task
title: 'facts II: ingest, status, summary, prune, find, kinds'
status: done
revision: 8
created: 2026-12-14T13:08:05.826649600Z
updated: 2026-12-29T08:06:44.578866600Z
author: agent:meta
refs:
  - id: T-01M9TANJ9W8TMFZ3YCRJZJ7AFT
    rel: depends-on
    handle: T-0131
  - id: TICKET-01M9TAEXCDT3X9KXX0P9BZHCDQ
    rel: input
    handle: TICKET-0156
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01M9TAEJ4Y18639PGVR2MB9BGK
    rel: input
    handle: TICKET-0155
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPY4EBBYKDJ75WG53DEG
    rel: input
    handle: TICKET-0018
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M8EGSPY1J6CBXDHV5HQZHCXN
    rel: input
    handle: TICKET-0012
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M8EGSPY49VVH9Q5KEFKVMPXJ
    rel: input
    handle: TICKET-0017
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M8EGSPYCA78SWKQ8HQY8DPT5
    rel: input
    handle: TICKET-0049
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M8EGSPYCATPG8AR32SW15YWV
    rel: input
    handle: TICKET-0050
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M8EGSPY7FJ1C7VRJSTBTTE15
    rel: input
    handle: TICKET-0027
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01MAZ8VAAF34TSE3HJADSQMFP7
    rel: input
    handle: TICKET-0171
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MAZBND11MVRMCXK08FZ0WGM6
    rel: input
    handle: TICKET-0172
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MAZBNH2FN6M2K2343HW1RR2S
    rel: input
    handle: TICKET-0173
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MAZEGEF2PCZXJBRE2G3PY6X6
    rel: input
    handle: TICKET-0174
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M9TAEXCDT3X9KXX0P9BZHCDQ
    rel: detailed-by
    handle: TICKET-0156
    pins:
      preflight:
        revision: 4
  - id: TICKET-01MAZ8VAAF34TSE3HJADSQMFP7
    rel: detailed-by
    handle: TICKET-0171
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MAZBNH2FN6M2K2343HW1RR2S
    rel: detailed-by
    handle: TICKET-0173
    pins:
      preflight:
        revision: 3
group: p6
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-6-the-new-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0156-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0155-*.md
  - name: facts
    glob: roadmap/ticket/TICKET-0018-*.md
  - name: sets
    glob: roadmap/ticket/TICKET-0012-*.md
  - name: queries
    glob: roadmap/ticket/TICKET-0017-*.md
  - name: filters
    glob: roadmap/ticket/TICKET-0049-*.md
  - name: formats
    glob: roadmap/ticket/TICKET-0050-*.md
  - name: limits
    glob: roadmap/ticket/TICKET-0027-*.md
  - name: workspace
    glob: roadmap/ticket/TICKET-0171-*.md
  - name: scans
    glob: roadmap/ticket/TICKET-0172-*.md
  - name: extractors
    glob: roadmap/ticket/TICKET-0173-*.md
  - name: find-ingest
    glob: roadmap/ticket/TICKET-0174-*.md
outputs:
  - path: tools/facts/src/main/resources/openapi.yaml
  - path: tools/workspace/src/main/resources/openapi.yaml
  - path: architecture/README.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v2
---
Deliverable 12 of the phase file (input `phase`): the remaining operations of `at-source-inventory`, on the storage, kind registry and Extractor declarations of T-0131, as [Source inventory facts](roadmap/ticket/TICKET-0018-source-inventory-facts.md) (input `facts`) items 1, 5, 7 and 8, [prompt-runner and source-inventory in P6](roadmap/ticket/TICKET-0155-prompt-runner-and-source-inventory-in-p6.md) (input `decision`) items 8 and 10, [Scans and build units](roadmap/ticket/TICKET-0172-scans-and-build-units.md) (input `scans`) item 7, [Detailing Extractor declarations and ingest](roadmap/ticket/TICKET-0173-detailing-extractor-declarations-and-ing.md) (input `extractors`) and [Finding and ingesting Facts](roadmap/ticket/TICKET-0174-finding-and-ingesting-facts.md) (input `find-ingest`) decide. The operations carry only the tag `at-source-inventory`; `at-facts` is declared in P8.

- **`ingest`** (`find-ingest` items 3 to 7): an Extractor's JSONL, from a file or stdin, validated and written with the Facts of the current Scan as a new one with `based-on`, all or none; the Tool stays the single writer.
- **`status`**: the files on disk against the current Scan's manifest, with the roots and exclusions of that manifest, so drift means changed sources, not a changed configuration. Every file is hashed again. `{scan, created, drift, unchanged: n, changed: [...], added: [...], removed: [...], warnings}`, exit 0 also with drift; a root that is gone counts as its files removed.
- **`summary`**: `scan`, `created`, `roots`, the totals (files, directories, size, lines, binary files), `languages` (files, lines and size each, largest first, the unknown ones as one row), `build-units` (name, build system, path, version, number of files, units it depends on) and the ingested Extractors with their numbers of Facts.
- **`prune --keep <n>`**: `n` is required and at least 1; it keeps the newest `n` Scans, never deletes the current one, and lists what it removed.
- **`find`** (`find-ingest` items 1 and 2) and **`kinds`**, both Agent Commands. `kinds` gives per kind its name, type, Extractor, description, attributes with their types, and `from`/`to`. `find --format jsonl` feeds a Set's `command` generator as [Sets and iteration](roadmap/ticket/TICKET-0012-sets-and-iteration.md) and [Document queries](roadmap/ticket/TICKET-0017-document-queries.md) (inputs `sets`, `queries`) do for Documents. The filter follows [Filter Expressions](roadmap/ticket/TICKET-0049-filter-expressions.md) (input `filters`), the formats [Output fields and Print Templates](roadmap/ticket/TICKET-0050-output-fields-and-print-templates.md) (input `formats`), `--limit` and `--offset` [Limiting list output](roadmap/ticket/TICKET-0027-limiting-list-output.md) (input `limits`).
- **Without a Scan**: `find`, `summary` and `ingest` exit 3 and name `scan` as the remedy; `status` exits 0 with `scan: null`; `prune` removes nothing; `kinds` needs none.
- **`at-workspace status`** ([Detailing at-workspace](roadmap/ticket/TICKET-0171-detailing-at-workspace.md), input `workspace`, item 2): a field `facts` with `{scan, created, drift, changed, added, removed}`, the last three as counts, from `at-source-inventory status` called in-process; `null` without a Scan, `problem` when the call fails, as for `next`. That it takes longer on large sources is accepted. With its contract, README row and test.
- **Docs**: README's `facts` row lists the operations; the phase file, `tools/CLAUDE.md` and `CONTEXT.md` follow where the tickets change them.

**Tests**: end to end through CliHarness on a fixture with Maven and npm units, every refusal of `ingest` included. The Set generated from `find` is tested in `tools/facts`, with `task` and the modules it needs as test dependencies: the Set's script starts the real launcher class in a second JVM on the test class path, up to the Loop's Instance Tasks.

## History

- 2026-12-14T13:08:05.777498200Z r1 agent:meta create content — created
- 2026-12-28T23:00:08.963982072Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-28T23:07:05.331149229Z r3 agent:coder refine content {description, inputs, outputs} — refined
- 2026-12-28T23:07:08.613966138Z agent:coder log lifecycle — Preflight round 1 (Q1-Q12, all accepted): Q1, Q2, Q5-Q9 (find, ingest) decided in TICKET-0174; Q3 no Scan yet, Q4 status, Q10 summary, kinds and prune, Q11 Scan drift in at-workspace status, Q12 the Set test: in the Task's description
- 2026-12-28T23:07:14.942931399Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: The Preflight found twelve gaps and contradictions, settled with the human in TICKET-0174 and the Task's description; six decided tickets and an output were missing; waiting for approval
- 2026-12-28T23:10:34.010000094Z r5 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-28T23:10:56.401032477Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-28T23:21:32.721512299Z agent:coder log lifecycle — ingest, status, summary, prune, find and kinds in facts, the drift in at-workspace status, docs and end-to-end tests written; facts and workspace tests green
- 2026-12-28T23:32:05.277608341Z agent:coder log lifecycle — mvn verify green over all modules, facts and workspace again after a last wording fix; the real launchers scanned this repository's sources (537 files), ingested 876 Facts and answered in about 1.2 s each
- 2026-12-28T23:32:11.512180465Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: at-source-inventory ingests, compares, summarises, prunes and finds Facts, and at-workspace status shows the drift; to review beyond the outputs: choices no input names (ingest lists at most 100 violations and names line-level ones before checking the whole Scan, summary's depends-on names manifests by path, find leaves out entities whose kind is no longer declared, the reserved kind chunk now allows no attributes, relations are also ordered by location, an unreadable file is a warning and no drift), and ScanManifest split from Scan; waiting for review
- 2026-12-29T08:06:44.578180875Z r8 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0130
