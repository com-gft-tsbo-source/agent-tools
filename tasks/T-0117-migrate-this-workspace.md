---
id: T-01M9D45GW57KJ52PKCJ2NJAJJ1
handle: T-0117
type: task
title: Migrate this Workspace
status: draft
revision: 1
created: 2026-12-09T10:04:14.618637400Z
updated: 2026-12-09T10:04:14.618637400Z
author: agent:meta
refs:
  - id: T-01M9D45AF65Q6FZT3GM8KM9YPR
    rel: depends-on
    handle: T-0116
group: p5b
role: meta
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: phase
    glob: architecture/roadmap/phase-5b-reference-native-preflight-pins.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0151-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0149-*.md
  - name: legacy
    glob: roadmap/ticket/TICKET-0150-*.md
  - name: baseline
    glob: architecture/roadmap/reviews/phase-5b-baseline.md
outputs:
  - path: architecture/roadmap/reviews/phase-5b-migration-report.md
rework: 0
attempts: 0
blockers: []
---
Deliverable 5 of the phase file (input `phase`): this Workspace's Tasks are migrated with `at-migrate preflight-pins`, as [Detailing P5b](roadmap/ticket/TICKET-0151-detailing-p5b.md) (input `detailing`) pins down. `at-migrate preflight-pins` is a human command, so you do not run it yourself:

1. Ask the human to run the dry run, `! dist/bin/at-migrate preflight-pins --report architecture/roadmap/reviews/phase-5b-migration-report.md`, and wait.
2. Check the report against the baseline's inventory (input `baseline`): every Task with `preflight-pin` is in it, each verdict before and after, the conservative cases with their reason, the Tasks with a pending Quality check, and the files with U+FFFD (the errand [Replacement characters from another clone](roadmap/ticket/TICKET-0148-replacement-characters-from-another-clon.md), open, is named here only). Name in a log entry what you checked; ask the human by Blocker if anything is unexpected.
3. Ask the human to run `! dist/bin/at-migrate preflight-pins --apply --report architecture/roadmap/reviews/phase-5b-migration-report.md`, and wait.
4. Check that no Task keeps `preflight-pin` (`dist/bin/at-task lint`, a search of `tasks/`), that only the owned fields changed (`git diff --stat tasks/` and a look at a few Tasks), and that `dist/bin/at-task next` still hands out what it did before. A second dry run changes nothing.

The report stays committed: it is the backup of the legacy blocks.

## History

- 2026-12-09T10:04:14.557952400Z r1 agent:meta create content — created
