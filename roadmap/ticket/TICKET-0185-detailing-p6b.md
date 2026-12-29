---
id: TICKET-01MB13708DT6HEVWF4RXSRSEJE
handle: TICKET-0185
type: ticket
title: Detailing P6b
status: resolved
revision: 4
created: 2026-12-29T14:28:05.008417463Z
updated: 2026-12-29T14:31:21.489772378Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01MB11TTR21NY39YYHSMY6AF4D
    rel: details
    handle: TICKET-0183
  - id: TICKET-01MB136VH736HVNZFVGG5B98CH
    rel: details
    handle: TICKET-0184
kind: detail
tasks:
  - T-0139
  - T-0140
  - T-0141
  - T-0142
  - T-0143
  - T-0144
  - T-0145
  - T-0146
  - T-0147
  - T-0148
  - T-0149
  - T-0136
  - T-0138
gist: 'Detailing P6b: T-0139 to T-0149 in Group p6b, one chain (mode in at-task, approval
  and review by mode, marks on Tasks, marks on tickets, next --group, next Group with
  ADR-0012''s successor, `detailing` and the Prompts by mode, `review-task`, CLAUDE.md,
  review, close); Detail P7 waits for the closing; p6b itself is worked with the human.'
resolved: 2026-12-29T14:31:21.480832106Z
---
# Detailing P6b

## Question

How the Tasks of P6b (Interaction Modes) are cut and ordered, what each reads, and how the points below the decisions are pinned down.

## Resolution

Grilled with the human on 2026-12-29 in T-0138 (Detail P6b, its History holds the rounds). Pins down the implementation of [Interaction Modes](TICKET-0183-interaction-modes.md) and [Interaction Modes in the Tools](TICKET-0184-interaction-modes-in-the-tools.md), without amending them.

1. **The Tasks of Group `p6b` (G-0009), in this order**: T-0139 the Interaction Mode in `at-task`; T-0140 approval and review by mode; T-0141 marks on Tasks; T-0142 marks on tickets; T-0143 `at-task next --group` and the Agent steps; T-0144 the next Group in `at-prompt-runner next`, with the successor of ADR-0012; T-0145 the skill `detailing` and the Prompts by mode; T-0146 the Prompt `review-task`; T-0147 the keywords and the branch rule in `CLAUDE.md`; T-0148 P6b review; T-0149 Close P6b.
2. **Dependencies and roles**: one chain, each Task depending on the one before, T-0139 on T-0138; Detail P7 (T-0136, in `p7`) depends on T-0149. Roles: coder for T-0139 to T-0146, meta for T-0147 and T-0149, reviewer for T-0148; all `review: human`; T-0147 to T-0149 labelled `no-code`.
3. **The Preflight Prompt**: one template `preflight-task` with conditions on the mode. With the human as before, plus one `log --decided-by … --session grilling` per decision; without the human it calls `detailing`, carries the limits on what the Agent decides, and has the Agent run `approve` itself and go on.
4. **Special Tasks without the human**: the rules of 0183 item 9 go into a partial that `work-on-task` includes by `task-type` and mode, so that no Task description repeats them; a `roadmap` Task always gets the version with the human.
5. **The skill `detailing`** lives in `plugins/core/skills/detailing/SKILL.md`, points to `grilling` for the method and states only the differences. It has no upstream original: outside the manifest, no patch, no `ADAPTATIONS.md`; `CLAUDE.md` says so.
6. **The keywords in `CLAUDE.md`**: the Agent runs `workmode` only when the mode that applies differs from the keyword's. For a Group keyword the main session loops over `at-task next --group`; Tasks without the human and their reviews each run in a fresh subagent on one shared branch, one commit per Task, one PR at the end; it stops at the first Blocker or Task that needs the human.
7. **Working rules of the Group**: those of `p6`, and no Task of `p6b` uses the new modes on itself or on this Workspace's Tasks.
8. **Inputs**: every Task names the phase file, 0183, 0184 and this ticket by glob; besides, T-0139 0007 and 0170; T-0140 0033, 0120 and 0053; T-0141 0007; T-0142 0116; T-0143 0120 and 0080; T-0144 0117, 0169 and ADR-0012; T-0145 0106, 0080 and 0116; T-0146 0053 and 0009; T-0147 0032; T-0148 and T-0149 0070 and 0073, T-0149 also the review file.
9. **Done when**: the eleven items of the phase file.

## History

- 2026-12-29T14:28:04.956201770Z r1 agent:meta ticket create content — created
- 2026-12-29T14:31:18.561735174Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-29T14:31:20.248556136Z r3 agent:meta ticket update content {tasks} — updated
- 2026-12-29T14:31:21.483766017Z r4 agent:meta [claimed → resolved] ticket resolve content — resolved
