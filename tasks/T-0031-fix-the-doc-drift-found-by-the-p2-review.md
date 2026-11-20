---
id: T-01M7WEHAERRVGM1EXFBGTYNB0H
handle: T-0031
type: task
title: Fix the doc drift found by the P2 review
status: open
revision: 1
created: 2026-11-20T12:22:39.848398000Z
updated: 2026-11-20T12:22:39.848398000Z
author: agent:meta
refs:
  - id: T-01M75EDED889TJS6PYN1ATKPAT
    rel: depends-on
group: p2
role: meta
template: work-on-task
review: human
inputs:
  - name: review
    glob: architecture/roadmap/reviews/phase-2-review.md
  - name: phase
    glob: architecture/roadmap/phase-2-specs-and-documents.md
  - name: tickets
    glob: architecture/roadmap/tickets/*.md
outputs:
  - path: architecture/roadmap/phase-2-specs-and-documents.md
  - path: CONTEXT.md
  - path: architecture/README.md
rework: 0
attempts: 0
blockers: []
---
Outline: detail it with "Detail" before it is worked on. Fix findings 11, 12, 13, 15 and 16 of the P2 review (`architecture/roadmap/reviews/phase-2-review.md`); no code changes:

11. Phase file, Deliverable 6: replace the lazy-Brief rule for renders with the rule of tickets 039 and 064.
12. Phase file, Deliverable 10: name the commands that take filters and formats, and the flags that stay (tickets 049 item 7, 050 item 8).
13. Phase file, Deliverables 2-5 and Done when 3: three Executables, `at-review` without `import` but with `show`, `list`, `lint`, and the Review Report lint rules (053, 054, 065).
15. `CONTEXT.md`: a Workspace is not necessarily separate from the framework repository; add "Self-hosting Workspace".
16. `architecture/README.md` layout: `prompts/[<role>/]<name>.md` with `_partials/`, and the body skeletons in `types/`.

## History

- 2026-11-20T12:22:39.828258800Z agent:meta — created
