# P6b — Interaction Modes

**Goal**: the human chooses how much the work on Tasks and Groups involves them, from every question to none, and sees afterwards which decisions were theirs.

Inserted between P6 and P7 as P2b and P5b were, nothing renumbered, by [Interaction Modes](../../roadmap/ticket/TICKET-0183-interaction-modes.md), which holds the rules. It comes before P7 so that P7 can already be worked in the new modes. P6b itself is worked in the way before it.

**Scope (outline)**:
- **The mode in `at-task`** (items 1 to 4): `co-work`, `supported` and `automatic`; the config default, the change on a Group or Task, the mode that applies and its source in the output, its effect on approval and review.
- **Special Tasks** (items 8, 9): the field that names a Group's detailing, review and closing and the sessions on the Map.
- **Without the human** (items 5 to 7): the skill `detailing`, the Preflight Prompt by mode, the review by a second Agent, the mark `user` or `agent` on each decision, decision tickets marked as the Agent's in `at-roadmap show`.
- **A whole Group** (items 10, 11): `at-task next` limited to a Group; `at-prompt-runner next` shows the next Group to create.
- **This repository** (items 4, 12): the keywords and the branch rule in `CLAUDE.md`.

**To add detail**: settle what the ticket leaves to Detail P6b: the names of the command, the config key and the fields; how the marks are stored and shown; the changes to the Prompts; the Prompt of the reviewing Agent; the place, form and exit code of the next Group in `at-prompt-runner next`, and whether [ADR 0012](../../docs/adr/ADR-0012-deciding-is-kept-apart-from-implementing.md) needs a successor for it. The Prompts of a headless Run stay with P9 ([The Task Prompts in a headless Run](../../roadmap/ticket/TICKET-0166-the-task-prompts-in-a-headless-run.md)).

**Closing**: the Transformation Plan has to be superseded for the Group `p6b`, by the human.

**Next**: [P7](phase-7-orchestration-tools.md), whose loop may take over working through a Group (item 10).
