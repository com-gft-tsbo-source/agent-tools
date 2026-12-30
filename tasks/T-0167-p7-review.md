---
id: T-01MB46VARQEM8XFZYMB6MPNR62
handle: T-0167
type: task
title: P7 review
status: draft
revision: 1
created: 2026-12-30T19:29:20.154918027Z
updated: 2026-12-30T19:29:20.154918027Z
author: agent:meta
refs:
  - id: T-01MB46V78C8D2A1Y169R9S0GEV
    rel: depends-on
    handle: T-0166
group: p7
role: reviewer
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: phase
    glob: architecture/roadmap/phase-7-orchestration-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0198-*.md
  - name: t0197
    glob: roadmap/ticket/TICKET-0197-*.md
  - name: method
    glob: roadmap/ticket/TICKET-{0070,0073}-*.md
  - name: example
    glob: architecture/roadmap/reviews/phase-6b-review.md
  - name: readme
    glob: architecture/README.md
  - name: context
    glob: CONTEXT.md
  - name: map
    glob: roadmap/map/MAP-0001-*.md
outputs:
  - path: architecture/roadmap/reviews/phase-7-review.md
task-type: group-review
rework: 0
attempts: 0
blockers: []
---
Review P7 as [TICKET-0070](roadmap/ticket/TICKET-0070-reviewing-a-phase.md) decides, amended by [TICKET-0073](roadmap/ticket/TICKET-0073-closing-p2.md) (input `method`), into `architecture/roadmap/reviews/phase-7-review.md`, in the form of the P6b review (input `example`): each item of 'Done when' in the phase file with a verdict and evidence, the build, the drift between the documents and the code, the open tickets with a proposed phase, the Tasks of the Group, and the findings, each with a proposed outcome for the human. Cover every Task of the Group and every ticket resolved while building.

Two items need the human: the check of the launchers on Windows with the commands from the finish summary of 'The launchers', and what they saw in the first Task completed without them. Ask for both at the start.

## History

- 2026-12-30T19:29:20.106629665Z r1 agent:meta create content — created
- 2026-12-30T22:45:54.877686752Z agent:coder log lifecycle — Done when 14: the human checked the launchers of T-0157 on Windows on 2026-12-30, on main after PR #282, and reported that every step worked as expected: launcher.cmd through Git Bash with non-ASCII text, a wildcard, --body @file and the exit code; the sh launcher with an unwritable TMPDIR; launcher.cmd without Git Bash; and, as CLAUDE.md warns, --body @file through bash from PowerShell fails
