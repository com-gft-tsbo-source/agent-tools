---
id: T-01MB139B4BEC8FFXQV2ZRNM0FV
handle: T-0144
type: task
title: The next Group in at-prompt-runner next
status: draft
revision: 1
created: 2026-12-29T14:29:21.679183218Z
updated: 2026-12-29T14:29:21.679183218Z
author: agent:meta
refs:
  - id: T-01MB1396QCYXESQN52D6RZCB5D
    rel: depends-on
    handle: T-0143
group: p6b
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-6b-interaction-modes.md
  - name: modes
    glob: roadmap/ticket/TICKET-0183-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0184-*.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0185-*.md
  - name: one-next
    glob: roadmap/ticket/TICKET-0117-*.md
  - name: next-order
    glob: roadmap/ticket/TICKET-0169-*.md
  - name: adr
    id: ADR-0012
outputs:
  - path: tools/prompt-runner/src/main/resources/openapi.yaml
  - path: architecture/README.md
  - path: CLAUDE.md
rework: 0
attempts: 0
blockers: []
---
Show the next Group of the Transformation Plan (`modes` item 11, `decision` items 12 and 13). The rules are [Interaction Modes](roadmap/ticket/TICKET-0183-interaction-modes.md) (input `modes`) and [Interaction Modes in the Tools](roadmap/ticket/TICKET-0184-interaction-modes-in-the-tools.md) (input `decision`); [Detailing P6b](roadmap/ticket/TICKET-0185-detailing-p6b.md) (input `detailing`) says what the Tasks around it do.

- Once the Task List is empty, before the rest of the Map's frontier and the Map, `at-prompt-runner next` hands out the first `### <key>: <title>` under `## Groups` of the approved Transformation Plan whose key is not in the Task List: kind `group`, `handle` the key, `title`, `driver: agent`, `reason`, `plan`; exit 0. Without an approved Plan, or with every Group created, the step is skipped. A disabled Group counts as created.
- The Plan is read through `at-doc` in-process, never from its file.
- What a Plan says that the Tool cannot read (no section Groups, a heading of another form, two approved Plans) is a point for this Task's Preflight.
- The order becomes that of `decision` item 12; the inputs `one-next` and `next-order` hold the rest of it.
- ADR-0012 (input `adr`) gets the successor of item 13. When the code is done, raise one Blocker asking the human for `! dist/bin/at-doc supersede ADR-0012 --revision <n>`; then edit the draft (only the paragraph on handing out across the stores changes: the principle stays, the exact order is left to the tickets, linked), record it with `at-doc revise`, check it with `at-doc lint` and `at-doc submit` it. The human approves it after this Task's review.

Tests: use-case tests of the order and `CliHarness` tests in a scratch Workspace: a Plan with an uncreated Group beside open tickets, no Plan, a draft Plan, all Groups created. Help texts and README's `prompt-runner` row follow; `tools/CLAUDE.md` and the paragraph "What comes next" of `CLAUDE.md` name the new item.

## History

- 2026-12-29T14:29:21.623052568Z r1 agent:meta create content — created
