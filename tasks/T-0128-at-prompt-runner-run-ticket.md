---
id: T-01M9TAN0NHCASJAE3WAA4Z78M8
handle: T-0128
type: task
title: at-prompt-runner run --ticket
status: done
revision: 8
created: 2026-12-14T13:07:41.380745900Z
updated: 2026-12-25T22:52:29.450919733Z
author: agent:meta
refs:
  - id: T-01M9TAMVHMW88QNTS03E9ZKNB1
    rel: depends-on
    handle: T-0127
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
  - id: TICKET-01M8EGSPXZ98JQT143B6GH3JCA
    rel: input
    handle: TICKET-0003
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01MAQB18DDZ6DF9GWZDH894882
    rel: input
    handle: TICKET-0165
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MAQN9PJB95ETHDVTSJDET4QQ
    rel: input
    handle: TICKET-0168
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M9TAEXCDT3X9KXX0P9BZHCDQ
    rel: detailed-by
    handle: TICKET-0156
    pins:
      preflight:
        revision: 4
  - id: TICKET-01MAQB18DDZ6DF9GWZDH894882
    rel: detailed-by
    handle: TICKET-0165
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
  - name: cli
    glob: roadmap/ticket/TICKET-0003-*.md
  - name: runs
    glob: roadmap/ticket/TICKET-0165-*.md
  - name: lease
    glob: roadmap/ticket/TICKET-0168-*.md
outputs:
  - path: tools/prompt-runner/src/main/resources/openapi.yaml
  - path: tools/roadmap/src/main/resources/openapi.yaml
  - path: assembly/src/test/java/com/gft/tsbo/agenttools/assembly/RunTicketTest.java
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v2
---
Deliverable 8 of the phase file (input `phase`): `at-prompt-runner run --ticket <TICKET>` runs a roadmap ticket, as [Re-scoping P3 and P5 to the Roadmap](roadmap/ticket/TICKET-0061-re-scoping-p3-and-p5-to-the-roadmap.md) (input `rescoping`) item 4 and [prompt-runner and source-inventory in P6](roadmap/ticket/TICKET-0155-prompt-runner-and-source-inventory-in-p6.md) (input `decision`) item 7 decide. It builds on `usecase.ExecuteRun`, `RunRecords`, `RunSubject.ticket` and `domain.RunEnding` of T-0125 to T-0127. The errors of the AI CLI, the output and exit codes of `run`, the Agent's environment and the place of the end-to-end tests are settled in [Detailing the Runs of at-prompt-runner](roadmap/ticket/TICKET-0165-detailing-the-runs-of-at-prompt-runner.md) (input `runs`).

- **The Prompt** comes from `at-template render --ticket`, rendered before the claim, so a ticket whose Prompt does not render (a Detail ticket has none, exit 5) stays as it is. The default templates `ticket/<kind>` come in P9; until then a ticket runs only when its template exists, and the tests bring their own.
- **Who runs how**: an agent-driven ticket runs headless; a human-driven one only with `--interactive` (refused otherwise, exit 5), which starts the AI CLI in the terminal. `--interactive` is allowed on an agent-driven ticket and is a usage error (exit 2) with `--task`. Exactly one of `--task` and `--ticket` is given (exit 2).
- **The claim** goes through `at-roadmap claim --run`, its Lease by [The Lease of a ticket Run](roadmap/ticket/TICKET-0168-the-lease-of-a-ticket-run.md) (input `lease`): `claim` gets `--lease-minutes`, `log` never shortens a Lease. A refused claim passes its exit code on; no record is written and the reserved Run directory is removed.
- **The timeout** of a headless ticket Run is `prompt-runner.timeout`, without an override per ticket; an interactive one has none.
- **The role** of a ticket Run is the ticket's kind: the author `agent:<kind>` and the key of `adapters.<name>.access`, whose `default` covers the rest; for an interactive Run too.
- **The outcome**: the first History line of the Run that leaves `claimed` decides, whatever became of the AI CLI after it (a warning). `ticket resolve` and `rule-out` are `finished`; a `release` by the Agent is the outcome it gave; an expired Lease is `aborted`. A ticket still claimed at the end is released with `--run`: after a headless Run as `failed` (the Agent ended without resolving, the timeout, any other error) or `aborted` for the errors of the AI CLI that TICKET-0165 item 3 names; after an interactive Run always as `aborted`, which costs no attempt. The human resolves in the session, or claims and resolves later; the rounds are in the History.
- **An interactive session**: the runner writes the Prompt to `runs/RUN-NNNN/prompt.md` and starts the AI CLI with the one-line message to read and follow that file, the terminal as its stdin, stdout and stderr. claude gets a session ID the runner made (`--session-id`), which the record names; `stdout.txt` and `stderr.txt` are empty.
- **The record**: every ticket Run writes one with `ticket` set and no `task` or `stage`, the full Prompt in its body; an interactive one records no tokens or cost when the CLI reports none.
- **Tests**: unit tests with fake ports in `prompt-runner`; the Lease in `roadmap`; end to end in `assembly` with the `stub` adapter on scratch tickets of each kind (`detail` refused): resolved, ruled out, released, left claimed, the timeout, an API error, a human-driven ticket without and with `--interactive`, a refused claim, the environment, the Run record. `--format md` checked; the contracts and `tools/CLAUDE.md` updated.

## History

- 2026-12-14T13:07:41.327175700Z r1 agent:meta create content — created
- 2026-12-25T22:14:23.741634407Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-25T22:32:09.561983689Z r3 agent:coder refine content {description, inputs, outputs} — refined
- 2026-12-25T22:32:12.000224875Z agent:coder log lifecycle — Preflight Q1: claim --lease-minutes, never below the kind's length; log never shortens a Lease (TICKET-0168, amending TICKET-0059)
- 2026-12-25T22:32:14.894796731Z agent:coder log lifecycle — Preflight Q2: a headless ticket Run takes prompt-runner.timeout, no override per ticket; an interactive one has no timeout
- 2026-12-25T22:32:17.754975484Z agent:coder log lifecycle — Preflight Q3: the first History line leaving claimed decides the outcome; still claimed is released as failed after a headless Run, as aborted after an interactive one
- 2026-12-25T22:32:20.660368599Z agent:coder log lifecycle — Preflight Q4: the ticket's kind is the role of its Run, for the author and the access level
- 2026-12-25T22:32:23.557833821Z agent:coder log lifecycle — Preflight Q5: an interactive session gets the Prompt through runs/RUN-NNNN/prompt.md and a session ID made by the runner
- 2026-12-25T22:32:26.534748514Z agent:coder log lifecycle — Preflight Q6: --interactive is allowed on an agent-driven ticket and refused with --task (exit 2)
- 2026-12-25T22:32:31.240065289Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight settled six open points with the human (the Lease in TICKET-0168, timeout, outcomes, role, interactive session, --interactive) and added TICKET-0165 and TICKET-0168 as inputs.; waiting for approval
- 2026-12-25T22:32:54.016477591Z r5 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-25T22:33:09.498441955Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-25T22:42:54.936297247Z agent:coder log lifecycle — run --ticket, claim --lease-minutes and the interactive session written with unit and end-to-end tests; contracts, tools/CLAUDE.md and architecture/README.md updated; full verify running
- 2026-12-25T22:51:24.314201013Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: at-prompt-runner run --ticket runs a roadmap ticket with a Run record: agent-driven ones headless, human-driven ones as a session with --interactive; at-roadmap claim takes --lease-minutes and log never shortens a Lease (TICKET-0168). Look at: RunTicket.judge and RunEnding.recordedOfTicket (which History line decides); Lease.renew in common, whose rule changed; ClaudeAdapter.session, whose command line is tested but was never run against the real CLI; JdkProcessLauncher.attach (inherited streams, no timeout); RunTask.Held moved to usecase.Held. Until P9 brings the ticket/<kind> templates, only a ticket whose template exists runs; a headless research Agent of claude is allowed only the at-* commands beyond its access level, so web access needs adapters.claude.args. Tested on Linux only.; waiting for review
- 2026-12-25T22:52:29.450221121Z r8 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0126
