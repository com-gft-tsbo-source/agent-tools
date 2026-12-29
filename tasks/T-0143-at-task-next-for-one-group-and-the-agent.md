---
id: T-01MB1396QCYXESQN52D6RZCB5D
handle: T-0143
type: task
title: at-task next for one Group, and the Agent steps
status: done
revision: 8
created: 2026-12-29T14:29:17.168197530Z
updated: 2026-12-29T18:32:05.379840792Z
author: agent:meta
refs:
  - id: T-01MB139307KR73E6A84YNDDKH8
    rel: depends-on
    handle: T-0142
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
  - id: TICKET-01M8S10AKQ4X70KABSW5C5P8NY
    rel: input
    handle: TICKET-0120
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPYG09AYKC45B6VTXV1E
    rel: input
    handle: TICKET-0080
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01MB15C27JWC6X84SFDFQAM22G
    rel: input
    handle: TICKET-0186
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB1F5GFKNZCQ5WT8504NWWPY
    rel: input
    handle: TICKET-0190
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
  - id: TICKET-01MB13708DT6HEVWF4RXSRSEJE
    rel: detailed-by
    handle: TICKET-0185
    pins:
      preflight:
        revision: 4
  - id: TICKET-01MB15C27JWC6X84SFDFQAM22G
    rel: detailed-by
    handle: TICKET-0186
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB1F5GFKNZCQ5WT8504NWWPY
    rel: detailed-by
    handle: TICKET-0190
    pins:
      preflight:
        revision: 3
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
  - name: enforcing
    glob: roadmap/ticket/TICKET-0120-*.md
  - name: drafts
    glob: roadmap/ticket/TICKET-0080-*.md
  - name: shown
    glob: roadmap/ticket/TICKET-0186-*.md
  - name: reviews
    glob: roadmap/ticket/TICKET-0190-*.md
  - name: next-order
    glob: roadmap/ticket/TICKET-0169-*.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
  - path: tools/prompt-runner/src/main/resources/openapi.yaml
  - path: tools/workspace/src/main/resources/openapi.yaml
  - path: architecture/README.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v2
---
Limit `at-task next` to a Group and hand out what an Agent can approve or review. The rules are [Interaction Modes](roadmap/ticket/TICKET-0183-interaction-modes.md) (input `modes`) and [Interaction Modes in the Tools](roadmap/ticket/TICKET-0184-interaction-modes-in-the-tools.md) (input `decision`); [Detailing P6b](roadmap/ticket/TICKET-0185-detailing-p6b.md) (input `detailing`) says what the Tasks around it do, [Detailing what interaction shows](roadmap/ticket/TICKET-0186-detailing-what-interaction-shows.md) (input `shown`) when the human takes part, [Detailing which reviews an Agent does](roadmap/ticket/TICKET-0190-detailing-which-reviews-an-agent-does.md) (input `reviews`) which reviews are an Agent's step.

- **The Group**: `at-task next --group <group>` (key, Handle or Document ID, as for the Group commands; an unknown one is an error) with the exits of `decision` item 10: 0, 10, 11, 14 for that Group. A Task running in another Group does not make it busy. An open Blocker anywhere still stops the line, and every open Blocker is listed.
- **The Agent steps**: a Task in `awaiting-approval` or `in-review` whose step an Agent may do is handed out with exit 0 and `action: approve` or `action: review`, with and without `--group` (item 11). `--claim` starts nothing for it. An ordinary Task handed out has no `action`. Where the human does the step, `waiting-for-human` lists it as today.
- **The order**: an open Blocker (10); a running Task (14); the Agent steps in Planned Order, approvals and reviews mixed; Sets, Loops and Update Tasks; a Ready Task. A pending Quality check on an `in-review` Task is a Ready Task as today, and its review waits for it.
- **A disabled Group** hands out no Agent step either: such a Task is not in `waiting-for-human`, only its Group in `disabled-groups`. The human's steps there are listed as today.
- **Housekeeping with `--group`**: only the Sets, Loops and Update Tasks of that Group are advanced, and a Ready Task of another Group does not end that walk. Expired Leases and Tasks that do not render are still handled for the whole Task List.
- **A wait on a Task outside the Group**: exit 10, one entry per waiting Task in `waiting-for-human`: `{task, kind: waiting, waits-for: [<Handles outside>], reason}`, the reason naming each with its Group and status. It covers `depends-on`, an input or generator that reads a Loop or Set of another Group, and outputs that overlap those of a Task running in another Group. A Task that waits only for others in its Group is not listed. Else `waiting-for-human` and `disabled-groups` hold only what is of the Group.
- **`at-prompt-runner next`** passes `action` on, and its `reason` says which step is due; the rest of its order (input `next-order`) stays. `at-workspace status`, which uses the same use case, shows it; its help text says so.
- **`at-task ready`** stays as it is; its help text points to `next` for the Agent steps. What Parallel Mode does with them is left to Detail P7: name it in the finish summary.

Builds on Tasks 1 and 2 of the Group and on the inputs `enforcing` and `drafts`. Tests: `CliHarness` tests for every exit with `--group`, a Blocker and a running Task in another Group, each kind of wait on a Task outside the Group, a Set and Loop behind another Group's Ready Task, a disabled Group, both actions in each mode (with `review: agent` and `agent+human` under `co-work`, and each special Task under `supported`), `--claim` on an Agent step, also through `at-prompt-runner next` and `at-workspace status`. Help texts and README's rows `task`, `prompt-runner` and `workspace` follow.

## History

- 2026-12-29T14:29:17.125287478Z r1 agent:meta create content — created
- 2026-12-29T17:53:49.101285159Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-29T17:57:21.253452316Z r3 agent:coder refine content {description, outputs, inputs} — refined
- 2026-12-29T17:57:24.315904989Z agent:coder log lifecycle — Preflight Q1 (accepted): a review is an Agent's step whenever review submit accepts an Agent's approval, in any mode; recorded in TICKET-0190
- 2026-12-29T17:57:27.914106848Z agent:coder log lifecycle — Preflight Q2 (accepted): the order in next is Blocker, running Task, Agent steps in Planned Order, Sets and Loops, Ready Task
- 2026-12-29T17:57:31.489894462Z agent:coder log lifecycle — Preflight Q3 (accepted): a disabled Group hands out no Agent step; the stop names it in disabled-groups only
- 2026-12-29T17:57:35.084690852Z agent:coder log lifecycle — Preflight Q4 (accepted): --group advances only the Group's Sets, Loops and Update Tasks; Leases and the render check cover the whole Task List
- 2026-12-29T17:57:38.895943230Z agent:coder log lifecycle — Preflight Q5 (accepted): a wait on a Task outside the Group is an entry of kind waiting with waits-for
- 2026-12-29T17:57:42.640750649Z agent:coder log lifecycle — Preflight Q6 (accepted): at-task ready stays unchanged; Agent steps in Parallel Mode go to Detail P7
- 2026-12-29T17:57:46.359742320Z agent:coder log lifecycle — Preflight Q7 (accepted): inputs TICKET-0186 and TICKET-0169 and the output workspace openapi.yaml added
- 2026-12-29T17:57:52.459970061Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Seven open points settled with the human: which reviews are an Agent's step (TICKET-0190), the order in next, disabled Groups, housekeeping and outside waits with --group, ready unchanged, inputs and outputs; waiting for approval
- 2026-12-29T17:58:49.144756567Z r5 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-29T17:59:07.031545078Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-29T18:06:32.994512072Z agent:coder log lifecycle — Wrote the tests, then next --group and the Agent steps in at-task, action in at-prompt-runner next; help texts and README follow; the new tests are green
- 2026-12-29T18:30:08.820064344Z agent:coder log lifecycle — mvn verify green (main as baseline too); one assertion in TaskCliTest changed, since a stored review agent now goes out with action review under co-work; next --group, both stops, workmode, at-prompt-runner next and at-workspace status checked with the built launchers, also as md
- 2026-12-29T18:30:14.741360723Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: at-task next takes --group and hands out approvals and reviews an Agent may do with an action, passed on by at-prompt-runner next and at-workspace status. Look also at Transitions.agentAction, TaskReadiness.outside, the scope in Iteration.advance, and the changed assertion in TaskCliTest. For Detail P7: at-task ready still lists Agent steps as waiting for the human; what Parallel Mode does with them is open; waiting for review
- 2026-12-29T18:32:05.379113238Z r8 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0140
