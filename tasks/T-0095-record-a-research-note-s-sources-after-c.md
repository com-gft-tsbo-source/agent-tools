---
id: T-01M906QVMN3E91PEKN7VJJEEYH
handle: T-0095
type: task
title: Record a Research Note's sources after create
status: draft
revision: 1
created: 2026-12-04T09:39:05.013681300Z
updated: 2026-12-04T09:39:05.013681300Z
author: agent:meta
refs:
  - id: T-01M906QR8ZMQTXJ3PT8N0MNB1C
    rel: depends-on
    handle: T-0094
group: p4
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-4-tool-fixes-and-ticket-prompts.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0139-*.md
  - name: ticket
    glob: roadmap/ticket/TICKET-0102-*.md
  - name: note
    glob: roadmap/ticket/TICKET-0101-*.md
outputs:
  - path: tools/doc/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Build [Sources after create](roadmap/ticket/TICKET-0102-sources-after-create.md) as the human decides it: a research subagent creates its Research Note before it knows a source and records sources as it finds them. The Task names the ticket by input glob (input `ticket`) and so waits on it by itself until the human has decided it; its resolution then sends the Task to its Preflight, which settles the tests with the human. Today `create` refuses a Note without a source (`minItems: 1`), see [Detailing the Research Note](roadmap/ticket/TICKET-0101-detailing-the-research-note.md) (input `note`).

## History

- 2026-12-04T09:39:04.957743100Z r1 agent:meta create content — created
