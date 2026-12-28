---
id: T-01M9TANCZ24ZMF5K59DTE4ZWSQ
handle: T-0130
type: task
title: at-workspace init and status
status: done
revision: 8
created: 2026-12-14T13:07:53.976127000Z
updated: 2026-12-28T21:49:46.674991349Z
author: agent:meta
refs:
  - id: T-01M9TAN6QQWTTPAAMSZTKEZZE8
    rel: depends-on
    handle: T-0129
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
  - id: TICKET-01M8EGSPYF8PBAKM6BPHWPWM4Y
    rel: input
    handle: TICKET-0061
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01MAZ8V3KQY7M03RZM96ZR2EZV
    rel: input
    handle: TICKET-0170
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MAZ8VAAF34TSE3HJADSQMFP7
    rel: input
    handle: TICKET-0171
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
  - id: TICKET-01MAQQ306JV5460H6VVD8D3DD6
    rel: input
    handle: TICKET-0169
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPYGB912K4JQV3V1366W
    rel: input
    handle: TICKET-0068
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M9TAEXCDT3X9KXX0P9BZHCDQ
    rel: detailed-by
    handle: TICKET-0156
    pins:
      preflight:
        revision: 4
  - id: TICKET-01MAZ8VAAF34TSE3HJADSQMFP7
    rel: detailed-by
    handle: TICKET-0171
    pins:
      preflight:
        revision: 3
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
  - name: seeds
    glob: roadmap/ticket/TICKET-0170-*.md
  - name: at-workspace
    glob: roadmap/ticket/TICKET-0171-*.md
  - name: calls
    glob: roadmap/ticket/TICKET-0040-*.md
  - name: next
    glob: roadmap/ticket/TICKET-0169-*.md
  - name: brief
    glob: roadmap/ticket/TICKET-0068-*.md
outputs:
  - path: tools/workspace/src/main/resources/openapi.yaml
  - path: architecture/README.md
  - path: types/brief.body.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v2
---
Deliverable 10 of the phase file (input `phase`): the Tool `workspace`, exposed as `at-workspace`, as [What at-workspace init seeds](roadmap/ticket/TICKET-0170-what-at-workspace-init-seeds.md) (input `seeds`), [Detailing at-workspace](roadmap/ticket/TICKET-0171-detailing-at-workspace.md) (input `at-workspace`), [Re-scoping P3 and P5 to the Roadmap](roadmap/ticket/TICKET-0061-re-scoping-p3-and-p5-to-the-roadmap.md) (input `rescoping`) item 9 and [Detailing P6](roadmap/ticket/TICKET-0156-detailing-p6.md) (input `detailing`) items 5 and 6 decide. Settled in the Preflight besides:

**`init --kind <migration|creation|documentation> [--target-architecture <given|to-be-proposed>]`**

- It initialises the current directory, which may hold files such as legacy sources; there is no directory argument. `--kind` is required. An initialised Workspace is refused (exit 5), and so are existing Documents in `docs/`, `tasks/` or `roadmap/`, before anything is written. `--workspace` or `AGENT_TOOLS_WORKSPACE` naming another directory is refused (exit 2). Inside another Workspace it creates a nested one, with a warning in the output.
- It writes `.agent-tools/config.yaml` with `common.vars.kind` and a comment, nothing else and no `.gitignore`; then, through the other Tools' operations, the Brief (`at-doc create`, its body from the new skeleton `types/brief.body.md`), the Map and its tickets (`at-roadmap`), the Group `analysis` and its Detail Task (`at-task`), each as the input `seeds` says for the kind. When a step fails, it removes only what it created and reports the error.
- Titles: "Transformation Brief", "Architecture", "Target architecture", "Transformation Plan", "Analysis", "Detail the analysis".
- The Detail Task has the Brief as an `id` input, so it waits until the Brief is approved. Both tickets have a `derives-from` ref to the Brief, and their Question says that the Brief is approved first.
- A human or an Agent may run it. It returns the root, the kind, the Handle and path of everything created, `warnings` and `next-steps`: fill in the Brief, submit and approve it, then `at-prompt-runner next`.

**`status`**, with `--format json` and `md`

- `{workspace, kind, tasks, next, maps, briefs}`. `kind` is `vars.kind` of the config or `null`. `tasks` has `total` and a count per stored `status`, without those that are 0. `maps` has one entry per active Map (Handle, title, count of open and of claimed tickets, frontier size), `briefs` the Briefs in `draft` or `review`.
- `next` is what `at-prompt-runner next` answers, called in-process with `callOrStop`; a stop is data (`stopped: <reason>` and its data), a failure its problem, and the rest is still reported. `status` exits 0 whenever it could report, 2 outside a Workspace. The housekeeping of `next` takes place, and the help says so. The Scan drift comes with T-0132.

**Around it**

- `InvocationContext` gets the context for a named Workspace (input `seeds` item 5), implemented in the CLI's context and in `LocalCalls`, with tests in `common`.
- A new Tool: module, contract, launcher and README's Tools row, as `tools/CLAUDE.md` says for adding a Tool; `tools/CLAUDE.md` describes the Tool and the new method.
- Tested on scratch directories with the real Tools: each kind and each `--target-architecture`, the refusals, a nested Workspace, the clean-up after a failed step, `lint` of all three stores clean after `init`, the Detail Task ready once the Brief is approved, `status` with a hand-out, each stop and a failing `next`, and in `md`.

## History

- 2026-12-14T13:07:53.915951700Z r1 agent:meta create content — created
- 2026-12-28T21:22:15.050232027Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-28T21:28:15.465265036Z r3 agent:coder refine content {description, inputs, outputs} — refined
- 2026-12-28T21:28:21.106233784Z agent:coder log lifecycle — Preflight round 1 (Q1-Q9): Q1-Q4 and Q8 decided in TICKET-0170, Q6 and Q7 in TICKET-0171; Q5 the Detail Task waits on the approved Brief as an input, the tickets derive from it, status lists unapproved Briefs, next stays unchanged; Q9 init runs in the current directory only, allows files and nesting (warning), refuses another --workspace and existing Documents, removes what it created on failure
- 2026-12-28T21:28:27.452947209Z agent:coder log lifecycle — Preflight round 2 (Q10-Q13): Q10 status calls next through callOrStop, accepts its housekeeping and reports stops and failures as data with exit 0; Q11 one entry per active Map, counts only; Q12 the output {workspace, kind, tasks, next, maps, briefs}; Q13 config with vars.kind only, fixed titles, Agents may run init, output with warnings and next-steps
- 2026-12-28T21:28:36.116464803Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: The Preflight found nine gaps and contradictions, settled with the human in TICKET-0170, TICKET-0171 and the Task's description, inputs and outputs.; waiting for approval
- 2026-12-28T21:30:19.670052632Z r5 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-28T21:30:40.971008424Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-28T21:32:01.947135693Z human:brunko log lifecycle — Baseline mvn verify green; starting with the context for a named Workspace in common
- 2026-12-28T21:36:15.302434172Z agent:coder log lifecycle — Built the Tool workspace (init, status), the context for a named Workspace in common, types/brief.body.md, tests, README and tools/CLAUDE.md; full verify next
- 2026-12-28T21:47:27.360253972Z agent:coder log lifecycle — Full mvn verify green (1992 tests); init and status tried with the real launchers in a scratch directory, md output checked
- 2026-12-28T21:47:32.507634492Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: Built at-workspace init and status as the Tool workspace, the context for a named Workspace in common and the Brief's body skeleton. A reviewer should also look at: InvocationContext.workspaceNamed(), added beside the decided in(workspace) so that init can refuse a --workspace naming the enclosing Workspace; init refusing the home directory, whose .agent-tools/ discovery skips; DocCliTest, whose Brief now starts from the skeleton; and Seeds, the texts of the tickets and the Detail Task.; waiting for review
- 2026-12-28T21:49:46.674385901Z r8 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0128
