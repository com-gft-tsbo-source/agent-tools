---
id: T-01M9TANJ9W8TMFZ3YCRJZJ7AFT
handle: T-0131
type: task
title: 'facts I: format, kind registry and scan'
status: done
revision: 8
created: 2026-12-14T13:07:59.442860200Z
updated: 2026-12-28T22:49:10.649661613Z
author: agent:meta
refs:
  - id: T-01M9TANCZ24ZMF5K59DTE4ZWSQ
    rel: depends-on
    handle: T-0130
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
  - id: ADR-01M7MR02CTZT2258X22REBMZYJ
    rel: input
    handle: ADR-0005
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M8EGSPY19G1NDKP9Y44GX52Y
    rel: input
    handle: TICKET-0004
    via:
      - glob
    pins:
      preflight:
        revision: 1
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
  - id: TICKET-01M9TAEXCDT3X9KXX0P9BZHCDQ
    rel: detailed-by
    handle: TICKET-0156
    pins:
      preflight:
        revision: 4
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
  - name: adr
    glob: docs/adr/ADR-0005-*.md
  - name: cli-mapping
    glob: roadmap/ticket/TICKET-0004-*.md
  - name: scans
    glob: roadmap/ticket/TICKET-0172-*.md
  - name: extractors
    glob: roadmap/ticket/TICKET-0173-*.md
outputs:
  - path: tools/facts/src/main/resources/openapi.yaml
  - path: architecture/README.md
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/domain/document/EvidenceAnchor.java
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v2
---
Deliverable 11 of the phase file (input `phase`): the Tool `facts` (`tools/facts/`), exposed as `at-source-inventory`, with its format, storage and `scan`, as [Source inventory facts](roadmap/ticket/TICKET-0018-source-inventory-facts.md) (input `facts`) items 1 to 6, [prompt-runner and source-inventory in P6](roadmap/ticket/TICKET-0155-prompt-runner-and-source-inventory-in-p6.md) (input `decision`) items 8 and 9, [Scans and build units](roadmap/ticket/TICKET-0172-scans-and-build-units.md) (input `scans`) and [Detailing Extractor declarations and ingest](roadmap/ticket/TICKET-0173-detailing-extractor-declarations-and-ing.md) (input `extractors`) decide, with [ADR 0005](docs/adr/ADR-0005-a-tool-may-expose-several-executables-ea.md) (input `adr`) and [OpenAPI to CLI mapping](roadmap/ticket/TICKET-0004-openapi-to-cli-mapping.md) (input `cli-mapping`).

**The contract.** Executable-tag selection and its startup check exist already (`ContractChecks`, `Contract.operationsOf`; `doc` uses them for three Executables), so nothing is built there. The contract declares only `at-source-inventory`, with the one operation `scan`; `at-facts` is declared in P8, when it ships, and the other operations come with T-0132.

**Format, registry, storage.**

- The fact format: entities and relations with `<kind>:<key>` ids and Evidence Anchor locations. The byte-based hash (`scans` item 3) goes into `common`, where the Document stores use it too; existing hashes of UTF-8 files stay the same.
- The kind registry: the built-in kinds from a declaration in the jar and those in `.agent-tools/extractors/`, checked on every call; `rules` is refused. Every Fact is validated against it before it is written.
- The storage in `<ws>/facts/`: `current`, and `scans/<ULID>/` with `manifest.json`, `entities.jsonl` and `relations.jsonl`. A Scan is written into a temporary directory under `facts/` and renamed, `current` is replaced last, all under a lock; a failure leaves the previous Scan current. Every `scan` writes a new Scan, also when nothing changed; the equal scan hash shows it.

**`scan`** with the built-in Facts `file`, `directory`, `contains`, `build-unit` and `depends-on`:

- The language of a `file` comes from a built-in data file mapping extensions and file names, extended by `facts.languages` in the configuration (`".pc": "Pro*C"`). An unknown one gets no `language`; nothing is guessed from the content; `.h` counts as C.
- The manifest catalogue is a built-in data file, extended by `facts.manifests`, a mapping from a file-name glob to a build system (`"*.vcxproj": msbuild`); the same glob replaces a built-in entry. A unit found through the configuration gets its files, no `depends-on`.
- Manifests are read without a new library: XML with DTDs and external entities off, TOML (`Cargo.toml`, `pyproject.toml`), `go.mod` and the like by a small line-based reader for the tables and keys needed (`[package] name`, `[workspace] members`, `path` dependencies). Maven `${...}` is resolved from the same POM's properties and those of its parents within the Scan only. A manifest that cannot be read still gives its `build-unit`, without edges, and a warning.
- It prints `{scan, roots, files, directories, build-units, relations, languages, warnings}` and the number of symbolic links it did not follow.

**Around it.** `/facts/` goes into this repository's `.gitignore`; README says that committing Facts is a Workspace's own choice, and describes the section `facts` of the configuration. README's `facts` row and the phase file follow the tickets.

**Tests**: end to end through CliHarness on fixtures with Maven units (modules, parent, dependencies, properties) and npm units (workspaces, dependencies); the other build systems, the registry's refusals, exclusions, roots, binary and Latin-1 files, an unreadable manifest and a failure while writing are covered too; in `common` and `doc`, the byte-based hash and an anchor into a Latin-1 file.

## History

- 2026-12-14T13:07:59.390532200Z r1 agent:meta create content — created
- 2026-12-28T21:53:53.628279758Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-28T22:17:41.945825774Z r3 agent:coder refine content {description, outputs, inputs} — refined
- 2026-12-28T22:17:44.625153844Z agent:coder log lifecycle — Preflight round 1 (Q1-Q15, all accepted) and one follow-up: Q2-Q4, Q6-Q8, Q12, Q13 and no hash on a directory decided in TICKET-0172; Q11 in TICKET-0173; Q1 tag selection exists already, Q5 languages, Q9 manifests read without a library, Q10 facts.manifests, Q14 output and atomic write of scan, Q15 facts/ gitignored here: in the Task's description
- 2026-12-28T22:17:50.075184763Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: The Preflight found sixteen gaps and contradictions, settled with the human in TICKET-0172, TICKET-0173 and the Task's description; waiting for approval
- 2026-12-28T22:22:58.295352406Z r5 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-28T22:23:14.344423520Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-28T22:27:05.225718432Z human:brunko log lifecycle — Byte-based Evidence Anchor hash in common (AnchoredContent), used by the Document stores; tests in common and doc
- 2026-12-28T22:42:36.598345635Z agent:coder log lifecycle — Tool facts with at-source-inventory scan: registry, storage, built-in Facts, readers for Maven, npm, Cargo, go.mod, csproj; docs; mvn verify green; the real launcher scanned a copy of this repository (1085 files, 12 build units) in under 2 s, every anchor hash recomputed independently
- 2026-12-28T22:42:42.145113273Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: at-source-inventory scan writes files, directories, build units and their dependencies as a checked, immutable Scan; to review beyond the outputs: choices no input names (a name several units share gives a warning and no depends-on, unreadable source files are left out with a warning, a symbolic link as root is refused, Maven plugins and dependencyManagement give no edge), AnchoredContent in common, used by at-doc's anchors too, and NioTextFiles.move made public; waiting for review
- 2026-12-28T22:49:10.649014461Z r8 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0129
