---
id: T-01MB139EWSAQVDAY5G14R8SFRJ
handle: T-0145
type: task
title: The skill detailing and the Prompts by mode
status: done
revision: 9
created: 2026-12-29T14:29:25.533841243Z
updated: 2026-12-29T20:04:57.394636842Z
author: agent:meta
refs:
  - id: T-01MB139B4BEC8FFXQV2ZRNM0FV
    rel: depends-on
    handle: T-0144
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
  - id: TICKET-01M8EGSPYNPV5T2VP4EMJK9EPN
    rel: input
    handle: TICKET-0106
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M8EGSPYG09AYKC45B6VTXV1E
    rel: input
    handle: TICKET-0080
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M8RFVY276DMGAE0M21N6MGQG
    rel: input
    handle: TICKET-0116
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB15C27JWC6X84SFDFQAM22G
    rel: input
    handle: TICKET-0186
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB19EN8WHTWWRK99TZDP8XBJ
    rel: input
    handle: TICKET-0187
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB19ESDRDJHN101XA25RCQNM
    rel: input
    handle: TICKET-0188
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB1CMEH9CXKY3E7EA1WAA84S
    rel: input
    handle: TICKET-0189
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPYGYR7CQT38WEVJJ6WQ
    rel: input
    handle: TICKET-0070
    via:
      - glob
    pins:
      preflight:
        revision: 1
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
  - id: TICKET-01MB19ESDRDJHN101XA25RCQNM
    rel: detailed-by
    handle: TICKET-0188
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
  - name: grilling
    glob: roadmap/ticket/TICKET-0106-*.md
  - name: drafts
    glob: roadmap/ticket/TICKET-0080-*.md
  - name: uninterrupted
    glob: roadmap/ticket/TICKET-0116-*.md
  - name: shown
    glob: roadmap/ticket/TICKET-0186-*.md
  - name: consult
    glob: roadmap/ticket/TICKET-0187-*.md
  - name: runmode
    glob: roadmap/ticket/TICKET-0188-*.md
  - name: marks
    glob: roadmap/ticket/TICKET-0189-*.md
  - name: phasereview
    glob: roadmap/ticket/TICKET-0070-*.md
outputs:
  - path: plugins/core/skills/detailing/SKILL.md
  - path: prompts/preflight-task.md
  - path: prompts/work-on-task.md
  - path: prompts/_partials/decisions.md
  - path: prompts/_partials/group-task.md
  - path: CLAUDE.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 5
  policy: v2
---
Write the skill `detailing` and make the Preflight and Task Prompts follow the mode. The rules are [Interaction Modes](roadmap/ticket/TICKET-0183-interaction-modes.md) (input `modes`) and [Interaction Modes in the Tools](roadmap/ticket/TICKET-0184-interaction-modes-in-the-tools.md) (input `decision`); [Detailing P6b](roadmap/ticket/TICKET-0185-detailing-p6b.md) (input `detailing`) says what the Tasks around it do.

- `plugins/core/skills/detailing/SKILL.md`: a thin skill that takes its method from `grilling` (design tree, rounds, levels) and states only the differences (`modes` item 6): it answers each question with its own recommendation within the limits of `modes` item 5, records question, answer and a one-line reason with `at-task log --decided-by agent --session detailing`, and refuses a ticket or a Map as its subject. It is our own: outside the upstream manifest, without a patch or `ADAPTATIONS.md`; `CLAUDE.md`'s section on the adapted skills says so, and `scripts/skills/check.sh` stays green.
- `prompts/preflight-task.md`, one template with conditions on the mode. With the human: as today, plus one `log --decided-by … --session grilling` per decision and `--session` on the Detail ticket. Without the human: `agent-tools-core:detailing` instead of `grilling`; the limits of `modes` item 5 and when to open a ticket and a Blocker; `--decided-by agent` on its own decision ticket; `at-task approve` run by the Agent itself right after `finish`, as a formality that checks nothing again and involves no second Agent (`decision` item 6).
- `prompts/work-on-task.md`: without the human the Agent decides open points within the same limits (`decision` item 15); with the human nothing changes.
- `prompts/work-on-task.md` lists the decisions recorded so far (`decisions` of T-0141, from the Preflight and from earlier Execute Runs), each with its mark and session, in a section "Decisions so far", in every mode and left out when there are none. They hold for the rest of the Task, so that a `redo`, a rework or the reviewer in a new session starts from the same decisions instead of deciding the same point again; whoever wants them reconsidered uses `redo --to draft`. It stands beside the partial `human-answers`; the Task's Prompt inside `preflight-task` shows it too.
- A partial that `work-on-task` includes by `task-type` and mode, with the rules of `modes` item 9 for `group-detail`, `group-review` and `group-close`; a `roadmap` Task always gets the version with the human.
- The Prompts stay codebase-agnostic and never offer `workmode` to an Agent (`modes` item 3).

Settled in the Preflight:

- **The mode in the Prompt data**: `at-task` adds the derived `.task.human` (true or false): by `run-mode` and `task-type` while a Run is in progress, else `interaction.human` (inputs `shown` and `runmode`). The Task's Prompt inside `preflight-task` and the approval step follow `interaction.human`, since both come after the Preflight Run. No template works the mode out itself, and no Prompt without the human mentions `consult` (input `consult`).
- **"Decisions so far"** is the partial `_partials/decisions`, complete and oldest first; a later decision on the same point replaces the earlier one. It appears once per Prompt, in the Task's own Prompt, also when that is embedded in a Preflight or Dialogue Prompt. A new Preflight takes the recorded decisions as settled, except those that the reason for the return to `draft` or a changed input puts in question; it settles those again and logs the new decision.
- **Open tickets that would provide input, without the human**: the Agent sets `awaits` itself, logs it as its decision, approves and stops; it never decides such a ticket.
- **Where decisions are recorded**: the Preflight logs every settled point once in the Task with its mark, whatever its level, naming the ticket if it also went into one. In an Execute Run without the human, a point that concerns several Tasks also goes into a Detail ticket (`--session detailing`, naming only the other Tasks) and a gap in a decision into a ticket with `--decided-by agent`. With the human the Execute Prompt stays as it is. Every numbered item of a Detail ticket resolved with `--session` ends in its mark (input `marks`).
- **The subject of `detailing`** is a Task only: it refuses a ticket, a Map, a Group, a Set or an idea without a Handle, and a Task whose current Run is with the human, pointing to `grilling`.
- Special Tasks (`_partials/group-task`): with the human the partial renders nothing. The review file and the closing are described in the input `phasereview`.
- The skill gets an `agents/openai.yaml` like the others, and the `description` in the plugin's `plugin.json` names it.

Builds on Tasks 1 to 4 of the Group and on the inputs `grilling`, `drafts` and `uninterrupted`. Outside its scope: the Prompts of a headless Run (P9). Tests: rendering tests for each mode and `task-type`, and for a Task with and without recorded decisions, also after a `redo`, beside `PreflightPromptCliTest`; every Agent Command the Prompts name exists; `at-template lint` is clean.

## History

- 2026-12-29T14:29:25.489845704Z r1 agent:meta create content — created
- 2026-12-29T14:48:46.340807466Z r2 agent:meta update content {description} — updated
- 2026-12-29T19:10:17.782558498Z r3 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-29T19:15:05.187872410Z r4 agent:coder refine content {description, inputs, outputs} — refined
- 2026-12-29T19:15:09.973951183Z agent:coder log lifecycle — Preflight Q1 (accepted): at-task adds the derived .task.human to the Prompt data, by run-mode during a Run, else interaction.human; the embedded Execute Prompt and the approval follow interaction.human
- 2026-12-29T19:15:15.714454731Z agent:coder log lifecycle — Preflight Q2 (accepted): Decisions so far is complete, oldest first, a later decision replacing the earlier one on the same point; shown once per Prompt, in the Task's own; a new Preflight settles again only what its cause puts in question
- 2026-12-29T19:15:22.327773165Z agent:coder log lifecycle — Preflight Q3 (accepted): without the human the Agent sets awaits itself for an open ticket that would provide input, approves and stops; it never decides such a ticket
- 2026-12-29T19:15:28.724422864Z agent:coder log lifecycle — Preflight Q4 (accepted): every settled point is logged once in the Task with its mark; an Execute Run without the human also writes Detail tickets (other Tasks only) and decided-by agent tickets
- 2026-12-29T19:15:34.824259224Z agent:coder log lifecycle — Preflight Q5 (accepted): detailing takes only a Task whose Run is without the human as its subject
- 2026-12-29T19:15:40.879424394Z agent:coder log lifecycle — Preflight Q6 (accepted): inputs TICKET-0186, 0187, 0188, 0189 and 0070, outputs the two partials and CLAUDE.md added
- 2026-12-29T19:15:50.928744568Z r5 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Six open points settled with the human: the derived .task.human, Decisions so far in a new Preflight, ticket waits without the human, where decisions are recorded, the subject of detailing, and the missing inputs and outputs; waiting for approval
- 2026-12-29T19:18:37.325583780Z r6 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-29T19:19:28.465561232Z r7 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-29T19:22:00.811822142Z agent:coder log lifecycle — Baseline mvn verify green; skill detailing, plugin.json and CLAUDE.md written; tests for the Prompts by mode next
- 2026-12-29T19:25:24.037694536Z agent:coder log lifecycle — Prompts by mode, Decisions so far, the special Tasks' partial and .task.human written with InteractionPromptCliTest; full build running
- 2026-12-29T19:36:16.736054775Z agent:coder log lifecycle — mvn verify green; at-template, at-task, at-roadmap and at-doc lint clean; scripts/skills/check.sh green; the Prompts read in a scratch Workspace with the built launchers
- 2026-12-29T19:36:23.403714459Z r8 agent:coder [in-progress → in-review] finish lifecycle — finished: The skill detailing and the Prompts by mode: preflight-task and work-on-task branch on the derived .task.human, list the recorded decisions and give group-detail, group-review and group-close their rules without the human. To review beyond the outputs: the extra partial _partials/agent-decides (the limits, shared by both Prompts), .task.human in ReadModel.stagePrompt and TemplateModule.asExecute, the new wording with the human in preflight-task (marks, --session, recorded decisions), and InteractionPromptCliTest; waiting for review
- 2026-12-29T20:04:57.393902824Z r9 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0142
