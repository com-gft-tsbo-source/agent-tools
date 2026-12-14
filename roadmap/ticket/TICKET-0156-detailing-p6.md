---
id: TICKET-01M9TAEXCDT3X9KXX0P9BZHCDQ
handle: TICKET-0156
type: ticket
title: Detailing P6
status: resolved
revision: 4
created: 2026-12-14T13:04:21.416247200Z
updated: 2026-12-14T13:09:13.388018500Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M9TAEJ4Y18639PGVR2MB9BGK
    rel: details
    handle: TICKET-0155
  - id: TICKET-01M90K8ZRRQ2W5H2KCAWPWX59Q
    rel: details
    handle: TICKET-0141
  - id: TICKET-01M9AE6KYED6Z8X9Y1J22QWMYQ
    rel: details
    handle: TICKET-0146
  - id: TICKET-01M9CX01CJY17FYG0VX54VHBFC
    rel: details
    handle: TICKET-0147
  - id: TICKET-01M9FY6HF3BG8VXGN98P3HYYZZ
    rel: details
    handle: TICKET-0154
kind: detail
tasks:
  - T-0121
  - T-0122
  - T-0123
  - T-0124
  - T-0125
  - T-0126
  - T-0127
  - T-0128
  - T-0129
  - T-0130
  - T-0131
  - T-0132
  - T-0133
  - T-0134
  - T-0135
  - T-0136
  - T-0110
gist: 'Detailing P6: T-0121 to T-0136 in Group p6 (launcher arguments, human answers
  in Prompts, Loop defaults, Run on at-doc writes, prompt-runner core, run --task,
  exec adapter, run --ticket, next, at-workspace, facts I and II, Chart Impact handling,
  review, close, Detail P7); the four open tickets decided first; Impact handling
  charted before Detail P7.'
resolved: 2026-12-14T13:09:13.376970000Z
---
# Detailing P6

## Question

How the Tasks of P6 (The new Tools) are cut and ordered, and how its open points below the decisions are pinned down.

## Resolution

Grilled with the human on 2026-12-14 in T-0110 (Detail P6, its History holds the rounds). Pins down the implementation of [prompt-runner and source-inventory in P6](TICKET-0155-prompt-runner-and-source-inventory-in-p6.md), [Non-ASCII arguments on Windows](TICKET-0154-non-ascii-arguments-on-windows.md), [Answered Blockers and Dialogue Decisions in the Task Prompts](TICKET-0146-answered-blockers-in-the-task-prompts.md), [A Loop and its Group's defaults](TICKET-0147-a-loop-and-its-group-s-defaults.md) and [A Run on at-doc writes](TICKET-0141-a-run-on-at-doc-writes.md), the four open tickets the phase file gave to P6, each decided in the session; without amending them.

1. **The Tasks of Group `p6` (G-0008), in this order**, one Group, no split: T-0121 non-ASCII arguments through the launcher (0154); T-0122 answers of the human in the Task Prompts (0146); T-0123 a Loop and its Group's defaults (0147); T-0124 a Run on `at-doc` writes (0141); T-0125 prompt-runner core: adapters, config and the Run record (0155 items 1, 4, 5, 7); T-0126 `at-prompt-runner run --task` (items 1 to 4); T-0127 the exec adapter for Command Tasks (item 6); T-0128 `run --ticket` (item 7); T-0129 `at-prompt-runner next`; T-0130 `at-workspace init` and `status`; T-0131 facts I: format, kind registry and `scan` (items 8, 9); T-0132 facts II: `ingest`, `status`, `summary`, `prune`, `find`, `kinds`; T-0133 Chart Impact handling; T-0134 P6 review; T-0135 Close P6; T-0136 Detail P7.
2. **Dependencies, roles, conventions**: each Task depends on the one before (T-0121 on T-0110), except T-0133, which depends on T-0110 only, and T-0134, which depends on T-0132; T-0136 depends on T-0135 and T-0133. Roles: coder for T-0121 to T-0132, meta for T-0133, T-0135 and T-0136, reviewer for T-0134; all `review: human`, the no-code Tasks labelled `no-code`. Branches `p6/<short-name>`. The Group's rules are those of P5b plus: no real Agent Runs, the prompt-runner tested with the `stub` adapter, the `claude` adapter against recorded output.
3. **Charting Impact handling** (T-0133): the fog patch 'Impact handling (proposal I1-I7)' is charted on MAP-0001 in a wayfinder session with the human, after this Detailing and before P7 is detailed, since I3 and I7 shape the Orchestrator of P7 and I2 may build on the relations of `facts`. No P6 Task depends on it, so no ticket was opened. Detail P7 depends on it.
4. **The fixes first**: the four decided open tickets are the first four Tasks, the launcher first, since the prompt-runner passes text to the Tools headless and 0146 must hold before a consulting Run runs headless.
5. **`at-workspace status`** shows the Workspace root and kind, the Task List counts by status, what `next` would hand out (through the same use case), the open tickets and frontier size of the Workspace's Map, and the drift of the current Scan when there is one; `--format json` and `md`.
6. **`at-workspace init --kind <migration|creation|documentation>`** in a directory without `.agent-tools/` creates the config (`vars.kind`), the Brief skeleton as a `brief` Document through `at-doc`'s use case, an architecture Map with its `target-adr` and `transformation-plan` tickets naming their templates by name (the templates come in P9), and a Group `analysis` with one Detail Task. It refuses an initialised Workspace (exit 5); `--kind` is required.
7. **Done when**: the twelve items of the phase file, one per Deliverable plus the build and docs and the charting.
8. **The Map**: the 'prompt-runner (P6)' entry of 'Not yet specified' goes; of 'source-inventory (P6)' only deterministic narrowing stays, moved into 'Analysis at scale (P8, P12)'; 'Impact handling' stays until T-0133 charts it.
9. **Inputs**: every Task names the phase file and this ticket by glob (Detail P7 this ticket only), T-0125 to T-0132 and the review also TICKET-0155; T-0121 0154 and 0148; T-0122 0146, 0080, 0057, 0007; T-0123 0147, 0033, 0012; T-0124 0141, 0137, 0149; T-0125 0003, 0013; T-0126 0003, 0007, 0013, 0033, 0142, 0080, 0137; T-0127 0012, 0013; T-0128 0061, 0003; T-0129 0117, 0116, 0120; T-0130 0061; T-0131 0018, ADR-0005, 0004; T-0132 0018, 0012, 0017; T-0133 0149 and `architecture/impact-handling/`; the review, the closing and Detail P7 as in P5b. No open ticket is named by glob.

## History

- 2026-12-14T13:04:21.345920600Z r1 agent:meta ticket create content — created
- 2026-12-14T13:04:22.429372400Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-14T13:09:12.441409100Z r3 agent:meta ticket update content {tasks} — updated
- 2026-12-14T13:09:13.379993600Z r4 agent:meta [claimed → resolved] ticket resolve content — resolved
