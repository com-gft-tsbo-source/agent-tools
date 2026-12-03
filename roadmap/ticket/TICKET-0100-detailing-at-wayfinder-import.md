---
id: TICKET-01M8EGSPYG4RC7C6PGC6EXCSB7
handle: TICKET-0100
type: ticket
title: Detailing at-wayfinder import
status: resolved
revision: 2
created: 2026-11-27T12:48:31.696523900Z
updated: 2026-12-03T13:20:53.751978900Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYG0QDQJVQ94A5X21FE
    rel: depends-on
    handle: TICKET-0099
  - id: TICKET-01M8EGSPYG0QDQJVQ94A5X21FE
    rel: details
    handle: TICKET-0099
kind: detail
gist: 'T-0058: an invented fixture in test resources; History `imported from <source>,
  assignee: …`; an open ticket with a Resolution is a violation; `gist` links rebased
  after a `dry-run` call of `import-batch`; ADR links found with `at-doc show`; tickets
  get their H1 and missing Map sections are added empty; the map''s label is `wayfinder:map`;
  `blocked_by` to itself or twice is a violation; outputs the contract, README''s
  Tools table and `tools/CLAUDE.md`.'
resolved: 2026-11-27T12:48:31.627411800Z
tasks:
  - T-0058
  - T-0059
  - T-0063
---
# Detailing at-wayfinder import

## Question

Detailing T-0058, which builds `at-wayfinder import --format frontmatter` as [Detailing the roadmap import](TICKET-0099-detailing-the-roadmap-import.md) items 1 and 5 to 12 decide. What T-0041 built leaves some of it open: `import-batch` rebases links in `body` and History texts but not in `fields`, so a `gist`'s links (pasted verbatim into the Map's generated Decisions so far, where they resolve from `roadmap/map/`) stay as written; `import-batch` turns every `RoadmapPolicy` issue, warnings included, into a violation, so a source map lacking one of the four Map sections is refused; `at-doc resolve` returns no `path`, so the ADR link of item 10 needs another operation; source tickets have no H1. Open as well: the fixture, the History texts, an open ticket with a Resolution, the map's own label, `blocked_by` edge cases, the outputs and the tests.

## Resolution

Grilled with the human on 2026-11-26. Amends [Detailing the roadmap import](TICKET-0099-detailing-the-roadmap-import.md) items 5, 6, 9, 10 and 12. No change to `at-roadmap`, no new term, no ADR.

1. **Fixture**: a directory `tools/wayfinder/src/test/resources/fixtures/frontmatter/` (`map.md`, `tickets/NNN-slug.md`), copied into each test's scratch Workspace; a test helper overwrites or adds single files for the violation tests. It is invented and names nothing of this repository: a map with two dated notes (`> **YYYY-MM-DD** …`, `> **Reopened YYYY-MM-DD** …`) and an undated one above the H1, `## Destination`, `## Notes`, `## Decisions so far` (one line per resolved ticket, an HTML comment, a stray paragraph, a bullet without a ticket link), `## Not yet specified`, `## Out of scope`; tickets 001, 002, 003, 005 and 006 (004 a gap): 001 resolved grilling linking an existing ADR (`../../adr/0001-….md`) and an anchor; 002 resolved research with an `> **Amended by** [001's title](001-….md): …` line; 003 open prototype with an `assignee` and a UTF-8 BOM; 005 open `wayfinder:task` with `blocked_by: [3]`; 006 resolved with a dangling `../../adr/0099-….md` and another dangling link. A `scratch` fixture can sit beside it (T-0059).
2. **History texts**: each ticket's one entry (item 9) is `imported from <source path>`, followed by `, assignee: <assignee>` whenever an `assignee` is set, open or not (item 5). The Map's History is its dated notes, oldest first, then `imported from <map path>`, at the import time. `import-batch` appends its `imported` entry after them.
3. **An `open` ticket with a `## Resolution`** is a violation (beside item 5's `closed` without one).
4. **Links in a `gist`**: `at-wayfinder` calls `import-batch` twice: first with `dry-run`, to learn each Document's new path, then it rebases each `gist` with `common`'s `RelativeLinks` from the source map's directory to the new Map file's, links to the batch's sources following their files, and calls it again to write. Under `--dry-run` only the first call is made. The Handles of both calls agree, since nothing else writes in between.
5. **ADR links** (item 10): `at-wayfinder` looks each distinct `ADR-NNNN` up with `at-doc show` (its `path`, relative to the Workspace root), behind a port `Adrs` with the adapter `AtDocAdrs`; not found is the `warnings` entry. The link is rewritten relative to the source file, so `import-batch` rebases it like any other.
6. **Missing parts are filled in**: each ticket body gets `# <title>` as its H1, as the ticket skeleton has it; a Map section missing from the source is added empty, in the skeleton's order (`## Destination`, `## Notes`, `## Not yet specified`, `## Out of scope`).
7. **The map's frontmatter**: its `labels` must be exactly `[wayfinder:map]`, anything else a violation; `open` becomes `active`, `closed` stays a violation (item 9).
8. **Ids and `blocked_by`**: an `id` is read as a number (`099` and `99` alike), and a file name's `NNN` is compared as a number. Each `blocked_by` id becomes a `depends-on` ref by key to that ticket of the batch; a ticket naming itself, or one id twice, is a violation, besides an id outside the batch (item 12).
9. **Outputs of T-0058**: `tools/wayfinder/src/main/resources/openapi.yaml`, `architecture/README.md` (the Tools table) and `tools/CLAUDE.md` ("The Tools so far"). The fixture is not an output.
10. **Tests**, through `CliHarness` in a scratch Workspace on the fixture, ADR-0001 created with `at-doc create`; `wayfinder` takes `roadmap`, `doc`, `task` and `prompt-runner` as test dependencies, real, no stand-ins: the Map `active` with its H1 and with `--title`; dated notes as History at the start of their day, oldest first; the undated note, the stray paragraph and the unlinked bullet in `## Notes`, the comment dropped; the four Map sections; statuses with `gist`; `kind` from the labels and `--driver` on the errand; `TICKET-0001` … `TICKET-0006` with the gap kept and `MAP-0001`; `depends-on` 005 → 003 and `amends` 002 → 001; links between tickets followed, the anchor kept, the ADR link to `docs/adr/ADR-0001-….md`, the missing ADR kept and under `warnings`, the other dangling link kept, gist links resolving from the Map; the History texts with the assignee; the BOM tolerated; `at-roadmap lint` clean afterwards; `at-roadmap show` of the Map listing Decisions so far; `ticket show` of 001 adding no duplicate "Amended by" line; a taken Handle renumbered and reported; `--dry-run` writing nothing with the same response; refused with exit 5, `files: [{source, violations}]` and nothing written: `closed` without a Resolution, `open` with one, an unknown label, a missing `id`, `title` or `status`, `blocked_by` outside the batch or to itself, a file name's `NNN` contradicting the `id`, a resolved ticket without a Decisions line, a `closed` map, a cycle reported by `import-batch`; exit 2 for an errand without `--driver` and for a missing or unknown `--format`; the `--format md` tables; the startup contract check.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/100-detailing-at-wayfinder-import.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.627411800Z r1 agent:author — imported
- 2026-12-03T13:20:53.743869400Z r2 agent:meta ticket update content {kind, ref, tasks} — updated
