---
id: T-01M9TANCZ24ZMF5K59DTE4ZWSQ
handle: T-0130
type: task
title: at-workspace init and status
status: draft
revision: 1
created: 2026-12-14T13:07:53.976127000Z
updated: 2026-12-14T13:07:53.976127000Z
author: agent:meta
refs:
  - id: T-01M9TAN6QQWTTPAAMSZTKEZZE8
    rel: depends-on
    handle: T-0129
group: p6
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-6-the-new-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0156-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0155-*.md
  - name: rescoping
    glob: roadmap/ticket/TICKET-0061-*.md
outputs:
  - path: tools/workspace/src/main/resources/openapi.yaml
  - path: architecture/README.md
rework: 0
attempts: 0
blockers: []
---
Deliverable 10 of the phase file (input `phase`): the Tool `workspace`, exposed as `at-workspace`, as [Re-scoping P3 and P5 to the Roadmap](roadmap/ticket/TICKET-0061-re-scoping-p3-and-p5-to-the-roadmap.md) (input `rescoping`) item 9 and [Detailing P6](roadmap/ticket/TICKET-0156-detailing-p6.md) (input `detailing`) items 5 and 6 decide.

- `init --kind <migration|creation|documentation>` in a directory without `.agent-tools/`: the config with `vars.kind`, the Transformation Brief skeleton (a `brief` Document, through `at-doc`'s use case), an architecture Map with its `target-adr` and `transformation-plan` tickets naming their templates by name (the templates come in P9), and a Group `analysis` with one Detail Task. An initialised Workspace is refused (exit 5), `--kind` is required.
- `status`: the Workspace root and kind, the Task List counts by status, what `next` would hand out (through the same use case), the open tickets and frontier size of the Workspace's Map, and the drift of the current Scan when there is one; `--format json` and `md`.
- A new Tool: module, contract, launcher and README's Tools row, as `tools/CLAUDE.md` says for adding a Tool. Tested on scratch directories.

## History

- 2026-12-14T13:07:53.915951700Z r1 agent:meta create content — created
