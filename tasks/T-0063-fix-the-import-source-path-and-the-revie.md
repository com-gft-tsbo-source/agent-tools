---
id: T-01M8RTY9YZF3PPXXGBG8NGQTQ3
handle: T-0063
type: task
title: Fix the import source path and the review submit hint
status: open
revision: 1
created: 2026-12-01T12:58:12.339858300Z
updated: 2026-12-01T12:58:12.339858300Z
author: agent:meta
refs:
  - id: T-01M841Q4AASJHCHGG6QWCC6QE9
    rel: depends-on
    handle: T-0048
group: p2b
role: coder
template: work-on-task
inputs:
  - name: this
    glob: roadmap/ticket/TICKET-0118-*.md
  - name: review
    glob: architecture/roadmap/reviews/phase-2b-review.md
  - name: roadmap-import
    glob: roadmap/ticket/TICKET-0099-*.md
  - name: wayfinder-import
    glob: roadmap/ticket/TICKET-0100-*.md
  - name: pins
    glob: roadmap/ticket/TICKET-0083-*.md
  - name: pin-check
    glob: roadmap/ticket/TICKET-0086-*.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
outputs:
  - path: tools/wayfinder/src/main/java/com/gft/tsbo/agenttools/wayfinder/usecase/ImportChart.java
  - path: tools/wayfinder/src/main/resources/openapi.yaml
  - path: tools/wayfinder/src/test/java/com/gft/tsbo/agenttools/wayfinder/ImportCliTest.java
  - path: tools/task/src/main/java/com/gft/tsbo/agenttools/task/usecase/Transitions.java
  - path: tools/task/src/test/java/com/gft/tsbo/agenttools/task/TaskCliTest.java
  - path: tools/doc/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Fix findings 3 and 4 of the [P2b review](architecture/roadmap/reviews/phase-2b-review.md), as [Detailing the P2b closing](roadmap/ticket/TICKET-0118-detailing-the-p2b-closing.md) item 3 decides (input `this`).

1. **The import source** (finding 3): `at-wayfinder import` writes the source of each History line "imported from …", of the Map and of each ticket (`ImportChart`), relative to the Workspace when the file lies in it, else as an absolute path; today it is relative to the caller's working directory, so a run from the repo with `--workspace ws2` writes "imported from ../../AppData/…". Remove the hard line break in `import --help` (`tools/wayfinder/src/main/resources/openapi.yaml`, "…NNN-slug.md" / "with id …"). Test first in wayfinder's `ImportCliTest`: an import run with `--workspace` from outside the Workspace, one source inside the Workspace (relative History) and one outside (absolute History).
2. **The review submit hint** (finding 4): `at-task review submit` on a draft report (`Transitions.java`) answers "submit it first: at-review submit R --revision n" instead of pointing to `at-doc submit`, which skips the Pin check that [Pinning what a ref was read at](roadmap/ticket/TICKET-0083-pinning-what-a-ref-was-read-at.md) and [Detailing the review submit Pin check](roadmap/ticket/TICKET-0086-detailing-the-review-submit-pin-check.md) place before the submit. Test first in `TaskCliTest` (the hint's wording). In `at-review create --help` (`tools/doc/src/main/resources/openapi.yaml`) "Writes a reviews ref to the Task (as given)" becomes "Writes a reviews ref to the Task, pinned at the revision it read".

Nothing else changes. Branch `p2b/review-fixes`.

## History

- 2026-12-01T12:58:12.298932100Z r1 agent:meta — created
