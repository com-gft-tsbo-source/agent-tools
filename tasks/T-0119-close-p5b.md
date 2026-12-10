---
id: T-01M9D461SHN8ME3Z9RQEZ8SS1H
handle: T-0119
type: task
title: Close P5b
status: draft
revision: 2
created: 2026-12-09T10:04:31.949534600Z
updated: 2026-12-10T08:19:29.740748100Z
author: agent:meta
refs:
  - id: T-01M9D45QFAV1M0FHKZFE62NH61
    rel: depends-on
    handle: T-0118
  - id: T-01M9FGJ4XYH8N5WBRS8NNQBNKN
    rel: depends-on
    handle: T-0120
group: p5b
role: meta
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: method
    glob: roadmap/ticket/TICKET-{0070,0073}-*.md
  - name: detail
    glob: roadmap/ticket/TICKET-0151-*.md
  - name: phase
    glob: architecture/roadmap/phase-5b-reference-native-preflight-pins.md
  - name: review
    glob: architecture/roadmap/reviews/phase-5b-review.md
  - name: next-phase
    glob: architecture/roadmap/phase-6-the-new-tools.md
  - name: readme
    glob: architecture/README.md
  - name: context
    glob: CONTEXT.md
  - name: claude
    glob: '{CLAUDE.md,tools/CLAUDE.md}'
outputs:
  - path: architecture/roadmap/phase-5b-reference-native-preflight-pins.md
  - path: architecture/roadmap/reviews/phase-5b-review.md
  - path: CLAUDE.md
  - path: architecture/VISION.md
rework: 0
attempts: 0
blockers: []
---
Close P5b as [Reviewing a phase](roadmap/ticket/TICKET-0070-reviewing-a-phase.md) decides (input `method`), after the human's Review Report on the P5b review Task decided each finding of `architecture/roadmap/reviews/phase-5b-review.md` (input `review`); that acceptance is the proposal I0's criterion 8, "Human accepts I0" ([Reference-native Preflight Pins](roadmap/ticket/TICKET-0149-reference-native-preflight-pins.md) item 4).

1. Carry out each finding decided 'fix in P5b' that needs no code, or ask the human by Blocker for a Task where it does. Check every changed help text against `--help`.
2. Each deferred finding gets its ticket on `MAP-0001`, open, and is named under "To add detail" of the phase file it goes to (P6: input `next-phase`). Open tickets are never named by input glob.
3. Rewrite each Decision line of the review file in the form of the P5 review: outcome and where it was settled.
4. The phase file (input `phase`) gets its Status line: done and reviewed, with the date, the fixed findings, the deferred ones with their tickets, the accepted choices, and the Tasks and tickets added after the Detailing.
5. `CLAUDE.md`'s State line and VISION's phase table say P5b is done. Name in the finish summary that the fog patch "Impact handling (proposal I1–I7)" on `MAP-0001` can now be charted (0149 item 5), and that [Replacement characters from another clone](roadmap/ticket/TICKET-0148-replacement-characters-from-another-clon.md) stays a prerequisite of detailing P6 (T-0110).

## History

- 2026-12-09T10:04:31.887575700Z r1 agent:meta create content — created
- 2026-12-10T08:19:29.739747700Z r2 agent:meta update content {depends-on} — updated
