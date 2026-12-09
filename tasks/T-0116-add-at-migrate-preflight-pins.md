---
id: T-01M9D45AF65Q6FZT3GM8KM9YPR
handle: T-0116
type: task
title: Add at-migrate preflight-pins
status: draft
revision: 1
created: 2026-12-09T10:04:08.057980800Z
updated: 2026-12-09T10:04:08.057980800Z
author: agent:meta
refs:
  - id: T-01M9D44TS439GX3Y8K9DC4MZWG
    rel: depends-on
    handle: T-0115
group: p5b
role: coder
template: work-on-task
review: human
labels: []
inputs:
  - name: phase
    glob: architecture/roadmap/phase-5b-reference-native-preflight-pins.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0151-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0149-*.md
  - name: legacy
    glob: roadmap/ticket/TICKET-0150-*.md
  - name: pin
    glob: roadmap/ticket/TICKET-0129-*.md
  - name: proposal
    glob: architecture/impact-handling/I0-reference-and-preflight-pinning.md
  - name: baseline
    glob: architecture/roadmap/reviews/phase-5b-baseline.md
outputs:
  - path: tools/migrate/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Deliverable 4 of the phase file (input `phase`): the Tool `migrate` with the human command `at-migrate preflight-pins`, [Reference-native Preflight Pins](roadmap/ticket/TICKET-0149-reference-native-preflight-pins.md) (input `decision`) items 13 to 16, as [Detailing P5b](roadmap/ticket/TICKET-0151-detailing-p5b.md) (input `detailing`) pins down. The proposal I0 (input `proposal`, "Migration protocol") is input, not truth.

- A new module `tools/migrate` as `tools/CLAUDE.md` "Adding a Tool" says, with its own `openapi.yaml` and derived CLI, exposed as `at-migrate`; `preflight-pins` is a human command. It depends on the `task` module and writes every Task through `at-task`'s code (revision check, History), never through files of its own.
- It takes over the old stale check that the last Task kept in `at-task` and reads the legacy field `preflight-pin` ([Detailing T-0071: the Preflight Pin](roadmap/ticket/TICKET-0129-detailing-t-0071-the-preflight-pin.md), input `pin`, says what it holds).
- The mapping of item 15, the conservative cases included; no Pin is ever raised to a current revision. The History line `migrate` of class `lifecycle`; `preflight-validation.revision` keeps the old value.
- A dry run by default, `--apply` writes, `--report <file>` written before the first write with each Task's legacy block verbatim (the backup), each Task's verdict before and after, the conservative cases, the Tasks with a pending Quality check and the files with U+FFFD; `--apply` fails a Task whose verdicts differ outside a documented conservative case, re-checks every migrated Task and reindexes. Idempotent; an interrupted run is completed by running it again, without duplicate refs. The body and every field it does not own stay byte-identical.
- Now `lint` reports a Task that still has `preflight-pin` as an error and `next` and `start` refuse it (exit 5), both naming `at-migrate preflight-pins` ([The legacy Preflight Pin while P5b is built](roadmap/ticket/TICKET-0150-the-legacy-preflight-pin-while-p5b-is-bu.md), input `legacy`, item 1); the field stays in the schema.

Tests, end to end in scratch Workspaces: the old and new agreement on one legacy fixture (the phase file's 'Done when' item 2: the report's verdicts before and after agree outside the documented conservative cases), each conservative case, dry run changes nothing, the report's content, an interrupted run completed, a repeated run changing nothing, byte-identical bodies and other fields (a file with U+FFFD among them), a pending Quality check untouched, the `lint` error and the refusals. Check README's `at-migrate` row in `architecture/README.md` against the command.

## History

- 2026-12-09T10:04:08.009878200Z r1 agent:meta create content — created
