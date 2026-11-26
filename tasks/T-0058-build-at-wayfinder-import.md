---
id: T-01M8BTSX7V6PJ193GTDTFCJTTJ
handle: T-0058
type: task
title: Build at-wayfinder import
status: done
revision: 9
created: 2026-11-26T11:45:40.620615600Z
updated: 2026-11-26T13:01:08.348777500Z
author: agent:meta
refs:
  - id: T-01M841PPWJ11QN251T5SB7V6ME
    rel: depends-on
    handle: T-0041
group: p2b
role: coder
template: work-on-task
review: human
inputs:
  - name: detail
    glob: architecture/roadmap/tickets/100-detailing-at-wayfinder-import.md
  - name: decision
    glob: architecture/roadmap/tickets/099-detailing-the-roadmap-import.md
  - name: p2b
    glob: architecture/roadmap/tickets/076-detailing-p2b.md
  - name: contract
    glob: architecture/roadmap/tickets/059-the-roadmap-contract.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
outputs:
  - path: tools/wayfinder/src/main/resources/openapi.yaml
  - path: architecture/README.md
  - path: tools/CLAUDE.md
rework: 0
attempts: 0
blockers:
  - id: B1
    question: '099 item 1 names the flag ''--format frontmatter|scratch'', but --format
      is the reserved global output flag (json|md|text): the contract check refuses
      a parameter ''format'' (exit 1 for every command of every Tool on the class
      path). Which name should the source format''s flag take? Recommended: --dialect
      frontmatter|scratch (alternatives: --from, --source-format, --flavour).'
    raised-by: agent:coder
    raised: 2026-11-26T12:49:03.269136700Z
    answer: Use --dialect frontmatter|scratch.
    resolved-by: human:tsbo
    resolved: 2026-11-26T12:59:15.728669400Z
order: 41.5
---
Add the Tool `wayfinder` (module `tools/wayfinder`, Executable `at-wayfinder`) with one operation `import`, reading the `frontmatter` format of wayfinder Markdown, as [Detailing the roadmap import](architecture/roadmap/tickets/099-detailing-the-roadmap-import.md) items 1 and 5 to 12 decide (input `decision`) and [Detailing at-wayfinder import](architecture/roadmap/tickets/100-detailing-at-wayfinder-import.md) details (input `detail`). It writes through `at-roadmap import-batch` (built by T-0041, `tools/roadmap/src/main/resources/openapi.yaml`, use case `roadmap.usecase.Imports`) via `context.call`; `at-roadmap` stays the only writer of its store.

Scope:

- Contract `openapi.yaml`: `at-wayfinder import <map-file> --format frontmatter --driver agent|human [--title <text>] [--dry-run]`; `--format` required, only `frontmatter` accepted for now (anything else exit 2); no `x-agent`. Response `{source, map: {handle, path}, tickets: [{source, handle, renumbered, kind, status, path}], warnings: [{source, link}]}`, rendered as tables by `--format md`; exit 5 `rejected` with `files: [{source, violations}]`.
- Parsing: the map file and the `tickets/` directory beside it, frontmatter through `common`'s `DocumentCodec` (a UTF-8 BOM tolerated). A ticket's `id` is read as a number (`099` and `99` alike); a file name whose `NNN` differs is a violation. The map's `labels` must be `[wayfinder:map]`, its `status` `open` (to `active`).
- Mapping (099 items 5 to 9, 100 items 2, 3, 6 to 8): `closed` with a `## Resolution` to `resolved`, `closed` without one and `open` with one are violations; the label to `kind` (`task` to `errand`, `--driver` required when an errand exists, else exit 2); `gist` from the map's Decisions so far, whose comments and blank lines are dropped and whose other paragraphs and unlinked bullets go to the end of `## Notes`; each ticket's History `imported from <source path>`, plus `, assignee: <assignee>` when one is set; the Map's History its dated notes at the start of their day in UTC, oldest first, then `imported from <map path>`; undated notes to `## Notes`; each ticket body gets `# <title>` as its H1; a missing Map section is added empty in the skeleton's order; `blocked_by` to `depends-on` refs by key, an id outside the batch, the ticket itself or an id twice a violation; Handles `TICKET-%04d` of the `id`, the Map the next free `MAP-`.
- Links (099 items 10 and 11, 100 items 4 and 5): `source` of each Document is its path relative to the working directory, so `import-batch` rebases bodies and History and makes links between the batch's files follow them. A dangling link into a directory `adr` with a file `NNNN-…` or `ADR-NNNN-…` is pointed at the `path` that `at-doc show ADR-NNNN` returns, behind a port `Adrs` with the adapter `AtDocAdrs`; not found keeps the link and lists it under `warnings`. `gist` links: call `import-batch` first with `dry-run` to learn the new paths, rebase each `gist` with `common`'s `RelativeLinks` from the source map's directory to the new Map file's, then call it again to write; `--dry-run` makes only the first call. A blockquote line at the top of a Resolution starting with `Amended by` (bold allowed) gives an `amends` ref to each ticket of the batch linked before its first `:`; the line stays verbatim.
- Validation is atomic: every violation of the files and those `import-batch` reports (mapped back from its `key` to the source) together, exit 5, nothing written.
- Add the Tool as tools/CLAUDE.md describes (module, root POM `<modules>` and `dependencyManagement`, `assembly/pom.xml`, ServiceLoader, the launcher generated from the contract); main dependency `common` only, test dependencies `common`'s test-jar, `roadmap`, `doc`, `task` and `prompt-runner`, real, no stand-ins. A row in README's Tools table (`architecture/README.md`) and a line in tools/CLAUDE.md, 'The Tools so far'.

Generic and codebase-agnostic: the contract describes the format, not this repository. Never run it on this repository's Roadmap (T-0047 migrates that).

Tests, test-first through `CliHarness` in a scratch Workspace, on an invented fixture in `tools/wayfinder/src/test/resources/fixtures/frontmatter/` (`map.md`, `tickets/NNN-slug.md`), copied into the Workspace, with a helper overwriting or adding single files for the violation tests; ADR-0001 created with `at-doc create`. The fixture (100 item 1): a map with two dated notes (`> **YYYY-MM-DD** …`, `> **Reopened YYYY-MM-DD** …`) and an undated one above the H1, the four sections and Decisions so far (one line per resolved ticket, an HTML comment, a stray paragraph, a bullet without a ticket link); tickets 001 resolved grilling linking `../../adr/0001-….md` and an anchor, 002 resolved research with `> **Amended by** [001's title](001-….md): …`, 003 open prototype with an `assignee` and a BOM, 005 open `wayfinder:task` with `blocked_by: [3]`, 006 resolved with a dangling `../../adr/0099-….md` and another dangling link; 004 a gap.

The tests (100 item 10): the Map `active` with its H1 and with `--title`; dated notes as History, oldest first; the undated note, the stray paragraph and the unlinked bullet in `## Notes`, the comment dropped; the four Map sections; statuses with `gist`; `kind` and `--driver`; `TICKET-0001` … `TICKET-0006` with the gap kept and `MAP-0001`; `depends-on` 005 to 003, `amends` 002 to 001; links between tickets followed, the anchor kept, the ADR link to ADR-0001's file, the missing ADR kept and under `warnings`, the other dangling link kept, gist links resolving from the Map; the History texts with the assignee; the BOM tolerated; `at-roadmap lint` clean afterwards; `at-roadmap show` of the Map listing Decisions so far; `ticket show` of 001 adding no duplicate 'Amended by' line; a taken Handle renumbered and reported; `--dry-run` writing nothing with the same response; refused with exit 5, `files: [{source, violations}]` and nothing written: `closed` without a Resolution, `open` with one, an unknown label, a missing `id`, `title` or `status`, `blocked_by` outside the batch or to itself, a file name's `NNN` contradicting the `id`, a resolved ticket without a Decisions line, a `closed` map, a cycle reported by `import-batch`; exit 2 for an errand without `--driver` and for a missing or unknown `--format`; the `--format md` tables; the startup contract check.

## History

- 2026-11-26T11:45:40.601476700Z r1 agent:meta — created
- 2026-11-26T11:46:06.991805200Z r2 agent:meta — moved after T-0041
- 2026-11-26T12:30:27.658021700Z r3 agent:meta — updated inputs, outputs, description
- 2026-11-26T12:38:36.774739900Z r4 agent:coder [open → in-progress] — started
- 2026-11-26T12:49:01.517421300Z agent:coder — Module tools/wayfinder with contract, use case ImportChart, ports Roadmap/Adrs with adapters AtRoadmapImports/AtDocAdrs, domain MapBody/Decisions/TicketBody; RelativeLinks.rewrite added to common; fixture and ImportCliTest (28 tests) written. The contract check refuses the query parameter 'format': it maps to the reserved global flag --format.
- 2026-11-26T12:49:03.269136700Z r5 agent:coder [in-progress → open] — blocker raised: 099 item 1 names the flag '--format frontmatter|scratch', but --format is the reserved global output flag (json|md|text): the contract check refuses a parameter 'format' (exit 1 for every command of every Tool on the class path). Which name should the source format's flag take? Recommended: --dialect frontmatter|scratch (alternatives: --from, --source-format, --flavour).
- 2026-11-26T12:59:15.728669400Z r6 human:tsbo — blocker B1 resolved: Use --dialect frontmatter|scratch.
- 2026-11-26T12:59:25.575478900Z r7 agent:coder [open → in-progress] — started
- 2026-11-26T12:59:27.113990800Z agent:coder — Flag renamed to --dialect as the human decided (noted in 099, phase file updated). Fixed two test assertions and ordered the map view; ImportCliTest 28/28 green. README Tools table row and tools/CLAUDE.md line added. mvn verify green, launcher at-wayfinder generated.
- 2026-11-26T12:59:29.701323800Z r8 agent:coder [in-progress → in-review] — finished: at-wayfinder import --dialect frontmatter maps a wayfinder chart and writes it through at-roadmap import-batch all or none (dry-run call, gists rebased, second call), ADR links via at-doc show; reviewers should also look at common's new RelativeLinks.rewrite, the --dialect note in 099, two choices the tickets left open (an open ticket with a Decisions line is refused; import-batch violations are dropped for files with their own), and the fixture's Amended-by line sitting in 001 so that 002 amends 001 as the test list expects.; waiting for review
- 2026-11-26T13:01:08.348777500Z r9 human:tsbo [in-review → done] — approved in REVIEW-0053
