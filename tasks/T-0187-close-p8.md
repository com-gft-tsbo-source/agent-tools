---
id: T-01MB6B40R2AW6ATM4ZWQEE50BW
handle: T-0187
type: task
title: Close P8
status: draft
revision: 2
created: 2026-12-31T15:22:27.973407458Z
updated: 2027-01-01T21:01:28.820133267Z
author: agent:meta
refs:
  - id: T-01MB6B2K8QYNYRGWPFXFS8PNNG
    rel: depends-on
    handle: T-0172
  - id: T-01MB6B2P468AD38AHPR1SF819P
    rel: depends-on
    handle: T-0173
  - id: T-01MB6B2S7AWVNYVH0GMMQN4A49
    rel: depends-on
    handle: T-0174
  - id: T-01MB6B2W9NNC68AYCAHBSAEBWR
    rel: depends-on
    handle: T-0175
  - id: T-01MB6B2ZAQM1GMSTK5XA9BSSVZ
    rel: depends-on
    handle: T-0176
  - id: T-01MB6B3254ZYA2FHRQ7Z0428GN
    rel: depends-on
    handle: T-0177
  - id: T-01MB6B355PS1FPQATH3C4BQH3W
    rel: depends-on
    handle: T-0178
  - id: T-01MB6B38BZF15YFZ09HQ5MBKV5
    rel: depends-on
    handle: T-0179
  - id: T-01MB6B3BB608566BAKYC6DPX4W
    rel: depends-on
    handle: T-0180
  - id: T-01MB6B3EKQABDJ1JNY27GZMWP0
    rel: depends-on
    handle: T-0181
  - id: T-01MB6B3HDAVBDEQY9VB615V8EW
    rel: depends-on
    handle: T-0182
  - id: T-01MB6B3M6N5368A0ECVTZS21AD
    rel: depends-on
    handle: T-0183
  - id: T-01MB6B3Q5D6FEB78SR6TVKRBAF
    rel: depends-on
    handle: T-0184
  - id: T-01MB6B3SWSSJH97Q3DJBRMAZG8
    rel: depends-on
    handle: T-0185
  - id: T-01MB6B3WXFM58E69DM72XT9QSR
    rel: depends-on
    handle: T-0186
  - id: T-01MB9GWT84SSWS6SZHDSNPQ7QR
    rel: depends-on
    handle: T-0190
  - id: T-01MB9GWXT0K22KZG31ZWMK74Z6
    rel: depends-on
    handle: T-0191
group: p8
role: meta
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: phase
    glob: architecture/roadmap/phase-8-analysis-at-scale-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0214-*.md
  - name: method
    glob: roadmap/ticket/TICKET-{0070,0073,0208}-*.md
  - name: review
    glob: architecture/roadmap/reviews/phase-8-*.md
  - name: readme
    glob: architecture/README.md
  - name: context
    glob: CONTEXT.md
  - name: vision
    glob: architecture/VISION.md
  - name: map
    glob: roadmap/map/MAP-0001-*.md
outputs:
  - path: architecture/roadmap/phase-8-analysis-at-scale-tools.md
  - path: architecture/roadmap/reviews/phase-8-review.md
  - path: architecture/VISION.md
  - path: CLAUDE.md
task-type: group-close
rework: 0
attempts: 0
blockers: []
---
Close P8 by the procedure of [The review and the closing of a Group as special Tasks](roadmap/ticket/TICKET-0208-the-review-and-the-closing-of-a-group-as.md) item 3 (input `method`), which amends [Reviewing a phase](roadmap/ticket/TICKET-0070-reviewing-a-phase.md) and [Closing P2](roadmap/ticket/TICKET-0073-closing-p2.md), with the outcomes of the findings in the review (input `review`). No code changes.

1. Check that every fix Task the review created is `done`.
2. Carry out the findings left to the closing.
3. Fill the Decision lines of the review file with what was done and where, without touching the reviewer's verdicts; what came later goes under "After the review".
4. Hand each deferred finding and each open ticket to a later phase file.
5. Record who decided what, the human or an Agent, and keep the two apart.
6. This repository's own steps: the Status line and what was settled while building in P8's phase file, VISION's P8 row, the State line of `CLAUDE.md`, a line on MAP-0001 through `at-roadmap log`.
7. Put the steps only the human may take into one Blocker at the end.

This Task details no other Group: `at-prompt-runner next` shows the next one.

Checks: `at-task lint`, `at-roadmap lint` and `at-doc lint` without errors, `at-template lint --dir prompts` and `scripts/skills/check.sh` pass, and every relative link written resolves.

## History

- 2026-12-31T15:22:27.924017066Z r1 agent:meta create content — created
- 2027-01-01T21:01:28.819483596Z r2 agent:wayfinder update content {depends-on} — updated
