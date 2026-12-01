---
id: TICKET-01M8RA72CHQFJKRGEGMZR7QY67
handle: TICKET-0114
type: ticket
title: Detailing the scratch import
status: resolved
revision: 3
created: 2026-12-01T08:05:53.706160000Z
updated: 2026-12-01T08:06:00.133281200Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYG0QDQJVQ94A5X21FE
    rel: depends-on
    handle: TICKET-0099
  - id: TICKET-01M8EGSPYG4RC7C6PGC6EXCSB7
    rel: depends-on
    handle: TICKET-0100
  - id: TICKET-01M8EGSPYG0QDQJVQ94A5X21FE
    rel: amends
    handle: TICKET-0099
kind: grilling
gist: 'T-0059: `--dialect scratch` reads `.scratch/<effort>/map.md` and `issues/NN-slug.md`
  behind a `Dialect` seam that `frontmatter` moves onto too; the map follows `frontmatter`''s
  rules, titled by its H1 or `--title`; `Type:`, `Status:` and `Blocked by:` are read
  above the first `## `, the H1 is the title, `NN` the Handle; `resolved` resolves,
  `wontfix` is out-of-scope with its `## Out of scope` line as `reason`, absent, `claimed`
  and the triage roles stay open; `## Answer` becomes `## Resolution`, `## Comments`
  stays.'
resolved: 2026-12-01T08:06:00.131761700Z
---
# Detailing the scratch import

## Question

T-0059 adds `--dialect scratch` to `at-wayfinder import`, reading upstream wayfinder's local tracker as [Detailing the roadmap import](TICKET-0099-detailing-the-roadmap-import.md) items 1 and 13 decide, its mapping left to this Detail pass. Upstream's format (`setup-matt-pocock-skills/issue-tracker-local.md` and `wayfinder/SKILL.md` of v1.3.2) is loose: `.scratch/<effort>/map.md` without frontmatter, H1, labels or status; `issues/NN-slug.md` with `Type:`, `Status:` and `Blocked by:` lines "near the top", no defined title line, `Status:` naming only `claimed` and `resolved` (plus the triage roles `needs-triage`, `needs-info`, `ready-for-agent`, `ready-for-human`, `wontfix`), the answer under `## Answer`, conversation under `## Comments`; an out-of-scope ticket is closed with a line in the map's `## Out of scope`. In the code, `--dialect` is a contract enum the handler never reads, `ImportChart` is hard-wired to `frontmatter`, and a test asserts that `scratch` exits 2. Open: the source layout, the map's title, which `frontmatter` rules carry over, how the header lines, title, Handles, statuses, `## Answer`, `## Comments`, `Type:` and `Blocked by:` map, the code structure, the fixture, the tests, the History texts and the Task's inputs and outputs.

## Resolution

Grilled with the human on 2026-12-01. Details and amends [Detailing the roadmap import](TICKET-0099-detailing-the-roadmap-import.md) items 1 and 13 (the `scratch` mapping left to T-0059's Detail pass). Everything [Detailing at-wayfinder import](TICKET-0100-detailing-at-wayfinder-import.md) decides for `frontmatter` and does not name its format holds for `scratch` too. No change to `at-roadmap`, no new term, no ADR.

1. **Source layout**: `<map-file>` is `.scratch/<effort>/map.md`; its tickets are every `*.md` in `issues/` beside it. Nothing outside the effort directory is read.
2. **The Map's title**: its H1; `--title` overrides it; with neither, a violation asking for `--title`. No title is derived from the directory's slug.
3. **The map's body**: it has no frontmatter, so no labels or status are checked; the Map is always `active`. Everything else follows `frontmatter` unchanged (099 items 7, 9 to 11, 100 items 4 to 6): dated notes above the first heading as History, undated ones into `## Notes`; Decisions so far gives the `gist`s and is dropped, leftovers into `## Notes`; missing sections added empty; links, ADR links and the rebasing of `gist`s as there.
4. **Header lines of a ticket**: `Type:`, `Status:` and `Blocked by:` are read from the lines before the first `## ` heading, as `Key: value` or `**Key:** value`. A key given twice is a violation. The lines are removed from the body; other `Word:` lines stay in it.
5. **Title**: the ticket's H1; a ticket without one is a violation. No title is derived from the slug.
6. **Handles**: the `NN` of `issues/NN-slug.md`, read as a number, gives the wished `TICKET-%04d`; gaps are kept and a taken Handle is renumbered (099 item 8). A file name without `NN-`, or two files with the same number, is a violation.
7. **Status**: `resolved` becomes `resolved`, needing a `## Answer` and a Decisions line (its `gist`). An absent `Status:`, `claimed`, `needs-triage`, `needs-info`, `ready-for-agent` and `ready-for-human` become `open`, unclaimed. `wontfix` becomes `out-of-scope` (item 12). Any other value is a violation, as is `resolved` without `## Answer` and an open status with one.
8. **`## Answer`** is renamed `## Resolution`, as the ticket skeleton has it; the "Amended by" rule (099 item 11) applies to it as to a Resolution in `frontmatter`.
9. **`## Comments`** stays verbatim in the body.
10. **Type**: `Type: research|prototype|grilling|task` becomes `kind`, `task` becoming `errand` with `--driver`, required when there is an errand (exit 2 otherwise, 099 item 6). A missing or unknown `Type:` is a violation.
11. **Blocked by**: `Blocked by: NN, NN`, comma-separated bare numbers compared as numbers; each becomes a `depends-on` ref by key. A number outside the batch, the ticket itself, a number twice, or anything not a number (a link, `#3`) is a violation.
12. **`reason` of a `wontfix` ticket**: its line in the map's `## Out of scope`, shaped like a Decisions line (`- [<title>](issues/NN-slug.md): <gist and why>`); `reason` is the text after `): `, its links rebased as a `gist`'s. The line stays verbatim in `## Out of scope`. A `wontfix` ticket without such a line, two lines for one ticket, or a line linking a ticket that is not `wontfix` is a violation; lines linking no ticket are kept.
13. **History texts**: a ticket's one entry is `imported from <source path>`, followed by `, status: <value>` when its `Status:` was set and neither `resolved` nor `wontfix`. The Map's History is its dated notes, then `imported from <map path>` (100 item 2).
14. **Code**: `ImportChart` gets a seam, a `Dialect` that reads the source directory into a neutral chart (the map, and tickets with title, kind, status, blockers, body, Resolution and History). `frontmatter` is refactored onto it and `scratch` added beside it; everything after the reading (Decisions and `gist`, `amends`, links, ADRs, the two `import-batch` calls, the violations) is shared. The handler reads `--dialect` and picks the `Dialect`.
15. **Fixture**: `tools/wayfinder/src/test/resources/fixtures/scratch/`, invented and naming nothing of this repository, copied into each test's scratch Workspace as `.scratch/<effort>/`, single files overwritten by the existing helper for the violation tests. `map.md`: an H1, a dated and an undated note, the five sections, Decisions lines for 01 and 02, an Out of scope line for 05. `issues/`: 01 resolved grilling with an ADR link and an "Amended by [02]" line under `## Answer`; 02 resolved research with `## Comments`; 03 `Status: claimed` prototype with bold keys and a UTF-8 BOM; 04 without `Status:`, a task with `Blocked by: 3`; 05 `Status: wontfix`; 07 `Status: ready-for-agent`; 06 a gap.
16. **Tests**, through `CliHarness` in a scratch Workspace, in a test class of their own beside `ImportCliTest`: each rule of items 1 to 13, positively and refused with exit 5, `files: [{source, violations}]` and nothing written; `--title` and a missing title; `--dry-run`; the `--format md` tables; `at-roadmap lint` clean afterwards. `ImportCliTest`'s assertion that `--dialect scratch` exits 2 becomes one that an unknown dialect does; its other tests stay green after the refactoring.
17. **Inputs and outputs of T-0059**: inputs add TICKET-0100, this ticket, and upstream's `issue-tracker-local.md` and `wayfinder/SKILL.md` under `upstream/matt-pocock-skills/skills/engineering/`. Outputs: `tools/wayfinder/src/main/resources/openapi.yaml` (`scratch` in the `dialect` enum, its mapping in the description) and `architecture/README.md` (the `at-wayfinder` line saying what `--dialect scratch` does). The fixture is not an output. Role `coder`, `review: human`, after T-0047, unchanged.

## History

- 2026-12-01T08:05:53.643081500Z r1 agent:meta — created
- 2026-12-01T08:05:59.211238800Z r2 agent:meta [open → claimed] — claimed
- 2026-12-01T08:06:00.133281200Z r3 agent:meta [claimed → resolved] — resolved
