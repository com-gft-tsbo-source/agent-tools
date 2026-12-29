---
id: T-01MB139PTJ4P9TTNT7AEDF1DJM
handle: T-0147
type: task
title: The keywords and the branch rule in CLAUDE.md
status: draft
revision: 1
created: 2026-12-29T14:29:33.654535758Z
updated: 2026-12-29T14:29:33.654535758Z
author: agent:meta
refs:
  - id: T-01MB139JY7AA8FTA6EFP8XN7SZ
    rel: depends-on
    handle: T-0146
group: p6b
role: meta
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: phase
    glob: architecture/roadmap/phase-6b-interaction-modes.md
  - name: modes
    glob: roadmap/ticket/TICKET-0183-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0184-*.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0185-*.md
  - name: prompts
    glob: roadmap/ticket/TICKET-0032-*.md
  - name: claude
    glob: '{CLAUDE.md,architecture/CLAUDE.md}'
outputs:
  - path: CLAUDE.md
rework: 0
attempts: 0
blockers: []
---
Write into `CLAUDE.md` how the human chooses the mode by keyword and how a Group is run. No code changes. The rules are [Interaction Modes](roadmap/ticket/TICKET-0183-interaction-modes.md) (input `modes`) and [Interaction Modes in the Tools](roadmap/ticket/TICKET-0184-interaction-modes-in-the-tools.md) (input `decision`); [Detailing P6b](roadmap/ticket/TICKET-0185-detailing-p6b.md) (input `detailing`) says what the Tasks around it do.

- The five keywords of `modes` item 4: "Work on T-NNNN", "Complete T-NNNN", "Work on group `<key>`", "Complete group `<key>`" and "Detail T-NNNN", which keeps its meaning. The Agent runs `at-task workmode … --reason "<keyword>"` only when the mode that applies differs from the keyword's.
- How a Group keyword is run (`modes` item 10): the main session loops over `at-task next --group <key>`; a Task without the human runs in a subagent with a fresh context, its review in another; `action: approve` is done at once as a formality; a Task with the human runs in the main session; it stops at the first Blocker or Task that needs the human.
- The branch rule (`modes` item 12): a Group keyword uses one branch, one commit per Task and one PR at the end, which the human merges; a single Task keeps its own PR.
- The next Group: what to do with a `group` that `at-prompt-runner next` shows, creating it and its `group-detail` Task from the Plan.
- The rest of `CLAUDE.md` that says who approves, reviews or details agrees with it (input `prompts` for what "Work on T-NNNN" means), as do `architecture/CLAUDE.md` and `docs/agents/`.
- 'Detail P7' (T-0136) gets the `task-type` `group-detail`, and this Group's review and closing get `group-review` and `group-close`. No mode is set on anything.

Check: every command named exists with these flags (`--help`), every relative link resolves, `at-task lint` is clean.

## History

- 2026-12-29T14:29:33.607924089Z r1 agent:meta create content — created
