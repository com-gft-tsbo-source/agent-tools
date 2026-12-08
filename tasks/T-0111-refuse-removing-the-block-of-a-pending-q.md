---
id: T-01M9AHQCA7ZBHQM7FTZJKNT831
handle: T-0111
type: task
title: Refuse removing the block of a pending Quality check
status: draft
revision: 1
created: 2026-12-08T10:03:27.967230400Z
updated: 2026-12-08T10:03:27.967230400Z
author: agent:meta
refs:
  - id: T-01M96HAYQMS2YNEMNNKERDQFRS
    rel: depends-on
    handle: T-0108
group: p5
role: coder
template: work-on-task
review: human
inputs:
  - name: review
    glob: architecture/roadmap/reviews/phase-5-review.md
  - name: phase
    glob: architecture/roadmap/phase-5-stages-and-dialogues.md
  - name: detailing
    glob: roadmap/ticket/TICKET-{0143,0144,0145}-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0142-*.md
  - name: decisions
    glob: roadmap/ticket/TICKET-{0033,0121,0132}-*.md
outputs:
  - path: tools/task/src/test/java/com/gft/tsbo/agenttools/task/QualityCheckBlockCliTest.java
  - path: tools/task/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Fix finding 1 of the P5 review (input `review`), decided by the human on 2026-12-08 as 'fix in P5', refusing the update.

1. `at-task update` with `quality-check: null` on a Task in `open · quality-check` (a pending Quality check after Execute) is refused with exit 5, and the message says the block can be removed once the check has run. Today `Planning.setQualityCheck` removes the block and keeps `stage: quality-check`, so `next` hands the Task out, `at-template render --task` fails with "No template 'null'" and `finish` is a Failed Run. Every other update of the block keeps its current behaviour; a merge that keeps a `template` stays allowed.
2. `at-task lint` reports a Task storing `stage: quality-check` without a `quality-check` block (a hand edit), as it reports other off-rule Stages; say whether the next write repairs it or it stays an error.
3. Add the tests Done when 1 lacks: the Preflight's `always` inherited from a Group's defaults and from a Loop's block, in `QualityCheckBlockCliTest`.

Work test-first: a failing CLI test for each item first. `at-task update --help` and the task contract name the refusal. Run `mvn verify`.

## History

- 2026-12-08T10:03:27.903878200Z r1 agent:meta create content — created
