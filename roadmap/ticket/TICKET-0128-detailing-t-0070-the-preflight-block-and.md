---
id: TICKET-01M8VHZ0DH385B7BBTTJ9BJKZP
handle: TICKET-0128
type: ticket
title: 'Detailing T-0070: the Preflight block and refine'
status: resolved
revision: 4
created: 2026-12-02T14:19:01.427487300Z
updated: 2026-12-03T13:21:01.697175800Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: detail
gist: 'Detailing T-0070: the block resolved field by field (Task, Group defaults,
  built-in; role falls back to the Task''s), the human-only options and commands refused
  to an Agent, refine as a limited update during the Preflight Run, a refine entry
  means changed, a Preflight start is draft to in-progress.'
resolved: 2026-12-02T14:19:03.215710400Z
tasks:
  - T-0070
  - T-0071
  - T-0072
  - T-0073
  - T-0082
---
# Detailing T-0070: the Preflight block and refine

## Question

How T-0070 builds the Preflight block, refine and the Preflight Run of TICKET-0120, TICKET-0121 and TICKET-0033 in at-task where they, TICKET-0122 and TICKET-0127 leave the implementation open, and what of it T-0071, T-0072 and T-0073 rely on.

## Resolution

Grilled with the human on 2026-12-02 (Task T-0070, purpose detail; not recorded, as a Task's session is not). Details the Tasks T-0070, T-0071, T-0072 and T-0073 of Group `p3`. Like [Detailing T-0069](TICKET-0127-detailing-t-0069-the-draft-model.md), this is a `grilling` ticket "Detailing …" as the Detail step of `CLAUDE.md` still says, and T-0076 migrates it with the others. It pins down the implementation of [Enforcing Preflight and ticket waits in at-task](TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) items 1 to 3, 7 and 10, [The Preflight in P3: existing Tasks and the block](TICKET-0121-the-preflight-in-p3-existing-tasks-and-t.md) item 2 and [Preflight and Quality check](TICKET-0033-preflight-and-quality-check.md) items 2 to 4 and 6, without amending them. The points that concern T-0070 alone are in its description.

1. **Where the block's values come from**: the Task's own block wins field by field; a field it leaves out comes from its Group's `defaults.preflight`, then from the built-in values (`template: preflight-task`, `approve: human`); an unset `role` is the Task's own `role`. The Group's block is copied into the Task on create, as every default; a later `group update` does not spread it to existing Tasks. The file keeps what was set; `show` and JSON print the resolved full block. `preflight: none` in a Group's `defaults` is refused (exit 5), since no Group omits the Preflight.
2. **Human only, enforced**: `create --no-preflight`, `update --preflight none`, the command `preflight` and `approve` are refused (exit 5) when the caller acts as an Agent (`InvocationContext.actsAsAgent()`, as at-roadmap's `reach` does).
3. **`refine <task> --revision n`** (`x-agent`) takes the body form of `update`, limited to `description`, `inputs`, `outputs` and `vars`; any other field is a usage error (exit 2). It is allowed only while its Task is `in-progress` with `stage: preflight`, by the Run holding the Lease as for `log` (exit 5 otherwise); `inputs` and `outputs` may change although the Task is `in-progress`. A `refine` that changes nothing writes nothing. History: operation `refine`, class `content`, with the changed fields. T-0073 adds `awaits` to its fields.
4. **"`refine` changed it"** means at least one `refine` History entry since the Preflight Run's `start`: under `approve: human` its `finish` moves the Task to `awaiting-approval`; otherwise, or without such an entry, to `open` with `stage: execute`.
5. **A Preflight Run in the Run machinery**: a start from `draft` to `in-progress` is a Preflight start, one from `open` an Execute start; no new marker. The first start, the round start and the `enriched` snapshot count only Execute starts, so a Preflight weakens no output check. A failed, aborted, expired or released Preflight Run, and a `blocker add` during it, return the Task to `draft` with `stage: preflight` kept (0033 item 4). A successful Preflight resets `attempts` to 0 (0033 item 6).

## History

- 2026-12-02T14:19:01.371520300Z r1 agent:meta ticket create content — created
- 2026-12-02T14:19:02.322481800Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-02T14:19:03.219796900Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
- 2026-12-03T13:21:01.690165500Z r4 agent:meta ticket update content {kind, tasks} — updated
