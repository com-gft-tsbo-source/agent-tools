---
id: T-01M7WEH8TXRPJJ7Q6YBJM0KBEJ
handle: T-0030
type: task
title: Fix the code findings of the P2 review
status: open
revision: 2
created: 2026-11-20T12:22:38.191667800Z
updated: 2026-11-20T12:38:49.574053600Z
author: agent:meta
refs:
  - id: T-01M75EDED889TJS6PYN1ATKPAT
    rel: depends-on
group: p2
role: coder
template: work-on-task
review: human
inputs:
  - name: review
    glob: architecture/roadmap/reviews/phase-2-review.md
  - name: phase
    glob: architecture/roadmap/phase-2-specs-and-documents.md
rework: 0
attempts: 0
blockers: []
---
Outline: detail it with "Detail" before it is worked on. Fix findings 1, 2, 3, 4, 7 and 8 of the P2 review (`architecture/roadmap/reviews/phase-2-review.md`) and one amendment by the human, test-first:

1. `--format jsonl` with `--fields` naming a list of objects prints that list instead of one summary per Document (`common/adapter/cli/Renderer.java#lines`).
2. `submit` and `approve` do not fill a missing evidence hash before their lint check (tickets 016 item 4, 031 item 2).
3. `at-doc create` silently drops unknown body keys; `at-task create` refuses them.
4. `at-spec list --type <type outside its subset>` gives the generic enum message, not the refusal form of ticket 065 item 1.
7. Doubled periods in rejection details and "is a adr" / "is a analysis".
8. No test for an invalid `x-merge` in a Workspace Finding Kind.

Amendment by the human: `at-review create --verdict approved` fills in the Review Report's body instead of leaving the skeleton empty, e.g. `## Summary` "All accepted.", `## Findings` and `## Requested changes` "None.". It is an exception to the phase file's rule that a skeleton gets only its title filled in; the Detail records it in a ticket and settles whether `--verdict changes-requested` gets text of its own.

## History

- 2026-11-20T12:22:38.169806600Z agent:meta — created
- 2026-11-20T12:38:49.574053600Z agent:meta — updated description
