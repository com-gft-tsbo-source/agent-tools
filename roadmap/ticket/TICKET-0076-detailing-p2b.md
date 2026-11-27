---
id: TICKET-01M8EGSPYGSQTGTDSNGR2RF2E3
handle: TICKET-0076
type: ticket
title: Detailing P2b
status: resolved
revision: 1
created: 2026-11-27T12:48:31.696523900Z
updated: 2026-11-27T12:48:31.696523900Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYCM7X3ZG1F0SK0BCYF
    rel: depends-on
    handle: TICKET-0047
  - id: TICKET-01M8EGSPYF49SB59CX1QFG9WJP
    rel: depends-on
    handle: TICKET-0057
  - id: TICKET-01M8EGSPYFR3X8QWPVYHRCQ479
    rel: depends-on
    handle: TICKET-0058
  - id: TICKET-01M8EGSPYFX2SFR0KW57AH75GE
    rel: depends-on
    handle: TICKET-0059
  - id: TICKET-01M8EGSPYF70MR71NS0GKYFP4Q
    rel: depends-on
    handle: TICKET-0062
  - id: TICKET-01M8EGSPYCM7X3ZG1F0SK0BCYF
    rel: amends
    handle: TICKET-0047
  - id: TICKET-01M8EGSPYF49SB59CX1QFG9WJP
    rel: amends
    handle: TICKET-0057
  - id: TICKET-01M8EGSPYF70MR71NS0GKYFP4Q
    rel: amends
    handle: TICKET-0062
kind: grilling
gist: '`awaiting-human` goes to P3; P2b adapts domain-modeling, grilling (rounds via
  `at-roadmap log`), setup with the tracker doc, wayfinder (research and prototype
  without git), prototype''s step 6 and research, which writes a new Research Note
  (`NOTE-`); no launchers in `plugins/core/` yet; the test chart runs in a scratch
  Workspace; this repository''s Roadmap migrates in P2b through a generic `at-roadmap
  import`, the old files deleted only once the plugin is installed and a check session
  passes; Group `p2b` with T-0034 to T-0049 after the Detail Task T-0033.'
resolved: 2026-11-27T12:48:31.620319000Z
---
# Detailing P2b

## Question

With [Moving shared machinery into common](TICKET-0058-moving-shared-machinery-into-common.md) and [The roadmap contract](TICKET-0059-the-roadmap-contract.md) resolved, the phase file of P2b still leaves open whether `awaiting-human` ([Planned dialogues with the human](TICKET-0057-planned-dialogues-with-the-human.md)) is built in P2b, and P2b has no Group and no Tasks. What exactly does P2b build, in which Tasks, which skills does it adapt, does this repository's Roadmap migrate in P2b, and how does P2b end?

An earlier detailing of P2b exists on the discarded branch `main-2` (tag `FIX-main-2`, ticket 075 there); it stood on an earlier resolution of 058 and 059. Its content is taken over where it agrees with them, written anew, never merged.

## Resolution

> Amended by [Detailing the roadmap import](TICKET-0099-detailing-the-roadmap-import.md): items 10 and 11: the import reads two wayfinder formats, `frontmatter` (this repository's) and `scratch` (upstream's), with a new Tool `at-wayfinder` (`import --format`), which maps and rewrites links and writes through a new leaf operation `import-batch` of `at-roadmap`; item 14: T-0041 builds `import-batch`, a new Task builds `at-wayfinder import --format frontmatter` before the migration, another `--format scratch` after it.

> Amended by [Detailing the Research Note](TICKET-0101-detailing-the-research-note.md): item 6: "at least one source, each with `url` or `path`" is enforced by the schema, for which `common`'s validator learns `minItems` and `anyOf`; the subagent creates the Note after its research, with its sources; the ticket ref is optional, so the `research` skill also runs without a ticket; item 4: the adapted `research` skill writes as `agent:researcher` and stops without a Workspace.

> Amended by [Detailing the domain-modeling adaptation](TICKET-0104-detailing-the-domain-modeling-adaptation.md): item 4: the adapted `domain-modeling` fills `at-doc`'s ADR skeleton, takes an ADR up to `submit`, asks the human to `supersede` an approved one, writes as the session's author or `agent:modeler`, keeps all ADRs in the Workspace's one store and stops without a Workspace.

> Amended by [Detailing the grilling adaptation](TICKET-0106-detailing-the-grilling-adaptation.md): item 4: grilling records Maps as well as tickets with `at-roadmap log`, one line per answered round and a closing entry, and resumes from their History; Tasks, Groups and Sets are grilled without recording until `at-task dialogue` (P3); the caller passes the subject, purpose, Run and frame; grilling claims nothing, parks remarks outside its subject for the caller and writes as the session's author or `agent:griller`.

> Amended by [Detailing the setup, wayfinder and prototype adaptation](TICKET-0107-detailing-the-setup-wayfinder-and-protot.md): item 4: wayfinder does not call setup, it tells the user to run it and stops; item 5: a ticket's Resolution is written by `at-roadmap ticket resolve`, and the Research Note is linked from the Resolution's text, carrying the `derives-from` ref itself.

> Amended by [Detailing the wayfinder test chart](TICKET-0108-detailing-the-wayfinder-test-chart.md): item 8: "one wayfinder session" is one sitting with the human of several Claude Code sessions, one per ticket as wayfinder requires; the human runs them in a scratch Workspace prepared by T-0046, and the report's follow-ups are decided in T-0046's review.

> Amended by [Detailing the roadmap migration](TICKET-0113-detailing-the-roadmap-migration.md): item 12: the gate includes running `agent-tools-core:setup-matt-pocock-skills` in this repository; the human installs, runs setup and the check session, the Agent waits and then verifies; active files also include `research/` and the Group descriptions and link to `roadmap/ticket/TICKET-0NNN-<slug>.md`, open Tasks' inputs by glob.

Grilled with the human on 2026-11-23 (the "Detail Group N" step of [The Build Roadmap as Documents](TICKET-0047-the-build-roadmap-as-documents.md), item 13). Amends [The Build Roadmap as Documents](TICKET-0047-the-build-roadmap-as-documents.md) (item 17: this repository's Roadmap migrates in P2b), [Planned dialogues with the human](TICKET-0057-planned-dialogues-with-the-human.md) (built in P3), [A tracker doc for the wayfinder skill](TICKET-0060-a-tracker-doc-for-the-wayfinder-skill.md) (where its "done when" runs) and [Adapted upstream skills](TICKET-0062-adapted-upstream-skills.md) (item 2: no launchers in `plugins/core/` yet; item 8: which adaptations P2b makes). New term in `CONTEXT.md`: Research Note. No ADR of its own.

1. **Recording**: this ticket; Group `p2b` (branch `p2b/<short-name>`, `at-roadmap` among the Tools that need `AGENT_TOOLS_COMMON_AUTHOR`, `vars.phase: P2b`, template `work-on-task`, the code rules unless a Task has the label `no-code`); a done `meta` Task "Detail P2b" that records this session. The `main-2` Tasks are rewritten where they contradict 058 or 059 (`x-store`, `show` per ref, the absent-owner warning, the Map as a field, old item numbers), never merged.
2. **`awaiting-human` in P3**: 057 is built with the Preflight in P3; it touches only `at-task`, and until then the grilling skill does the job by hand.
3. **Deferred P2 review findings** go into the Task that makes them true: 21 ("Snapshot" and "effective schema" in `CONTEXT.md`) into the first Task, 17 (README's Tools table) into the roadmap store Task, 18 (README's `plugins/` lines) into the Task adapting setup and wayfinder.
4. **Skills in P2b**: only `wayfinder` calls other skills (`grilling`, `domain-modeling`, `research`, `prototype`, and `setup-matt-pocock-skills` when no tracker doc exists); the others call none. Adapted in full: `domain-modeling` (ADR writes through `at-doc`); `grilling` in a first part (Workspace-only wording, `CONTEXT.md` as the glossary, each round of a roadmap ticket recorded with `at-roadmap log`, which renews the Lease, so a broken-off session resumes from the ticket's History); `setup-matt-pocock-skills` with the tracker doc of 060; `wayfinder`. Adapted in part: `prototype`, step 6 only (no branch, no issue: the prototype stays in the Workspace or a scratch directory and is linked from the ticket's Resolution); `research`, writing a Research Note (item 6). grilling's recording with `at-task dialogue` follows with 057 in P3, the rest of `prototype` in P3.
5. **Research without git**: the adapted wayfinder has its research subagents push no branch; the findings go into the ticket's Resolution via `at-roadmap resolve`, longer material into a Research Note referenced by the ticket.
6. **Research Note**: a built-in Document Type `research-note` (`NOTE-NNNN`, `x-owner: at-doc`): fields `question` (required) and `sources` (at least one, each `{url or path, title, accessed}`); body `## Question`, `## Findings` (each claim with its source, `confidence` optional per claim), `## Sources`; the usual lifecycle, submitted by the research subagent and approved by the human with the ticket's Resolution; a `derives-from` ref to its ticket, checked across stores through `resolve`.
7. **No launchers in `plugins/core/` yet**: shipping launchers needs the jars, which belongs to the release step 062 leaves unplanned. The skills and the tracker doc call `at-roadmap` from `dist/bin` or the `PATH`; README's `core/` line says so. The adapted skills call each other fully qualified (`agent-tools-core:<name>`); `mattpocock-skills` may stay enabled beside them.
8. **060's "done when" runs in a scratch Workspace** outside the repository: one wayfinder session with the human charts a small test Roadmap and works one ticket of each kind through it; what did not fit goes into a report in `architecture/roadmap/reviews/`.
9. **This repository's Roadmap migrates in P2b** (047 item 17), after the test chart and before the review, so the review judges the Tool in real use and P3 is detailed on it.
10. **`at-roadmap import`**: a generic command reading wayfinder's local-markdown format (a map file and a `tickets/` directory), atomic in validation like `at-doc import`, codebase-agnostic. `closed` with a Resolution becomes `resolved`, `open` stays `open`; the label becomes `kind` (`task` to `errand`, `driver` given on the command line); `gist` from the ticket's line in the map's Decisions so far; the map becomes an `active` Map and each ticket gets its `part-of` ref ([The roadmap contract](TICKET-0059-the-roadmap-contract.md) item 4); `blocked_by` becomes `depends-on` refs; the map's dated notes become History entries with their date. Tickets are imported in id order, so in an empty store `NNN` becomes `TICKET-0NNN`.
11. **Links and amendments on import**: imported bodies are frozen, so import rewrites ticket-to-ticket links and ADR path links to the new files and rebases other relative links; the text stays otherwise unchanged. "Amended by" notes stay verbatim; import also adds `amends` refs from the amending ticket, parsed from the notes. `show` prints computed "Amended by" lines only for amendments the body does not name already.
12. **Deleting the old files, gated**: the migrating Task deletes `architecture/roadmap/map.md` and `architecture/roadmap/tickets/` only once (a) the human has installed `agent-tools-core` from the local marketplace, (b) CLAUDE.md and `architecture/CLAUDE.md` name `agent-tools-core:wayfinder` and `at-roadmap`, and (c) a check session with `agent-tools-core:wayfinder` in this repository shows the migrated Map, its frontier and one ticket, claiming nothing. If one fails, it raises a Blocker and deletes nothing. Then active files (CLAUDE.md, `architecture/*`, the phase files, `tools/CLAUDE.md`, `WHITELIST.md`, open Tasks) get their links updated; frozen ADRs, Review Reports and done Tasks keep theirs. Phase files and `reviews/` stay in `architecture/roadmap/`.
13. **New Destination**: the migrating Agent proposes one from 047 item 13 (approved ADRs and specs plus an approved Transformation Plan, each Group detailed before it starts); the human edits or accepts it at the Task's review.
14. **Tasks**, all `review: human`: (1) a neutral store and shared helpers; (2) Readiness; (3) Run and Lease; (4) references across stores with the Stub Owner and its ADR; (5) the roadmap store with its ADR; (5a) the claiming commands; (5b) the scope commands; (6) `at-roadmap import`; (R) the Research Note and the `research` adaptation, after 5; (7) adapt domain-modeling, independent; (8) adapt grilling, after 5a; (9) adapt setup with the tracker doc, wayfinder and prototype's step 6, after 5b, 7, 8 and R; (10) test-chart a Roadmap, after 9; (11) migrate this Roadmap, after 6 and 10; (12) P2b review as [Reviewing a phase](TICKET-0070-reviewing-a-phase.md) decides; (13) close P2b. Each depends on the one before unless noted. Roles: `coder` for 1–6 and R, `author` for 7–11 (label `no-code`), `reviewer` for 12, `meta` for 13.
15. **Detail level**: each Task gets its scope, inputs and file-level outputs now. The coder Tasks get their own "Detail T-NNNN" pass, started by the human just before "Work on T-NNNN", since each builds on code the previous one writes.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/076-detailing-p2b.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.620319000Z r1 agent:author — imported
