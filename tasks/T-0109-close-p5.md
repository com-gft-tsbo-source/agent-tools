---
id: T-01M96HB29Q1YN5GFGRHFXPMH88
handle: T-0109
type: task
title: Close P5
status: draft
revision: 3
created: 2026-12-06T20:39:46.747580159Z
updated: 2026-12-08T10:03:41.172184500Z
author: agent:meta
refs:
  - id: T-01M96HAYQMS2YNEMNNKERDQFRS
    rel: depends-on
    handle: T-0108
  - id: T-01M9AHQCA7ZBHQM7FTZJKNT831
    rel: depends-on
    handle: T-0111
group: p5
role: meta
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: method
    glob: roadmap/ticket/TICKET-{0070,0073}-*.md
  - name: phase
    glob: architecture/roadmap/phase-5-stages-and-dialogues.md
  - name: review
    glob: architecture/roadmap/reviews/phase-5-review.md
  - name: next-phase
    glob: architecture/roadmap/phase-6-the-new-tools.md
  - name: later-phase
    glob: architecture/roadmap/phase-9-prompts-and-running-agents.md
  - name: readme
    glob: architecture/README.md
  - name: context
    glob: CONTEXT.md
  - name: claude
    glob: '{CLAUDE.md,tools/CLAUDE.md}'
  - name: contract
    glob: tools/template/src/main/resources/openapi.yaml
outputs:
  - path: architecture/roadmap/phase-5-stages-and-dialogues.md
  - path: architecture/roadmap/reviews/phase-5-review.md
  - path: architecture/README.md
  - path: CONTEXT.md
  - path: CLAUDE.md
  - path: tools/CLAUDE.md
  - path: tools/template/src/main/resources/openapi.yaml
  - path: architecture/VISION.md
rework: 0
attempts: 0
blockers: []
---
Close P5 as [Reviewing a phase](roadmap/ticket/TICKET-0070-reviewing-a-phase.md) decides (input `method`), after the human's Review Report on the P5 review Task decided each finding of `architecture/roadmap/reviews/phase-5-review.md` (input `review`):

1. Carry out each finding decided 'fix in P5' that needs no code, or ask the human by Blocker for a Task where it does; finding 1, a defect of `at-task update`, is fixed in T-0111. The docs fixes are folded in here:
   - finding 3: the `--task` description of the template contract (`tools/template/src/main/resources/openapi.yaml`) names the `awaiting-human` case (`dialogue/consult`, `consulted`); README's `template` row names the Quality-check pick, `--stage` and `dialogue/consult` for an `awaiting-human` Task; `tools/CLAUDE.md`'s `tools/template` line names the Quality check and `awaiting-human` beside the Preflight and Execute;
   - finding 4: `CONTEXT.md`'s Ready Task covers an `in-review` or `done` Task with a pending manual Quality check, as `next --help` says;
   - finding 5: TICKET-0146 is named under "To add detail" in the phase file of the phase the human picks for it (P9, `phase-9-prompts-and-running-agents.md`, unless finding 2 decides earlier);
   - finding 7: `CLAUDE.md` lists the Agent Commands `consult`, `dialogue` and `resume`, and says that "Work on T-NNNN" renders `dialogue/consult` for an `awaiting-human` Task and that `waiting-for-human` also lists such Tasks;
   - finding 8: README's layout line reads `prompts/[<dir>/]<name>.md`.
   Check every changed help text against `--help`; since the template contract changes, run `mvn verify`.
   Name each deferred finding and open ticket in the phase file it goes to (e.g. input `next-phase`). Rewrite each Decision line of the review file in the form of the P4 review, outcome and where it was settled (e.g. `Decision: fix in P5, done in T-0109.`), keeping the outcome the human accepted. Finding 17's line records that the human's `at-doc reindex` on 2026-12-08 left `at-doc lint` with 0 errors.
2. The phase file (input `phase`) gets its Status line: done and reviewed, with the date, and the Tasks and tickets added after the Detailing (TICKET-0144, TICKET-0145, and the fix Task T-0111).
3. `CLAUDE.md`'s State line and VISION's phase table say P5 is done.

## History

- 2026-12-06T20:39:46.700271891Z r1 agent:meta create content — created
- 2026-12-08T10:00:35.587000300Z r2 agent:reviewer update content {description, inputs, outputs} — updated
- 2026-12-08T10:03:41.172184500Z r3 agent:meta update content {description, inputs, outputs, depends-on} — updated
