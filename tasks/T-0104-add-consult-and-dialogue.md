---
id: T-01M96HAKMT1BC2DA8YQ3EB22E1
handle: T-0104
type: task
title: Add consult and dialogue
status: done
revision: 9
created: 2026-12-06T20:39:31.741611316Z
updated: 2026-12-09T13:30:20.685464200Z
author: agent:meta
refs:
  - id: T-01M96HAGRTJH4KYG3TPCNZAY94
    rel: depends-on
    handle: T-0103
  - id: TICKET-01M96HBNKMK3Y6P5APHG0SE4K5
    rel: input
    handle: TICKET-0143
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M96H7PXKPS768QN82KAMNM8J
    rel: input
    handle: TICKET-0142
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
  - id: TICKET-01M8EGSPYF49SB59CX1QFG9WJP
    rel: input
    handle: TICKET-0057
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M8XR0XEZQ8FSJNR4J1D6T85A
    rel: input
    handle: TICKET-0132
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M96HBNKMK3Y6P5APHG0SE4K5
    rel: detailed-by
    handle: TICKET-0143
    pins:
      preflight:
        revision: 3
group: p5
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-5-stages-and-dialogues.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0143-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0142-*.md
  - name: drafts
    glob: roadmap/ticket/TICKET-0080-*.md
  - name: dialogues
    glob: roadmap/ticket/TICKET-0057-*.md
  - name: one-value
    glob: roadmap/ticket/TICKET-0132-*.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
  - path: types/task.schema.json
  - path: CONTEXT.md
  - path: architecture/README.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v1
---
Deliverable 5 of the phase file (input `phase`): status `awaiting-human` and the Agent Commands `consult` and `dialogue` of [Drafts and Consult Levels](roadmap/ticket/TICKET-0080-drafts-and-consult-levels.md) items 8 and 9 (input `drafts`) on [Planned dialogues with the human](roadmap/ticket/TICKET-0057-planned-dialogues-with-the-human.md) item 5 (input `dialogues`), as [Stages and Dialogues in the one value](roadmap/ticket/TICKET-0142-stages-and-dialogues-in-the-one-value.md) (input `decision`) items 3 and 5 decide.

- `at-task consult <task> --run <r> --questions <file> --progress <file> [--condition <c>]` during a Preflight or Execute Run: refused under `forbidden`, under `tentative` without a condition (`grilling`, `when:<n>` naming an existing entry, `prompt:"<quote>"`), and above the consult limit `task.consult-limit` of `.agent-tools/config.yaml` (default 3 per entry into the Stage); it ends the Run with the outcome `consult`, counting no attempt, opens a new entry of the Task's `## Dialogue` section with the questions and the progress, and moves the Task to `awaiting-human`, which stores its Stage. No Lease and no `recover` apply there. Which outcome the prompt-runner records is left to P6.
- `at-task dialogue <task> --entry <file> [--decisions]` appends a round to the open entry, or opens one without a preceding `consult` (an in-session grilling recording itself); `--decisions` writes the entry's Decisions. The section is append-only, like the History.
- `required`: the end of a Stage (`finish` for Execute and the Preflight) is refused (exit 5) without a Dialogue entry since the Task last entered the Stage; returning from `awaiting-human` is no new entry, rework and reopening are. `log` entries do not count.

Tests: each level with and without a condition, the limit and its reset on a new entry, `awaiting-human` with its Stage, the section's form, `dialogue` with and without `consult`, `required` refusing and passing. Update `CONTEXT.md`, README's Tools table and the contract for what it builds.

Settled in the Preflight (2026-12-07):

- **The section's form**: `## Dialogue` stands just before `## History`. Each entry is a heading `### D<n> — <instant> <stage> <opened>`, `<opened>` being `consult (<condition>|required)` or `dialogue`; under it `#### Questions` and `#### Progress` (only when `consult` opened it), one `#### Round <k> — <instant> <author>` per `dialogue`, and `#### Decisions` last. An entry is open until it has Decisions. The files' text goes in as given.
- **Entering a Stage** (for the consult limit and `required`): a move into `draft` (Preflight) or `open` (Execute) from anything but `in-progress` of that Stage and `awaiting-human`, read from the History. A released Run (aborted, failed, an expired Lease) is no new entry; a stale Pin, `preflight`, `redo`, rework and the end of the Preflight into `open` are. The limit counts the `consult` lines since the entry.
- **`dialogue`** runs on `in-progress` in the Preflight or Execute Stage (in-session grilling) and on `awaiting-human`; exit 5 in the Quality check and any other status. Like `log` it raises no revision, needs no `--revision`, renews no Lease and changes no Preflight precondition. It writes one History line, operation `dialogue` ("Dialogue D2, round 3", "Dialogue D2, Decisions"). `--decisions` closes the entry; without an open entry it opens a new one starting with that round or those Decisions.
- **File arguments** `--questions`, `--progress`, `--entry`: paths relative to the working directory, `-` for stdin; a missing or empty file is exit 2.
- **`--condition`**: `when:<n>` is checked against the Stage's `when` list, from 1 (exit 5 without such an entry); `grilling` is taken as given; `prompt:"<quote>"` needs a non-empty quote and is not checked against the rendered Prompt. Under `allowed` it is optional and recorded; under `required` a given one is recorded, else History says "required".
- **Dialogue in the Prompt data**: `domain.Dialogue` parses the section; the Prompt data carries it as `task.dialogue` (entries with Stage, open flag, questions, progress, rounds, Decisions), and `show` (JSON) carries it too, for T-0105 and P9 to read.
- **Other commands on `awaiting-human`**: `dialogue` and `log` are allowed; `start`, `finish`, `refine`, `consult` and `release` are refused (exit 5), and `recover` passes it over (no Lease); `blocker add` is allowed, ends no Run and leaves the Task `awaiting-human`; `update`, `preflight`, `quality-check` and `review request` are refused as for any status they do not list. `list` shows `awaiting-human · preflight` or `· execute`; the state ranks with `in-progress`. `resume`, `cancel`, `redo` and `waiting-for-human` are T-0105's.

## History

- 2026-12-06T20:39:31.704267256Z r1 agent:meta create content — created
- 2026-12-06T23:34:56.831565876Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-06T23:37:54.211825936Z r3 agent:coder refine content {description, outputs} — refined
- 2026-12-06T23:38:02.192687436Z agent:coder log lifecycle — Preflight: the Dialogue section's form settled (D<n> entries before History, Questions/Progress/Rounds/Decisions)
- 2026-12-06T23:38:04.820529700Z agent:coder log lifecycle — Preflight: entering a Stage excludes released Runs and returns from awaiting-human; the limit counts consult lines since the entry
- 2026-12-06T23:38:07.438445721Z agent:coder log lifecycle — Preflight: dialogue on in-progress (Preflight/Execute) and awaiting-human, like log without revision, one History line
- 2026-12-06T23:38:10.007658266Z agent:coder log lifecycle — Preflight: file arguments are paths or -; missing or empty is exit 2
- 2026-12-06T23:38:12.755634651Z agent:coder log lifecycle — Preflight: when:<n> checked against the when list; grilling and prompt quote not checked beyond non-empty
- 2026-12-06T23:38:15.384024735Z agent:coder log lifecycle — Preflight: task.dialogue in the Prompt data and show, parsed by domain.Dialogue
- 2026-12-06T23:38:17.945316626Z agent:coder log lifecycle — Preflight: commands on awaiting-human settled (dialogue, log, blocker add allowed; start, finish, refine, consult, release refused; recover skips)
- 2026-12-06T23:38:20.622905898Z agent:coder log lifecycle — Preflight: outputs add types/task.schema.json, CONTEXT.md, architecture/README.md
- 2026-12-06T23:38:24.683929967Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight settled eight open points with the human (Dialogue section form, Stage entry, dialogue rules, file arguments, condition checks, task.dialogue, commands on awaiting-human, outputs) and refined the Task; waiting for approval
- 2026-12-06T23:38:57.153144450Z r5 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-06T23:39:06.007299057Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-07T00:11:14.587709921Z agent:coder log lifecycle — Domain: awaiting-human in TaskState and TaskStatus (stores its Stage), Dialogue section parsing and writing, TaskHistory Stage entry, consult and dialogue operations
- 2026-12-07T00:11:17.299150662Z agent:coder log lifecycle — Commands: consult (levels, condition, limit task.consult-limit, Run check) and dialogue (rounds, Decisions, opening without consult); required checked before finish; descriptions read and written around the Dialogue section
- 2026-12-07T00:11:20.057219687Z agent:coder log lifecycle — Read side: show and Prompt data carry dialogue; list shows awaiting-human with its Stage; contract, task schema, CONTEXT.md, README and tools/CLAUDE.md updated
- 2026-12-07T00:11:22.904841644Z agent:coder log lifecycle — common Renderer: a section heading takes only one-line fields, multi-line text follows under its name (md of show's dialogue)
- 2026-12-07T00:11:25.703869162Z agent:coder log lifecycle — mvn verify green; md output of consult, dialogue and list checked
- 2026-12-07T00:11:29.667901869Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: consult, dialogue, awaiting-human with its Stage, the Dialogue section, the consult limit and required built and tested; beyond the outputs a reviewer should look at the common Renderer change (multi-line text out of section headings), next exiting 10 with an empty waiting-for-human list while only an awaiting-human Task is left and render --task giving it its Stage's Prompt until T-0105, and update staying ungated on awaiting-human; waiting for review
- 2026-12-07T00:13:26.514084534Z r8 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0102
- 2026-12-09T13:30:20.685464200Z r9 human:tsbo migrate lifecycle — moved the Preflight Pin into the refs
