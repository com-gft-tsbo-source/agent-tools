---
id: T-01MB1PMQDNV3HF9HXTXHEN3A7B
handle: T-0150
type: task
title: Clarifications in the Task file
status: done
revision: 8
created: 2026-12-29T20:07:37.656972798Z
updated: 2026-12-29T20:52:42.542185185Z
author: agent:meta
refs:
  - id: T-01MB139EWSAQVDAY5G14R8SFRJ
    rel: depends-on
    handle: T-0145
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
  - id: TICKET-01MB1PM05SMBXJKXAE5MCE2H9W
    rel: input
    handle: TICKET-0192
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
  - id: TICKET-01MB1QWQ7QQKEBFS8843S67F7E
    rel: input
    handle: TICKET-0193
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPYNPV5T2VP4EMJK9EPN
    rel: input
    handle: TICKET-0106
    via:
      - glob
    pins:
      preflight:
        revision: 1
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
  - name: clarifications
    glob: roadmap/ticket/TICKET-0192-*.md
  - name: dialogues
    glob: roadmap/ticket/TICKET-0142-*.md
  - name: sessions
    glob: roadmap/ticket/TICKET-0193-*.md
  - name: grilling
    glob: roadmap/ticket/TICKET-0106-*.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
  - path: prompts/preflight-task.md
  - path: prompts/work-on-task.md
  - path: prompts/_partials/decisions.md
  - path: prompts/_partials/at-task-commands.md
  - path: plugins/core/skills/detailing/SKILL.md
  - path: plugins/core/skills/grilling/SKILL.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v2
---
Keep a Task's decisions as question, answer and reason in a section `## Clarifications`. The rules are [Clarifications in the Task file](roadmap/ticket/TICKET-0192-clarifications-in-the-task-file.md) (input `clarifications`), which amends [Interaction Modes in the Tools](roadmap/ticket/TICKET-0184-interaction-modes-in-the-tools.md) (input `decision`), and [Clarifications in a grilling session](roadmap/ticket/TICKET-0193-clarifications-in-a-grilling-session.md) (input `sessions`) for the two skills.

- **`at-task log`**: with `--question`, `--reason` and `--proposed` it writes the entry and the History pointer in one write. Line breaks in a value become spaces, so that each part stays one paragraph. A blank value is refused, and so is a plain message that looks like the old prefix `decision [<who>, <session>]: ` or the new pointer `decision C<n> [<who>, <session>]` (exit 2). `--proposed` stays required with `user`.
- **The section** is separated from the description wherever the Dialogue section is today: rendering, `show`, `refine`, `update` and the comparison of descriptions. It starts at the last line `## Clarifications` above the Dialogue that is directly followed (blank lines aside) by an entry heading `### C<n> — …`; any other such line belongs to the description. A new description that holds both lines in sequence is refused (exit 2).
- **Reading**: `decisions` in `show` and the Prompt data, and the counts of `progress`, read the section and the old History lines. An entry has `entry` (`C1`), `instant`, `stage`, `decided-by`, `session`, `question`, `answer`, `reason` and `proposed`, every key always there, empty when missing. `text` goes: an old line has its text as `answer`, with `entry` and `question` empty.
- **Prompts**: `preflight-task` records each decision as soon as it is settled, with the human too, and names tickets afterwards by C number. `work-on-task` uses the new form without the human. "Decisions so far" shows C number, question, answer, reason and mark, not the rejected proposal. The level stays in brackets at the end of the question, e.g. `Which store? [Task]`, with and without the human, which `at-task` does not check. Where the human raised the point and there was no proposal, the Prompt has `--proposed "none, raised by the human"` written.
- **What is settled**: with the human, `preflight-task` and `grilling` follow `sessions` items 2 to 4: a point is asked again only when the session raises it, and a differing earlier decision is then an additional option. Without the human, `preflight-task` and `detailing` follow item 5.
- **Skills**: `detailing` records in the new form. `grilling` no longer says that Tasks are grilled without recording, but that the caller records them; Groups and Sets stay unrecorded. Its `ADAPTATIONS.md` and patch follow, and `scripts/skills/check.sh` stays green.

Builds on T-0141 (the marks) and T-0145 (the Prompts by mode). Outside its scope: marks on tickets, `consult` and `dialogue`, and migrating older Tasks.

Tests: an entry in each session and with each mark; every refused combination of flags, blank values and both plain messages; line breaks in a value; the section beside a Dialogue, alone and without a description; `refine` and `update` keep it; no new revision and no stale Preflight; old decision lines still listed and counted; `required` not satisfied by it; a description that itself contains the heading, alone and followed by an entry heading; rendering tests for both Prompts with and without the human. `at-template lint` is clean and the help texts follow.

## History

- 2026-12-29T20:07:37.609014032Z r1 agent:meta create content — created
- 2026-12-29T20:11:56.692134001Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-29T20:28:48.442132262Z agent:coder log lifecycle — decision [agent, grilling]: Q1 TICKET-0106 item 3 (Tasks grilled without recording) contradicts TICKET-0192 [decision] — a decision ticket amends it: the caller records a Task's decisions as Clarifications as soon as each is settled; Groups and Sets stay unrecorded
- 2026-12-29T20:28:51.695005382Z agent:coder log lifecycle — decision [user, grilling]: Q2 Does grilling take a Task's existing Clarifications as settled when it starts? [decision] — No: it reads them first, and an earlier decision that differs from the recommendation is presented as an additional option. Proposed was: yes, unless the caller says which are open again
- 2026-12-29T20:28:55.094744312Z agent:coder log lifecycle — decision [agent, grilling]: Q3 The shape of decisions in show and the Prompt data [Task] — entry, instant, stage, decided-by, session, question, answer, reason, proposed, every key always there, empty when missing; text goes, an old History line has its text as answer and entry and question empty
- 2026-12-29T20:28:58.426965787Z agent:coder log lifecycle — decision [agent, grilling]: Q4 Where does the level go? [Task] — at the end of the question in brackets, with and without the human; a convention of the Prompts and skills at-task does not check
- 2026-12-29T20:29:01.852253176Z agent:coder log lifecycle — decision [agent, grilling]: Q5 --proposed when the human raised the point and there was no proposal [Task] — the Tool stays strict; the Prompt says to write 'none, raised by the human'
- 2026-12-29T20:29:05.229436812Z agent:coder log lifecycle — decision [agent, grilling]: Q6 How is the section told from a description that contains its heading? [Task] — it starts at the last '## Clarifications' line above the Dialogue directly followed by a '### C<n> — …' heading, any other such line is description; a new description with both lines in sequence is refused with exit 2
- 2026-12-29T20:29:08.645194965Z agent:coder log lifecycle — decision [agent, grilling]: Q7 Display and small rules [Task] — Decisions so far shows the C number; line breaks in a value become spaces; blank values are refused; a plain log message that looks like the old prefix or the new pointer is refused
- 2026-12-29T20:29:12.005166169Z agent:coder log lifecycle — decision [agent, grilling]: Q8 Which recorded points are asked again in a new Preflight? [decision] — only one the new Preflight raises again since its reason, an input or a finding touches it, not every one; grilling says at the start which Clarifications it read and does not ask about, so the human can reopen any
- 2026-12-29T20:29:15.246986815Z agent:coder log lifecycle — decision [agent, grilling]: Q9 The mark of a point asked again, and detailing [decision] — choosing the earlier decision over the new recommendation is user with the recommendation as proposed, accepting a recommendation equal to it is agent; detailing keeps earlier decisions as settled, weighs one that is open again as an alternative and gives the reason when it departs from one marked user
- 2026-12-29T20:29:49.429864676Z r3 agent:coder refine content {description, inputs} — refined
- 2026-12-29T20:29:52.331247169Z agent:coder log lifecycle — recorded in TICKET-0193: Q1, Q2, Q8, Q9; Q3 to Q7 in the description
- 2026-12-29T20:29:58.110507418Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight settled nine points with the human: TICKET-0193 amends TICKET-0106 on recording Tasks and on earlier Clarifications; the description pins down the shape of decisions, the section's start and the refused values; waiting for approval
- 2026-12-29T20:30:36.489568913Z r5 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-29T20:30:54.404727800Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-29T20:50:34.253543608Z agent:coder log lifecycle — at-task: log with --question, --reason and --proposed writes the entry C<n> of ## Clarifications and its pointer; domain.TaskBody tells the parts of a body apart; create, update, refine and a Loop step refuse a description that reads as the section
- 2026-12-29T20:50:38.221418768Z agent:coder log lifecycle — Prompts, detailing, grilling with ADAPTATIONS.md and patch, contract, architecture/README.md and tools/CLAUDE.md follow; mvn verify green, scripts/skills/check.sh, at-template lint and at-task lint clean, the commands tried end to end in a scratch Workspace
- 2026-12-29T20:50:43.578036287Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: A Task keeps its decisions as question, answer and reason in ## Clarifications, written by log and read by show, progress and the Prompts; look besides the outputs at domain.TaskBody (one place that splits a body, taken out of Dialogue), at the key text gone from decisions, at a Loop step refused with exit 5 where create, update and refine use exit 2, and at TICKET-0193 with the new resume rule in grilling; waiting for review
- 2026-12-29T20:52:42.541790888Z r8 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0143
