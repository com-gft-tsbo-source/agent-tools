---
id: TICKET-01M8EGSPYGMWFWWGSTWR9FTXP5
handle: TICKET-0103
type: ticket
title: A skill for Agents using the Tools
status: resolved
revision: 3
created: 2026-11-27T12:48:31.696523900Z
updated: 2026-12-04T09:36:02.588540600Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: grilling
gist: 'A skill for Agents using the Tools: two skills in agent-tools-core, using-the-tools
  and authoring-with-the-tools, built in P9; the adapted skills, architecture/CLAUDE.md
  and the partials point to them.'
resolved: 2026-12-04T09:36:02.577167800Z
---
# A skill for Agents using the Tools

## Question

Raised by the human while detailing T-0042 ([Detailing the Research Note](TICKET-0101-detailing-the-research-note.md)): the wording that tells Agents how to use the Tools is spreading. The write cycle of a Document stands in `architecture/CLAUDE.md` ("ADRs and specs"), the Agent Commands in the `work-on-task` template, and each adapted skill (`domain-modeling`, `research`, later `grilling` and `wayfinder`) repeats the steps it needs. Should one skill in `agent-tools-core` describe how Agents use the Tools, which the others point to?

Its content would be only what `--help` (derived from the contract) does not say: the author variable, the revision discipline (read `revision`, pass it, exit 4 means read again), create → edit the body → `revise` → `submit` with approval left to the human, never writing a Document by hand, where the executables are found (`PATH`, `dist/bin`), what the exit codes mean to an Agent, `--format md` for reading.

To settle:
- One skill, or one per Tool or per store?
- Do Task Prompts (the `work-on-task` template) and `architecture/CLAUDE.md` point to it instead of repeating the steps?
- How does it relate to the launchers that `plugins/core/` does not ship yet ([Detailing P2b](TICKET-0076-detailing-p2b.md) item 7)?
- Which Task replaces the steps written into the adapted skills in P2b with a pointer to it, and when?

## Resolution

Decided with the human on 2026-12-04 while detailing P3b (T-0079), see [Tools first: renumbering the phases after P3](TICKET-0138-tools-first-renumbering-the-phases-after.md); built in P9 with the prompts.

1. Two skills in `agent-tools-core`, holding only what `--help` does not say: `using-the-tools` (the author variable, the revision discipline with exit 4, the exit codes, where the executables are, `--format`) and `authoring-with-the-tools` (writing Documents and tickets: create, edit the body, `revise`, `submit` with approval left to the human; Document Types and schemas, refs, Findings by kind; never a Document by hand).
2. The adapted skills, `architecture/CLAUDE.md` and the partials of the Task templates point to them instead of repeating the steps.
3. Further splits, per Tool or per store, come later when needed.
4. The P9 Task that builds them also replaces the steps written into the adapted skills with pointers.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/103-a-skill-for-agents-using-the-tools.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.629924600Z r1 agent:author — imported
- 2026-12-04T09:36:01.716052000Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-04T09:36:02.581915100Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
