---
id: TICKET-01M8EGSPYG0QDQJVQ94A5X21FE
handle: TICKET-0099
type: ticket
title: Detailing the roadmap import
status: resolved
revision: 1
created: 2026-11-27T12:48:31.696523900Z
updated: 2026-11-27T12:48:31.696523900Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY6C5RK4WT7VBPG1XJY
    rel: depends-on
    handle: TICKET-0023
  - id: TICKET-01M8EGSPYFX2SFR0KW57AH75GE
    rel: depends-on
    handle: TICKET-0059
  - id: TICKET-01M8EGSPYGSQTGTDSNGR2RF2E3
    rel: depends-on
    handle: TICKET-0076
  - id: TICKET-01M8EGSPYGVX95VFV2PJJF58TP
    rel: depends-on
    handle: TICKET-0084
  - id: TICKET-01M8EGSPYGG9Q2JWZ5DNSGRH8K
    rel: depends-on
    handle: TICKET-0098
  - id: TICKET-01M8EGSPYGSQTGTDSNGR2RF2E3
    rel: amends
    handle: TICKET-0076
kind: grilling
gist: 'T-0041: wayfinder Markdown is imported by a new Tool `at-wayfinder` (`import
  <map-file> --format frontmatter|scratch`, kept after the migration), which maps
  the source and writes through `at-roadmap`''s new leaf `import-batch` (atomic, `RoadmapPolicy`
  and the cycle check, wished Handles kept if free, dated History, links rebased with
  `RelativeLinks` moved into `common`); `frontmatter` before the migration, `scratch`
  after it; `TICKET-%04d` from the `id`, `gist` from Decisions so far, dangling `adr/`
  links pointed at `ADR-NNNN`, "Amended by" notes turned into `amends` refs; 023''s
  import rule stays unchanged.'
resolved: 2026-11-27T12:48:31.627411800Z
---
# Detailing the roadmap import

## Question

Detailing T-0041, which adds `at-roadmap import` as [Detailing P2b](TICKET-0076-detailing-p2b.md) items 10 and 11 decide. 076 calls the source "wayfinder's local-markdown format", but the local tracker that upstream wayfinder documents (`.scratch/<effort>/map.md`, `issues/NN-slug.md` with `Type:`, `Status:` and `Blocked by:` lines, the answer under `## Answer`) is not the format this repository's Roadmap uses (YAML frontmatter `id`, `title`, `labels`, `status`, `assignee`, `blocked_by`; `## Question` and `## Resolution`; dated blockquote notes above the map's H1). Ticket 075 is missing, so sequential Handles would shift every later ticket. Old ADR links (`../../adr/0004-…md`) dangle. The validation an import must respect (`RoadmapPolicy`, `Blocking`, `TicketKind`) lives in `tools/roadmap`, and `RelativeLinks` lives in `tools/doc`. Open: which format is read, by which Tool, how it writes into `at-roadmap`'s store, the mapping of each field and section, the links, the Tasks and the tests.

## Resolution

> Amended by [Detailing at-wayfinder import](TICKET-0100-detailing-at-wayfinder-import.md): items 5, 6, 9, 10 and 12: an open ticket with a Resolution, a map label other than `wayfinder:map`, and a `blocked_by` to itself or twice are violations; the History texts name the source and the assignee; tickets get their H1 and missing Map sections are added empty; `gist` links are rebased by `at-wayfinder` after a `dry-run` call of `import-batch`; ADR paths come from `at-doc show`.

> Amended while working on T-0058, decided by the human on 2026-11-26: items 1, 12 and 13: the flag naming the source format is `--dialect frontmatter|scratch`, not `--format`. `--format` is the reserved global output flag (`json`, `md`, `text`), and the contract check refuses an operation parameter mapping to it.

> Amended while working on T-0041, decided by the human on 2026-11-26: item 2: `import-batch` carries no `x-leaf`. A leaf's context refuses every call, so its refs into other stores could not be resolved through their owners; `at-wayfinder` calling it from outside an `at-roadmap` chain needs no leaf. `x-leaf` does not hide a command either: `import-batch` is an ordinary command of `at-roadmap`, taking its body through `--body`, without `x-agent`.

Grilled with the human on 2026-11-26. Amends [Detailing P2b](TICKET-0076-detailing-p2b.md) (item 10: two formats, read by a Tool `at-wayfinder` writing through a leaf operation of `at-roadmap`; item 11: the links are rewritten by `at-wayfinder` and rebased by the leaf; item 14: T-0041 builds the leaf, two new Tasks build `at-wayfinder import`). [Spec, ADR Tool and document store](TICKET-0023-spec-adr-tool-and-document-store.md) item 10 (import per Executable, for its own types only) stays unchanged: `at-roadmap` remains the only writer of its store. No new term, no ADR.

1. **Two formats, one Tool**: the format this repository uses is named `frontmatter`, upstream's `.scratch` format `scratch`. Both are read by a new Tool `wayfinder` (module `tools/wayfinder`, Executable `at-wayfinder`), a full Tool with its OpenAPI contract, kept after the migration, since other projects charted with wayfinder may deviate as this one does. `at-wayfinder import <map-file> --format frontmatter|scratch`; `--format` is required from the start. `frontmatter` is built before the migration, `scratch` after it. `at-roadmap` gets no `import` command of its own. A one-off script, or a separate Tool writing `at-roadmap`'s store directly, were rejected: the first is not reusable, the second would copy `RoadmapPolicy`, `Blocking` and `TicketKind`, since a Tool never imports another Tool's code.
2. **The leaf `import-batch` of `at-roadmap`**: an operation with `x-leaf`, without `x-agent`, called in process through `context.call` (ADR 0008). Its input is a JSON request body (on the CLI `--body`): `{dry-run, documents: [{key, source, type, handle?, title, status, fields, refs: [{rel, key | id | handle}], body, history: [{at, text}]}]}`. A `map` takes only `active`; a `ticket` takes `open`, `resolved`, `out-of-scope` or `withdrawn`, never `claimed` (there is no Run). The Tool fields `gist`, `reason` and `resolved` may be set; `resolved` defaults to the import time. Every Document and every History entry carries the current author; `history` entries are written in the given order at their `at`, then a final entry `imported` at the import time. A ref by `key` names a Document of the batch.
3. **Checks of `import-batch`, atomic**: `RoadmapPolicy`'s lint rules as errors (`gist` of a resolved ticket, `reason` of an out-of-scope or withdrawn one, `driver` for an errand only, the Map's sections, `depends-on` to a Map or ticket only), the `part-of` ref first and only, the cycle check of `Blocking` over the batch and the store. A wished `handle` is kept if free and not retired, else the next free one is taken and `renumbered` reported. Any violation is exit 5 with `documents: [{key, violations}]` and nothing is written (`DocumentStore.check`, then `createAll`). `dry-run` validates and assigns Handles, writing nothing. The response is `{documents: [{key, handle, renumbered, id, path}]}`.
4. **Links in `import-batch`**: relative links are rebased with `RelativeLinks.relocate` from each `source` to its new file; links between the batch's sources follow their files. `RelativeLinks` moves from `tools/doc` into `common` (`common.domain.document`, with its test), and `at-doc import` uses it from there.
5. **Status in `frontmatter`**: `closed` with a `## Resolution` becomes `resolved`; `closed` without one is a violation; `open` becomes `open` and unclaimed, also when it has an `assignee`, which its History then names. A ruled-out ticket is not mapped; `frontmatter` knows none.
6. **Kind and driver**: the label `wayfinder:<research|prototype|grilling|task>` becomes `kind`, `task` becoming `errand`; one `--driver agent|human` applies to every errand and is required when the source has one (exit 2 otherwise). Any other label is a violation.
7. **`gist` and Decisions so far**: a resolved ticket's `gist` is the text after `): ` on its line in the map's Decisions so far, its links rewritten; a resolved ticket without a line is a violation. Decisions so far is generated, never stored: its comments and blank lines are dropped, any other paragraph and any bullet without a link to a ticket of the batch is appended verbatim to the end of `## Notes`.
8. **Handles**: a ticket asks for `TICKET-%04d` of its `id` (an integer or zero-padded in the frontmatter), so in an empty store `NNN` becomes `TICKET-0NNN` and a missing id stays a gap; a taken Handle is renumbered (item 3). A file name whose `NNN` contradicts the `id` is a violation. The Map gets the next free `MAP-` Handle.
9. **The Map**: its title is the H1 as written, `--title` overriding it; it is always `active`, a `closed` source map is a violation. `## Destination`, `## Notes`, `## Not yet specified` and `## Out of scope` are taken verbatim, links rewritten. Each dated note (a blockquote paragraph above the H1 whose bold lead holds a `YYYY-MM-DD`, such as `> **2026-11-23** …` or `> **Reopened 2026-11-20** …`) becomes a History entry at the start of that day in UTC, oldest first, its text verbatim without `> `, links rewritten; a note without a date is appended to `## Notes`. A ticket's `created`, and `resolved` for a resolved one, are the import time, its one History entry `imported from <source path>`.
10. **Links in `frontmatter`**: links between tickets, and from the map into `tickets/`, follow their files. A dangling relative link whose directory is named `adr` and whose file name starts with `NNNN-` or `ADR-NNNN-` is pointed at the file of the ADR with Handle `ADR-NNNN` in the Workspace's doc store; when that ADR does not exist the link stays and the response lists it under `warnings`. Every other relative link is rebased; a dangling one stays as it is. Anchors are kept.
11. **Amended by**: a blockquote line at the top of a Resolution starting with `Amended by` (bold allowed) gives each ticket of the batch linked in its lead, before the first `:`, an `amends` ref to the amended ticket. Lines without such a link (an amendment named only in prose) give none. Every line stays verbatim, links rewritten, so `ticket show` adds no computed duplicate (076 item 11).
12. **Validation of `at-wayfinder import`**, atomic: a missing `id`, `title` or `status`, an unknown label, a `blocked_by` id outside the batch, the violations of items 5 to 9, and those `import-batch` reports, together exit 5 with `files: [{source, violations}]`; nothing is written. A UTF-8 BOM and a missing or empty `assignee` are tolerated. `--dry-run` runs everything, `import-batch` included, and writes nothing. The response is `{source, map: {handle, path}, tickets: [{source, handle, renumbered, kind, status, path}], warnings: [{source, link}]}`; `--format md` renders it as tables. No `x-agent`.
13. **Tasks**, all `review: human`, `coder`, each with its own "Detail T-NNNN" pass: T-0041 "Build the roadmap import-batch operation" (items 2 to 4), after T-0040; a new Task "Build at-wayfinder import" (items 1, 5 to 12, `--format frontmatter`, README's Tools table), after T-0041, before T-0047; a new Task "Import wayfinder's upstream format" (`--format scratch`, its mapping settled in its Detail pass), after T-0047, before the P2b review. T-0047 imports with `at-wayfinder import --format frontmatter`, after a `--dry-run`, and keeps the `wayfinder` Tool. Group `p2b` names `at-wayfinder` among the Tools that need `AGENT_TOOLS_COMMON_AUTHOR`.
14. **Tests of T-0041**, through `CliHarness` in a scratch Workspace, the input from a JSON file: a Map and resolved, open and out-of-scope tickets with `gist`, `reason` and dated History; `part-of` first; `amends` and `depends-on` refs by key; a wished Handle kept, a taken one renumbered; a gap kept; refused, each with nothing written: a cycle, a missing `gist`, `claimed`, a non-`active` Map, a driver on a non-errand, a ref to an unknown key; links between the batch's files followed and others rebased; `dry-run` writing nothing; the startup contract check; `at-doc import`'s tests still green after the move of `RelativeLinks`.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/099-detailing-the-roadmap-import.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.627411800Z r1 agent:author — imported
