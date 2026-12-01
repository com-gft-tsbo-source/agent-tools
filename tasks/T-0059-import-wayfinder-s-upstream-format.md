---
id: T-01M8BTSZBA4B20GVCWD9K9EVEX
handle: T-0059
type: task
title: Import wayfinder's upstream format
status: done
revision: 12
created: 2026-11-26T11:45:42.782066000Z
updated: 2026-12-01T08:46:25.401639700Z
author: agent:meta
refs:
  - id: T-01M841Q2C1GSY8DBAX38RE6VY9
    rel: depends-on
    handle: T-0047
group: p2b
role: coder
template: work-on-task
review: human
inputs:
  - name: this
    glob: roadmap/ticket/TICKET-0114-*.md
  - name: ruled-out
    glob: roadmap/ticket/TICKET-0115-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0099-*.md
  - name: frontmatter
    glob: roadmap/ticket/TICKET-0100-*.md
  - name: p2b
    glob: roadmap/ticket/TICKET-0076-*.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
  - name: upstream-tracker
    glob: upstream/matt-pocock-skills/skills/engineering/setup-matt-pocock-skills/issue-tracker-local.md
  - name: upstream-wayfinder
    glob: upstream/matt-pocock-skills/skills/engineering/wayfinder/SKILL.md
outputs:
  - path: tools/wayfinder/src/main/resources/openapi.yaml
  - path: architecture/README.md
rework: 0
attempts: 0
blockers:
  - id: B1
    question: 'TICKET-0114 item 12 keeps a wontfix ticket''s line verbatim in the
      map''s ## Out of scope, but at-roadmap show (Maps.show) appends a generated
      line for every out-of-scope ticket from its reason, so show would list it twice.
      Should at-wayfinder (a) drop the ticket''s line from ## Out of scope, as Decisions
      so far is dropped, keeping lines that link no ticket (recommended); (b) keep
      it and accept the duplicate; or (c) should at-roadmap show skip tickets already
      linked there (a change to at-roadmap)?'
    raised-by: agent:coder
    raised: 2026-12-01T08:15:17.558177500Z
    answer: '(a), decided in TICKET-0115 (Ruled-out lines in the scratch import):
      drop each line of the map''s ## Out of scope that links a ticket of the batch,
      after taking its reason; keep every other line as written.'
    resolved-by: human:tsbo
    resolved: 2026-12-01T08:32:14.031900000Z
order: 47.5
---
Add `--dialect scratch` to `at-wayfinder import`: it reads upstream wayfinder's local tracker (`.scratch/<effort>/map.md`, tickets in `issues/NN-slug.md`) and writes through `at-roadmap import-batch` as `--dialect frontmatter` does. The mapping is decided in [Detailing the scratch import](roadmap/ticket/TICKET-0114-detailing-the-scratch-import.md) (input `this`), which details [Detailing the roadmap import](roadmap/ticket/TICKET-0099-detailing-the-roadmap-import.md) items 1 and 13 (input `decision`); everything [Detailing at-wayfinder import](roadmap/ticket/TICKET-0100-detailing-at-wayfinder-import.md) (input `frontmatter`) decides for `frontmatter` and does not name its format holds for `scratch` too. Upstream's format is described in its `issue-tracker-local.md` and `wayfinder/SKILL.md` (inputs `upstream-tracker`, `upstream-wayfinder`); read them, never change them.

Scope:

- **A `Dialect` seam** (114 item 14). Today `tools/wayfinder`'s handler (`adapter/cli/WayfinderModule`) never reads `--dialect`, and `usecase/ImportChart` is hard-wired to `frontmatter` (the `tickets/` directory, the `id`, label and status rules, the map's frontmatter check). Introduce a `Dialect` that reads the source directory into a neutral chart: the map, and tickets with title, kind, status, blockers, body, Resolution and History. Move `frontmatter`'s reading onto it unchanged, add `scratch` beside it, and keep everything after the reading shared: Decisions so far and `gist`, "Amended by" and `amends`, links and ADR links, the two `import-batch` calls, the violations and the response. The handler picks the `Dialect` from `--dialect`.
- **The `scratch` mapping**, 114 items 1 to 13. The map has no frontmatter, is always `active`, and is titled by its H1 or `--title` (a violation without either); its body follows `frontmatter`'s rules. In a ticket, `Type:`, `Status:` and `Blocked by:` are read above the first `## ` heading (plain or bold keys) and removed from the body. The H1 is the title, and `NN` gives the wished Handle. The statuses map as follows: `resolved` to resolved; `wontfix` to out-of-scope with its `## Out of scope` line as `reason`; absent, `claimed` and the triage roles to open. `## Answer` becomes `## Resolution`, and `## Comments` stays. Every violation 114 names is one.
- **The contract**: `scratch` in the `dialect` enum of `tools/wayfinder/src/main/resources/openapi.yaml`, and its mapping in the operation's description beside `frontmatter`'s.
- **`architecture/README.md`**: the `at-wayfinder` line, which today says `--dialect scratch` "follows", says what it does.

Tests, through `CliHarness` in a scratch Workspace (114 items 15 and 16):

- An invented fixture in `tools/wayfinder/src/test/resources/fixtures/scratch/`, copied into each test's scratch Workspace as `.scratch/<effort>/`.
- A test class of its own beside `ImportCliTest`, covering each rule positively and refused with exit 5, `files: [{source, violations}]` and nothing written. It also covers `--title` and a missing title, `--dry-run`, the `--format md` tables, and `at-roadmap lint` clean afterwards.
- In `ImportCliTest`, the assertion that `--dialect scratch` exits 2 becomes one that an unknown dialect does; all its other tests stay green after the refactoring.

Generic and codebase-agnostic: the fixture names nothing of this repository.

## History

- 2026-11-26T11:45:42.756658800Z r1 agent:meta — created
- 2026-11-26T11:46:08.080436200Z r2 agent:meta — moved after T-0047
- 2026-11-26T13:01:01.170405400Z r3 agent:meta — updated description
- 2026-11-27T13:18:41.467963500Z r4 agent:author — updated description, inputs
- 2026-12-01T08:06:29.293068300Z r5 agent:meta — updated description, inputs, outputs
- 2026-12-01T08:13:49.604787900Z r6 agent:coder [open → in-progress] — started
- 2026-12-01T08:15:15.741455400Z agent:coder — Dialect seam (FrontmatterDialect, ScratchDialect, domain ScratchTicket), MapBody notes stop at the first heading, reasons from Out of scope, contract updated; fixture and tests not yet written.
- 2026-12-01T08:15:17.558177500Z r7 agent:coder [in-progress → open] — blocker raised: TICKET-0114 item 12 keeps a wontfix ticket's line verbatim in the map's ## Out of scope, but at-roadmap show (Maps.show) appends a generated line for every out-of-scope ticket from its reason, so show would list it twice. Should at-wayfinder (a) drop the ticket's line from ## Out of scope, as Decisions so far is dropped, keeping lines that link no ticket (recommended); (b) keep it and accept the duplicate; or (c) should at-roadmap show skip tickets already linked there (a change to at-roadmap)?
- 2026-12-01T08:32:14.031900000Z r8 human:tsbo — blocker B1 resolved: (a), decided in TICKET-0115 (Ruled-out lines in the scratch import): drop each line of the map's ## Out of scope that links a ticket of the batch, after taking its reason; keep every other line as written.
- 2026-12-01T08:32:26.068440900Z r9 agent:meta — updated inputs
- 2026-12-01T08:32:29.684997100Z r10 agent:coder [open → in-progress] — started
- 2026-12-01T08:37:49.233742000Z agent:coder — Out of scope ticket lines dropped per TICKET-0115; scratch fixture and ImportScratchCliTest (30 tests) added, ImportCliTest's dialect test now refuses an unknown dialect; README and tools/CLAUDE.md updated; mvn verify green; --format md checked on a real run.
- 2026-12-01T08:37:52.283739100Z r11 agent:coder [in-progress → in-review] — finished: at-wayfinder import --dialect scratch reads upstream's .scratch tracker behind a Dialect seam shared with frontmatter; beyond the outputs, review ImportChart, the new Dialect/FrontmatterDialect/ScratchDialect/ScratchTicket, MapBody.parse (notes now stop at the first heading of any level), Decisions.without, two reworded frontmatter violations (closed to resolved) and the driver message, tools/CLAUDE.md and the fixture.; waiting for review
- 2026-12-01T08:46:25.401639700Z r12 human:tsbo [in-review → done] — approved in REVIEW-0060
