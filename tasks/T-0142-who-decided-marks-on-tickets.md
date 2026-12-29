---
id: T-01MB139307KR73E6A84YNDDKH8
handle: T-0142
type: task
title: 'Who decided: marks on tickets'
status: draft
revision: 1
created: 2026-12-29T14:29:13.355808390Z
updated: 2026-12-29T14:29:13.355808390Z
author: agent:meta
refs:
  - id: T-01MB138ZAFKRFVN83NW08BSSNR
    rel: depends-on
    handle: T-0141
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
  - name: detail-kind
    glob: roadmap/ticket/TICKET-0116-*.md
outputs:
  - path: types/ticket.schema.json
  - path: tools/roadmap/src/main/resources/openapi.yaml
  - path: architecture/README.md
  - path: docs/agents/issue-tracker.md
rework: 0
attempts: 0
blockers: []
---
Record on tickets who decided and in which kind of session (`decision` item 9). The rules are [Interaction Modes](roadmap/ticket/TICKET-0183-interaction-modes.md) (input `modes`) and [Interaction Modes in the Tools](roadmap/ticket/TICKET-0184-interaction-modes-in-the-tools.md) (input `decision`); [Detailing P6b](roadmap/ticket/TICKET-0185-detailing-p6b.md) (input `detailing`) says what the Tasks around it do.

- `at-roadmap ticket resolve --session grilling|detailing` writes the field `session` of a Detail ticket and is refused on any other kind.
- `lint` warns when a Detail ticket that has `session` has a numbered item in its Resolution that does not end in `[user]` or `[agent]`; older Detail tickets without the field are not reported.
- `ticket resolve --decided-by agent` writes the field `decided-by` of a decision ticket and is refused on a Detail ticket; `at-roadmap show` marks the ticket "(decided by the Agent)" in Decisions so far, `ticket show` prints it, and `list --filter 'decided-by = agent'` finds it.

Builds on the kind `detail` (input `detail-kind`). Tests: `CliHarness` tests for the fields, the refusals, the `lint` warning, `show` and the filter. `types/ticket.schema.json`, the help texts, README's `roadmap` row, `docs/agents/issue-tracker.md` and the template it comes from in `plugins/core/skills/setup-matt-pocock-skills/` follow (with its `ADAPTATIONS.md` and `scripts/skills/refresh.sh`).

## History

- 2026-12-29T14:29:13.306463093Z r1 agent:meta create content — created
