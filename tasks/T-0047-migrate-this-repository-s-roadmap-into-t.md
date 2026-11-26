---
id: T-01M841Q2C1GSY8DBAX38RE6VY9
handle: T-0047
type: task
title: Migrate this repository's Roadmap into the roadmap store
status: open
revision: 3
created: 2026-11-23T11:12:32.145738800Z
updated: 2026-11-26T13:00:58.470959100Z
author: agent:meta
refs:
  - id: T-01M8BTSX7V6PJ193GTDTFCJTTJ
    rel: depends-on
    handle: T-0058
  - id: T-01M841Q0G48G586BTY092HY2CY
    rel: depends-on
    handle: T-0046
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
  - name: roadmap
    glob: architecture/roadmap/tickets/047-the-build-roadmap-as-documents.md
  - name: adr-move
    glob: architecture/roadmap/tickets/045-moving-the-adrs-into-docs.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
outputs:
  - path: architecture/CLAUDE.md
  - path: CLAUDE.md
rework: 0
attempts: 0
blockers: []
---
Import `architecture/roadmap/map.md` and `architecture/roadmap/tickets/` into `roadmap/` with `at-wayfinder import architecture/roadmap/map.md --dialect frontmatter --driver human --title "Roadmap of agent-tools"`, first with `--dry-run`, as [Detailing P2b](architecture/roadmap/tickets/076-detailing-p2b.md) items 9-13 (input `decision`) and [Detailing the roadmap import](architecture/roadmap/tickets/099-detailing-the-roadmap-import.md) (input `import`) decide. A resolved ticket without a line in Decisions so far is refused: add the missing line to the old map first. Then:

- Check that `NNN` became `TICKET-0NNN`, that the import reported no `warnings` you cannot explain, that every ticket has its `part-of` ref, that `at-roadmap lint` is clean and that `show` of the Map reads well with `--format md`.
- Propose a new Destination from [The Build Roadmap as Documents](architecture/roadmap/tickets/047-the-build-roadmap-as-documents.md) item 13 (input `roadmap`) and write it with `update --revision`; the human edits or accepts it at review.
- Switch the tracker section of `architecture/CLAUDE.md`, and the 'Changing a decision' section and step 3 of 'Detail T-NNNN' in CLAUDE.md, to `at-roadmap` and `agent-tools-core:wayfinder`.
- The gate of item 12, before deleting anything: (a) ask the human to install `agent-tools-core` from the local marketplace (`.claude-plugin/marketplace.json`) and wait for the confirmation; (b) the switch above is written; (c) run a check session with `agent-tools-core:wayfinder` on this repository that shows the migrated Map, its frontier and one ticket with `ticket show`, claiming nothing. If one fails, raise a Blocker and delete nothing.
- Only then delete `architecture/roadmap/map.md` and `architecture/roadmap/tickets/`, and update the links in every active file (CLAUDE.md, `architecture/*`, the phase files, `tools/CLAUDE.md`, `WHITELIST.md`, and the descriptions and inputs of open Tasks, the P2b review and close Tasks among them); frozen ADRs, Review Reports and done Tasks keep theirs.

No code changes; the `wayfinder` Tool stays after the migration. If the import falls short, raise a Blocker rather than editing the store by hand.

## History

- 2026-11-23T11:12:32.127419700Z agent:meta — created
- 2026-11-26T11:46:02.348490500Z r2 agent:meta — updated description, inputs, depends-on
- 2026-11-26T13:00:58.470959100Z r3 agent:meta — updated description
