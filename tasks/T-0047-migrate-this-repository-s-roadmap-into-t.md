---
id: T-01M841Q2C1GSY8DBAX38RE6VY9
handle: T-0047
type: task
title: Migrate this repository's Roadmap into the roadmap store
status: done
revision: 8
created: 2026-11-23T11:12:32.145738800Z
updated: 2026-11-27T13:27:47.567701100Z
author: agent:meta
refs:
  - id: T-01M8BTSX7V6PJ193GTDTFCJTTJ
    rel: depends-on
    handle: T-0058
  - id: T-01M841Q0G48G586BTY092HY2CY
    rel: depends-on
    handle: T-0046
  - id: T-01M8EA63Z7HF0KPP71JB49EZ7P
    rel: depends-on
    handle: T-0060
  - id: T-01M8EA6761NVQAG94S4S09Y06P
    rel: depends-on
    handle: T-0061
  - id: T-01M8EA6ZPX19VRQR6NM2EFRGTH
    rel: depends-on
    handle: T-0062
group: p2b
role: author
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/076-detailing-p2b.md
  - name: import
    glob: architecture/roadmap/tickets/099-detailing-the-roadmap-import.md
  - name: this
    glob: architecture/roadmap/tickets/113-detailing-the-roadmap-migration.md
  - name: roadmap
    glob: architecture/roadmap/tickets/047-the-build-roadmap-as-documents.md
  - name: adr-move
    glob: architecture/roadmap/tickets/045-moving-the-adrs-into-docs.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
  - name: follow-ups
    glob: architecture/roadmap/tickets/109-detailing-the-test-chart-follow-ups.md
  - name: tracker-doc
    glob: plugins/core/skills/setup-matt-pocock-skills/issue-tracker-agent-tools.md
outputs:
  - path: CLAUDE.md
  - path: architecture/CLAUDE.md
  - path: roadmap/map/MAP-0001-roadmap-of-agent-tools.md
  - path: docs/agents/issue-tracker.md
rework: 0
attempts: 0
blockers: []
---
Import `architecture/roadmap/map.md` and `architecture/roadmap/tickets/` into `roadmap/` with `at-wayfinder import architecture/roadmap/map.md --dialect frontmatter --driver human --title "Roadmap of agent-tools"`, first with `--dry-run`, as [Detailing P2b](architecture/roadmap/tickets/076-detailing-p2b.md) items 9-13 (input `decision`), [Detailing the roadmap import](architecture/roadmap/tickets/099-detailing-the-roadmap-import.md) (input `import`) and [Detailing the roadmap migration](architecture/roadmap/tickets/113-detailing-the-roadmap-migration.md) (input `this`) decide. A dry run on 2026-11-27 was clean (111 tickets, 103 resolved and 8 open, `MAP-0001`, no warnings, nothing renumbered); tickets resolved since then add to that. A resolved ticket without a line in Decisions so far is refused: add the missing line to the old map first. Then:

- Check that links in the imported bodies are relative to their own files, as 109 item 7 decides, and that `NNN` became `TICKET-0NNN`, that the import reported no `warnings` you cannot explain, that every ticket has its `part-of` ref, that `at-roadmap lint` is clean and that `show` of the Map reads well with `--format md`.
- Propose a new Destination from [The Build Roadmap as Documents](architecture/roadmap/tickets/047-the-build-roadmap-as-documents.md) item 13 (input `roadmap`) and write it with `update --revision`; the human edits or accepts it at review.
- Switch the tracker conventions as 113 item 5 decides, taking the exact command spellings from the tracker doc (input `tracker-doc`). In `architecture/CLAUDE.md`, the tracker section says that the Roadmap is `MAP-0001` in `roadmap/`, written only through `at-roadmap`, never by hand; it points to `docs/agents/issue-tracker.md` rather than restating it; an amendment is an `amends` ref of the amending ticket, resolved bodies stay untouched and `show` computes the "Amended by" line; there is no hand-written map line, Decisions so far is generated; "Resolving a ticket also updates the destination files" stays. In CLAUDE.md, "Changing a decision" opens `/agent-tools-core:wayfinder MAP-0001` to tend the map and add a ticket, and step 3 of "Detail T-NNNN" creates a `grilling` ticket on MAP-0001 with `at-roadmap`, claims it and resolves it with its Resolution, `gist` and `amends` refs, and updates the phase file as before.
- The gate of 076 item 12, before deleting anything, in the order of 113 item 2. Once the switch above is written, ask the human in one request to (a) install `agent-tools-core` as `architecture/README.md` describes (the local marketplace through `/plugin`, the plugin at local scope), run `/agent-tools-core:setup-matt-pocock-skills` in this repository and accept its drafts (it writes `docs/agents/issue-tracker.md`, `docs/agents/domain.md` and the `## Agent skills` block in CLAUDE.md), and (c) run the check session `/agent-tools-core:wayfinder MAP-0001` in a fresh Claude Code session: it must tend the map ([Detailing the test chart's follow-ups](architecture/roadmap/tickets/109-detailing-the-test-chart-follow-ups.md) item 5), show the migrated Map and its frontier and claim nothing. Both skills are the human's to call. Wait for the confirmation in your session; no Blocker for waiting. Then reconcile setup's `## Agent skills` block with your switched sections so nothing is said twice, check that `at-doc lint` stays clean with `docs/agents/` in the doc store's directory, show one ticket with `at-roadmap ticket show` and verify through `at-roadmap` that no ticket is claimed. If one step fails, raise a Blocker and delete nothing.
- Only then delete `architecture/roadmap/map.md` and `architecture/roadmap/tickets/`, and update the links in every active file as 113 items 3 and 4 decide: CLAUDE.md, `architecture/*`, the phase files, `tools/CLAUDE.md`, `WHITELIST.md`, `research/legacy-transformation-method.md`, the Group descriptions (G-0002 names "058, 059 and 076"; G-0001 if it links tickets), and the descriptions and inputs of open Tasks (T-0048, T-0049 and T-0059 among them). Links become relative Markdown paths to `roadmap/ticket/TICKET-0NNN-<slug>.md`, the path the import reports, keeping their text; open Tasks' inputs become globs such as `roadmap/ticket/TICKET-0076-*.md`, since an input by `id` resolves only Documents of the doc store. Bare numbers in prose, such as "076 item 12", stay. Frozen, keeping their links: `architecture/roadmap/reviews/*`, everything in `docs/` (ADRs, Review Reports), done Tasks, this Task's own description and inputs, and test code and fixtures. Phase files and `reviews/` stay in `architecture/roadmap/`. Afterwards no active file links to the old paths (phase "done when" 7).

No code changes; the `wayfinder` Tool stays after the migration. If the import falls short, raise a Blocker rather than editing the store by hand.

## History

- 2026-11-23T11:12:32.127419700Z agent:meta — created
- 2026-11-26T11:46:02.348490500Z r2 agent:meta — updated description, inputs, depends-on
- 2026-11-26T13:00:58.470959100Z r3 agent:meta — updated description
- 2026-11-27T10:53:48.159218600Z r4 agent:meta — updated description, inputs, depends-on
- 2026-11-27T12:45:32.361585900Z r5 agent:meta — updated description, inputs, outputs
- 2026-11-27T12:48:20.068013300Z r6 agent:author [open → in-progress] — started
- 2026-11-27T12:48:42.454097300Z agent:author — Imported map and 112 tickets into roadmap/ as MAP-0001 and TICKET-0001..0113 (dry run first); no warnings, nothing renumbered.
- 2026-11-27T12:49:53.257140600Z agent:author — Checked the import (Handles, part-of, links relative to own files; three verbatim example links in code spans), lint clean; proposed a new Destination (MAP-0001 r2).
- 2026-11-27T12:50:17.473561900Z agent:author — Switched the tracker conventions in architecture/CLAUDE.md and CLAUDE.md (Changing a decision, Detail step 3) to at-roadmap and agent-tools-core:wayfinder; gate (b) written. Asking the human for (a) install, setup and (c) the check session.
- 2026-11-27T13:17:00.130659500Z agent:author — Gate passed: plugin installed, setup run (docs/agents/, Agent skills block), check session tended MAP-0001 without claiming; verified no claimed ticket, ticket show, at-doc lint clean. On the human's word: Tracker note updated, four fog lines duplicating live tickets removed (MAP-0001 r3), Detail branch name made phase-neutral.
- 2026-11-27T13:22:18.304662800Z agent:author — Deleted architecture/roadmap/map.md and tickets/; links rewritten in CLAUDE.md, architecture/*, phase files, tools/CLAUDE.md, WHITELIST.md, research/, G-0002, T-0048, T-0049, T-0059 (inputs by glob); README layout shows roadmap/ and docs/agents/. Lints clean, mvn verify green.
- 2026-11-27T13:22:21.494417300Z r7 agent:author [in-progress → in-review] — finished: Migrated the Roadmap into MAP-0001 and TICKET-0001..0113 behind the passed gate and deleted the old files; reviewers should look at the proposed Destination, the Notes and fog edits of MAP-0001 r3 (human's word), the README layout lines, the phase-neutral Detail branch name, and the still-open TICKET-0060 left for a human wayfinder session.; waiting for review
- 2026-11-27T13:27:47.567701100Z r8 human:tsbo [in-review → done] — approved in REVIEW-0059
