---
id: T-01MB139B4BEC8FFXQV2ZRNM0FV
handle: T-0144
type: task
title: The next Group in at-prompt-runner next
status: done
revision: 8
created: 2026-12-29T14:29:21.679183218Z
updated: 2026-12-29T19:06:38.726399508Z
author: agent:meta
refs:
  - id: T-01MB1396QCYXESQN52D6RZCB5D
    rel: depends-on
    handle: T-0143
  - id: ADR-01MB0SZZAZZ1HZ8TYT7WT2X3CQ
    rel: input
    handle: ADR-0012
    via:
      - id
    pins:
      preflight:
        revision: 4
  - id: TICKET-01MB11TTR21NY39YYHSMY6AF4D
    rel: input
    handle: TICKET-0183
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB136VH736HVNZFVGG5B98CH
    rel: input
    handle: TICKET-0184
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB13708DT6HEVWF4RXSRSEJE
    rel: input
    handle: TICKET-0185
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01M8RQ6HJ51173NXFXFV0P1C3X
    rel: input
    handle: TICKET-0117
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MAQQ306JV5460H6VVD8D3DD6
    rel: input
    handle: TICKET-0169
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB1HG2KJK4K8KXH5B24P5YYV
    rel: input
    handle: TICKET-0191
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB13708DT6HEVWF4RXSRSEJE
    rel: detailed-by
    handle: TICKET-0185
    pins:
      preflight:
        revision: 4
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
  - name: unreadable-plan
    glob: roadmap/ticket/TICKET-0191-*.md
outputs:
  - path: tools/prompt-runner/src/main/resources/openapi.yaml
  - path: tools/workspace/src/main/resources/openapi.yaml
  - path: architecture/README.md
  - path: architecture/roadmap/phase-9-prompts-and-running-agents.md
  - path: CLAUDE.md
  - path: tools/CLAUDE.md
  - type: adr
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v2
---
Show the next Group of the Transformation Plan (`modes` item 11, `decision` items 12 and 13). The rules are [Interaction Modes](roadmap/ticket/TICKET-0183-interaction-modes.md) (input `modes`) and [Interaction Modes in the Tools](roadmap/ticket/TICKET-0184-interaction-modes-in-the-tools.md) (input `decision`); [Detailing P6b](roadmap/ticket/TICKET-0185-detailing-p6b.md) (input `detailing`) says what the Tasks around it do.

- Once the Task List is empty, before the rest of the Map's frontier and the Map, `at-prompt-runner next` hands out the first `### <key>: <title>` under `## Groups` of the approved Transformation Plan whose key is not in the Task List: kind `group`, `handle` the key, `title`, `driver: agent`, `reason`, `plan`; exit 0. Without an approved Plan, or with every Group created, the step is skipped. A disabled Group counts as created.
- The Plan is read through `at-doc` in-process, never from its file.
- A Plan that cannot be read stops with exit 10 and one entry per Plan, `{kind: plan, handle, title, driver: human, reason}`, as [A Transformation Plan next cannot read](roadmap/ticket/TICKET-0191-a-transformation-plan-next-cannot-read.md) (input `unreadable-plan`) decides, which also lists what counts as unreadable and makes the form of the headings a contract: the help text of `next` describes it, and P9's phase file says that `meta/transformation-plan` and the body skeleton have to produce it. No `at-doc lint` rule.
- The order becomes that of `decision` item 12; the inputs `one-next` and `next-order` hold the rest of it.
- ADR-0012 (input `adr`) gets the successor of item 13. When the code is done, raise one Blocker asking the human for `! dist/bin/at-doc supersede ADR-0012 --revision <n>`; then edit the draft (it gets a `derives-from` ref to this Task, which the output `adr` checks; only the paragraph on handing out across the stores changes: the principle stays, the exact order is left to the tickets, linked), record it with `at-doc revise`, check it with `at-doc lint` and `at-doc submit` it. The human approves it after this Task's review.

Tests: use-case tests of the order and `CliHarness` tests in a scratch Workspace: a Plan with an uncreated Group beside open tickets, no Plan, a draft Plan, all Groups created, a disabled Group, and every fault of `unreadable-plan` item 2. Help texts and README's `prompt-runner` row follow; `tools/CLAUDE.md` and the paragraph "What comes next" of `CLAUDE.md` name the new item, and the help of `at-workspace status`, which passes on what `next` answers, does too.

`CLAUDE.md` tells an Agent what to do with a `group` item, in one go, on a branch and PR of their own: create the Group with the item's key and title (`at-task group create`), then its Task "Detail <key>" with `--task-type group-detail`, role `meta`, label `no-code` and as inputs the Plan and the phase file the Plan links for that Group; `next` then hands out that Task. The help of `next` says the same in general terms, without role, label or phase file.

## History

- 2026-12-29T14:29:21.623052568Z r1 agent:meta create content — created
- 2026-12-29T18:34:13.513103337Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-29T18:38:03.915816046Z r3 agent:coder refine content {description, inputs, outputs} — refined
- 2026-12-29T18:38:06.504768705Z agent:coder log lifecycle — Preflight Q1 (accepted): a Plan next cannot read stops with exit 10 and an entry of kind plan; recorded in TICKET-0191
- 2026-12-29T18:38:10.095035839Z agent:coder log lifecycle — Preflight Q2 (accepted): what counts as unreadable, the whole section Groups checked; recorded in TICKET-0191
- 2026-12-29T18:38:13.781145440Z agent:coder log lifecycle — Preflight Q3 (accepted): the heading form is a contract for every Plan, in the help of next and P9's phase file, no lint rule; recorded in TICKET-0191
- 2026-12-29T18:38:17.349760669Z agent:coder log lifecycle — Preflight Q4 (accepted): CLAUDE.md tells an Agent to create the Group and its group-detail Task in one go on a PR of their own
- 2026-12-29T18:38:20.910309969Z agent:coder log lifecycle — Preflight Q5 (accepted): outputs added: the successor ADR, tools/CLAUDE.md, the workspace openapi.yaml, P9's phase file
- 2026-12-29T18:38:27.232040685Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Settled five points with the human: a Plan next cannot read (TICKET-0191, three of them), what CLAUDE.md says about a group item, and the missing outputs, the successor of ADR-0012 among them.; waiting for approval
- 2026-12-29T18:39:02.632818106Z r5 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-29T18:39:19.425500687Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-29T18:42:30.300737188Z agent:coder log lifecycle — The next Group and the Plan that cannot be read in at-prompt-runner next, tests first; NextUpTest, PlannedGroupsTest and NextTest green; help texts, README, CLAUDE.md, tools/CLAUDE.md and P9's phase file follow
- 2026-12-29T19:02:07.766514721Z agent:coder log lifecycle — mvn verify green, before and after; the human ran supersede ADR-0012 before a Blocker asked for it, so none was raised; ADR-0013 written, lint clean and submitted; next checked with the Groups of PLAN-0004 in a scratch Workspace; all four lints clean
- 2026-12-29T19:02:13.906612310Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: at-prompt-runner next shows the next Group of the approved Transformation Plan once the Task List is empty, before the frontier, and stops with an entry of kind plan at a Plan it cannot read. To review beyond the outputs: TICKET-0191, the new PlannedGroups, Plans and AtDocPlans in prompt-runner, the wording of the plan stops in NextUp, and ADR-0013 (only the paragraph on handing out differs from ADR-0012), to be approved after this review with 'at-doc approve ADR-0013 --revision 3'.; waiting for review
- 2026-12-29T19:06:38.725816843Z r8 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0141
