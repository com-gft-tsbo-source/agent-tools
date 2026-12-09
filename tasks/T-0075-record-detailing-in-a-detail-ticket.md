---
id: T-01M8S4EHEAHHVYXX662WJ4597S
handle: T-0075
type: task
title: Record Detailing in a Detail ticket
status: done
revision: 10
created: 2026-12-01T15:44:21.480906200Z
updated: 2026-12-09T13:30:20.112284600Z
author: agent:meta
refs:
  - id: T-01M8S4EEVSG33T193ATJ565EV8
    rel: depends-on
    handle: T-0074
  - id: TICKET-01M8S45RKQ6PNEH39H1F1JJQRH
    rel: input
    handle: TICKET-0122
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
  - id: TICKET-01M8VPMYZP3PT3N4DHJEAHSDPJ
    rel: input
    handle: TICKET-0130
    via:
      - glob
    pins:
      preflight:
        revision: 3
group: p3
role: meta
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: phase
    glob: architecture/roadmap/phase-3-preflight-and-waits.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0122-*.md
  - name: uninterrupted
    glob: roadmap/ticket/TICKET-0116-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0120-*.md
  - name: handoffs
    glob: roadmap/ticket/TICKET-0130-*.md
  - name: grilling
    glob: plugins/core/skills/grilling/SKILL.md
outputs:
  - path: CLAUDE.md
  - path: prompts/work-on-task.md
  - path: prompts/preflight-task.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 5
  policy: v1
---
Switch the written procedure of Detailing to the kind `detail` of T-0068, as [An uninterrupted Task List](roadmap/ticket/TICKET-0116-an-uninterrupted-task-list.md) item 10 decides, and make the default Preflight the one text of Detailing ([Enforcing Preflight and ticket waits in at-task](roadmap/ticket/TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) item 9: the Preflight replaces the Detailing).

- **`prompts/preflight-task.md`** becomes semantically equal to today's "Detail T-NNNN" steps of `CLAUDE.md`, which it absorbs: read the Task, its phase file, the tickets and the code it touches; settle every finding with the human through `agent-tools-core:grilling` (purpose "preflight"), deciding nothing itself; record by the levels the grilling skill hands over (its "Levels" and "Handing over"):
  - **Task**: `refine` gives the Task a full description (scope, what to build on, the tests; no template action opener in it), named inputs (phase file and tickets by glob, Documents by Handle) and outputs as a contract ([Outputs as a contract](roadmap/ticket/TICKET-0041-outputs-as-a-contract.md));
  - **detail**: one ticket of kind `detail` per session, all affected Tasks in `tasks`, a `details` ref to each decision ticket whose implementation it pins down, created, claimed and resolved (Resolution and gist) in one go; the Preflight adds it to its own Task's inputs through `refine --body` with the whole `inputs` list. For each other Task in `tasks` that is already `open`, it asks the human for `! at-task preflight T-NNNN --revision <n>`, since a Detail ticket makes a Pin stale only through a matching input glob (open question TICKET-0134);
  - **decision**: a point settled in the session goes into one `grilling` ticket with an `amends` ref to each ticket it amends, created, claimed and resolved in place (0116 item 8); a point the human cannot settle stays an open ticket with `at-task blocker add`, as today;
  - the phase file stays untouched.
  Step 2 also looks for Detail tickets that already name the Task, `at-roadmap list --type ticket --filter "tasks ~ T-NNNN"`, and adds any it does not name to its inputs through `refine`. Commands the Agent now runs (`at-roadmap ticket claim`, `at-roadmap ticket resolve`) go into the template's `agent-commands`; human commands appear only as `! at-…` hand-offs ([Human hand-offs in Prompt Templates](roadmap/ticket/TICKET-0130-human-hand-offs-in-prompt-templates.md)).
- **`CLAUDE.md`**, "Detail T-NNNN": shrinks to running the Task's Preflight ahead of time, as `agent:meta`, changing no code: for an `open` Task the human runs `! at-task preflight T-NNNN --revision <n>`; then render the Preflight Prompt with `at-template render --task T-NNNN --format text`, follow it through the Preflight Run and stop there (no Execute Run); branch `<phase>/plan-<short-name>` off main, commit and open the PR. Say that a Task handed out by `at-task next` runs the same Preflight in its work session, so the ahead-of-time step is optional. "What comes next" item 1, for the `awaits` of T-0073 and `at-task next` as built: a ticket an open Blocker names comes first (it stops everything); a ticket a Task `awaits` or an input glob matches holds up only that Task: take the Task `at-task next` hands out, and the awaited tickets come up when `next` lists them in `waiting-for-human` (exit 10); the human may take one earlier.
- **`prompts/work-on-task.md`**: the paragraph on a ticket that arises during the work (0116 item 7) says that it is a decision ticket, never of kind `detail`, since a Detail ticket only records a Detailing settled with the human.

Check with `at-template render --task` on a Task of this Group that both Prompts render (a `draft` Task for the Preflight Prompt, an `open` one for the Execute Prompt), and that `at-template lint` (or the check `render` runs) accepts the `agent-commands` and the `! at-…` hand-offs.

## History

- 2026-12-01T15:44:21.433640300Z r1 agent:meta — created
- 2026-12-03T11:51:39.143672600Z r2 agent:meta [open → draft] stale lifecycle — preconditions changed since the Preflight: no Pin
- 2026-12-03T11:51:47.087254300Z r3 agent:meta [draft → in-progress] start lifecycle — started
- 2026-12-03T12:13:57.039581200Z r4 agent:meta refine content {description, inputs} — refined
- 2026-12-03T12:14:05.610638700Z agent:meta log lifecycle — Preflight decisions: preflight-task absorbs the Detail step (one text); CLAUDE.md Detail T-NNNN = the Preflight Run ahead of time; the Preflight adds Detail tickets naming its Task to its inputs (tasks ~ filter) and hands ! at-task preflight for other open Tasks; What comes next follows at-task next for awaits; work-on-task says an arising ticket is never detail; inputs grilling and handoffs added; non-blocking tickets TICKET-0133 (refine --input) and TICKET-0134 (Detail ticket as Pin precondition).
- 2026-12-03T12:14:10.306331600Z r5 agent:meta [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight found work-on-task without levels to switch, no stated relation of Detail step and Preflight, no way for other Tasks to pick up a Detail ticket, and missing inputs; refined the description and inputs and opened non-blocking TICKET-0133 and TICKET-0134.; waiting for approval
- 2026-12-03T12:14:35.879371800Z r6 human:tsbo [awaiting-approval → open] approve lifecycle — approved
- 2026-12-03T12:14:52.691918000Z r7 agent:meta [open → in-progress] start lifecycle — started
- 2026-12-03T12:18:26.211042700Z agent:meta log lifecycle — Human decided: mark at-roadmap claim and ticket resolve x-agent within T-0075, as TICKET-0097 item 10 foresees (unmarked until a Prompt Template needs them).
- 2026-12-03T12:23:10.434803000Z agent:meta log lifecycle — preflight-task absorbs the Detail step (levels, Detail ticket via create/claim/resolve, decision ticket, tasks ~ lookup, ! at-task preflight hand-off); CLAUDE.md Detail T-NNNN runs the Preflight ahead of time, What comes next follows at-task next; work-on-task: arising ticket never detail; claim and ticket resolve marked x-agent (MapCliTest updated); mvn verify green, at-template lint --dir prompts clean, T-0079 (draft) and T-0078 --stage execute render.
- 2026-12-03T12:23:14.500499600Z r8 agent:meta [in-progress → in-review] finish lifecycle — finished: Detailing now has one written procedure, the preflight-task Prompt (levels, Detail ticket, decision ticket), with CLAUDE.md's Detail step running it ahead of time and What comes next following at-task next; reviewers should look beyond the outputs at the x-agent marks on at-roadmap claim and ticket resolve (TICKET-0097 item 10) with MapCliTest, and the non-blocking tickets TICKET-0133 and TICKET-0134.; waiting for review
- 2026-12-03T12:25:00.356671300Z r9 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0075
- 2026-12-09T13:30:20.112284600Z r10 human:tsbo migrate lifecycle — moved the Preflight Pin into the refs
