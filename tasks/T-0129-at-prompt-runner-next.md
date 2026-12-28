---
id: T-01M9TAN6QQWTTPAAMSZTKEZZE8
handle: T-0129
type: task
title: at-prompt-runner next
status: done
revision: 8
created: 2026-12-14T13:07:47.609670100Z
updated: 2026-12-28T21:18:37.559959147Z
author: agent:meta
refs:
  - id: T-01M9TAN0NHCASJAE3WAA4Z78M8
    rel: depends-on
    handle: T-0128
  - id: ADR-01M8TWYB8VP65FGSC8XR83F7G9
    rel: input
    handle: ADR-0010
    via:
      - id
    pins:
      preflight:
        revision: 4
  - id: ADR-01M8TWYME05G6FZ66X4Z7HG8Q9
    rel: input
    handle: ADR-0011
    via:
      - id
    pins:
      preflight:
        revision: 4
  - id: TICKET-01M9TAEXCDT3X9KXX0P9BZHCDQ
    rel: input
    handle: TICKET-0156
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01M9TAEJ4Y18639PGVR2MB9BGK
    rel: input
    handle: TICKET-0155
    via:
      - glob
    pins:
      preflight:
        revision: 3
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
  - id: TICKET-01M8RFVY276DMGAE0M21N6MGQG
    rel: input
    handle: TICKET-0116
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8S10AKQ4X70KABSW5C5P8NY
    rel: input
    handle: TICKET-0120
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MAQB18DDZ6DF9GWZDH894882
    rel: input
    handle: TICKET-0165
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPY9QF98G6EVNN0PNS07
    rel: input
    handle: TICKET-0040
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M8EGSPYF8PBAKM6BPHWPWM4Y
    rel: input
    handle: TICKET-0061
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01M9TAEXCDT3X9KXX0P9BZHCDQ
    rel: detailed-by
    handle: TICKET-0156
    pins:
      preflight:
        revision: 4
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
  - name: one-next
    glob: roadmap/ticket/TICKET-0117-*.md
  - name: order
    glob: roadmap/ticket/TICKET-0169-*.md
  - name: uninterrupted
    glob: roadmap/ticket/TICKET-0116-*.md
  - name: waits
    glob: roadmap/ticket/TICKET-0120-*.md
  - name: runs
    glob: roadmap/ticket/TICKET-0165-*.md
  - name: calls
    glob: roadmap/ticket/TICKET-0040-*.md
  - name: rescoping
    glob: roadmap/ticket/TICKET-0061-*.md
  - name: blocker-stop
    id: ADR-0010
  - name: stores
    id: ADR-0011
outputs:
  - path: tools/prompt-runner/src/main/resources/openapi.yaml
  - path: assembly/src/test/java/com/gft/tsbo/agenttools/assembly/NextTest.java
  - path: tools/CLAUDE.md
  - path: CLAUDE.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v2
---
Deliverable 9 of the phase file (input `phase`): `at-prompt-runner next` shows the one next item over both stores, as [One next across Tasks and tickets](roadmap/ticket/TICKET-0117-one-next-across-tasks-and-tickets.md) (input `one-next`) decides, amended by [The order and the stops of at-prompt-runner next](roadmap/ticket/TICKET-0169-the-order-and-the-stops-of-at-prompt-run.md) (input `order`), with the waits of [An uninterrupted Task List](roadmap/ticket/TICKET-0116-an-uninterrupted-task-list.md) and [Enforcing Preflight and ticket waits in at-task](roadmap/ticket/TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) (inputs `uninterrupted`, `waits`). Where the inputs differ, `order` holds.

**Scope**

- The order and the exit codes of `order` items 2 to 5: the tickets an open Blocker names, a ready Task, the tickets a Task awaits or an input glob matches, the rest of the Map's frontier once the Task List is empty, the Map; a ticket's own blockers before it, agent-driven tickets before human-driven ones. While a Task runs and no Blocker's ticket goes out, the answer is exit 14.
- It only shows: it neither claims nor starts the item. The housekeeping of `at-task next` and `at-roadmap frontier` takes place, and the help text names it (`order` item 6).
- It reuses the operations of `at-task` and `at-roadmap` in-process, never duplicating their rules, through the new method beside `InvocationContext.call` that returns a callee's stop (`order` item 1; `calls` item 6); `call` stays as it is.

**Output**

- Exit 0: `{kind, handle, title, driver, reason}`, `kind` being `task` or `ticket`, and `stage` for a Task. A Task's `driver` is `agent`.
- Exit 10: `waiting-for-human`, a list of entries of the same form with `driver: human`; a Blocker's entry has the Blocker's id and the ticket it names as well.
- Exit 14: `running` (Tasks) or `claimed` (tickets).
- The Map stops with exit 10, one entry of kind `map` per active Map, its reason naming the three ways on: graduating fog into tickets, deriving the next phase, `reach`.
- Exit 11: the Task List is empty and no Map is active, also when there never was one.

**Tests**: unit tests with fake ports in `prompt-runner`; end to end in `assembly` (`NextTest`), since `task`'s tests depend on `prompt-runner` (input `runs` item 6), in scratch Workspaces for each branch and exit code; `--format md` checked.

**Docs**: `tools/CLAUDE.md` describes the command and the new in-process call; the section "What comes next" of `CLAUDE.md` points to the command instead of the order by hand. The outdated sentence of ADR 0011 stays for Close P6 (T-0135).

## History

- 2026-12-14T13:07:47.540666200Z r1 agent:meta create content — created
- 2026-12-25T22:56:32.977220640Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-25T23:03:22.604427555Z r3 agent:coder refine content {description, inputs, outputs} — refined
- 2026-12-25T23:03:25.357512591Z agent:coder log lifecycle — Q1 to Q6 settled with the human as recommended, recorded in TICKET-0169: a callee's stop read in-process, only a Blocker's ticket before a ready Task, an agent-driven ticket handed out under an open Blocker and before human-driven ones, 14 when only claimed tickets are left, the housekeeping of at-task next accepted
- 2026-12-25T23:03:28.905189668Z agent:coder log lifecycle — Q7 Output and Q8 Scope, inputs and outputs settled with the human as recommended, in the description, inputs and outputs of this Task; parked for T-0135: the order sentence of ADR-0011
- 2026-12-25T23:03:35.307679967Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: The Preflight settled the order and the stops of next in TICKET-0169, the output form, the tests in assembly and the missing inputs and outputs in the Task.; waiting for approval
- 2026-12-25T23:04:03.024632803Z r5 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-25T23:04:19.691324674Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-25T23:15:45.949081510Z agent:coder log lifecycle — Built callOrStop in common, waits-on in at-task show, and at-prompt-runner next (NextUp, ports TaskQueue and Roadmap) with unit and end-to-end tests; docs updated
- 2026-12-25T23:24:19.167787266Z agent:coder log lifecycle — mvn verify green; next tried in json and md on this repo (exit 14) and on a copy of its stores (a Blocker's ticket, then the ready Task)
- 2026-12-25T23:24:25.365270302Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: at-prompt-runner next shows the one next item over both stores with exits 0, 10, 14 and 11; look also at context.callOrStop in common, the new field waits-on of at-task show, from which next reads the ticket waits of every Task not done (those behind unfinished predecessors too), and the empty waiting-for-human list when nobody can act.; waiting for review
- 2026-12-28T21:18:37.559466589Z r8 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0127
