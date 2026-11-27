---
id: TICKET-01M8EGSPY90PR6M1WQ8YJG82YP
handle: TICKET-0032
type: ticket
title: Complete Task Prompts
status: resolved
revision: 1
created: 2026-11-27T12:48:31.689113000Z
updated: 2026-11-27T12:48:31.689113000Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY11ZEHHR16ECMA4XZB
    rel: depends-on
    handle: TICKET-0009
  - id: TICKET-01M8EGSPY4YSJGA2K3X5VXA5BH
    rel: depends-on
    handle: TICKET-0014
  - id: TICKET-01M8EGSPY11ZEHHR16ECMA4XZB
    rel: amends
    handle: TICKET-0009
kind: grilling
gist: 'a Task''s Prompt carries everything: the Group''s description holds the Workspace''s
  working rules, inputs name what to read, the description what to build and test;
  open points are settled before the Task starts; "Work on T-NNNN" means rendering
  and following its Prompt.'
resolved: 2026-11-27T12:48:31.607972500Z
---
# Complete Task Prompts

## Question

The human started T-0004 with a long hand-written prompt: which CLAUDE.md files to read, how to build, which Agent Commands to use, which phase sections and tickets to read, which points to ask about first, the branch, the scope, the tests, and to stop after `finish`. The Task List exists so that "Work on T-0005" is enough. `at-template render --task T-0004` gave only the title, a one-sentence description, the outputs and three Agent Commands. Where does each part of such a prompt belong?

## Resolution

Proposed by the agent, decided by the human. Amends [Prompt inventory](TICKET-0009-prompt-inventory.md) (the `work-on-task` template) and uses [Group definitions and variables](TICKET-0014-group-definitions-and-variables.md) as decided. No new term, no ADR.

1. **How to work in a Group** (repository conventions, build, branch, test style, when to stop): the Group's description. The Prompt data gain `group.description`, and `work-on-task` renders it under "Working in this Group". Templates stay codebase-agnostic; the conventions are Workspace data.
2. **What to read**: the Task's `inputs`, named; Documents by Handle, other files (phase files, tickets) by glob. `work-on-task` tells the Agent to read them first and to decide nothing they leave open or contradict, but to ask with `blocker add`.
3. **What to build and how to test it**: the Task's description, written in full when the Task is detailed.
4. **Open points**: settled with the human before the Task starts (a ticket, written into the inputs), so the Run needs no questions. What still comes up goes through `blocker add`.
5. **Starting**: the Agent Commands partial names `at-task start <task> --revision <n>` for an Agent that no runner started; the revision is in the Task file's frontmatter.
6. **The human's request** "Work on T-NNNN" means rendering the Task's Prompt and following it (recorded in the repo's `CLAUDE.md`).
7. Applied first to Group `p2` and T-0005. The other open `p2` Tasks get full descriptions and inputs when they are detailed, each before it starts.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/032-complete-task-prompts.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.607972500Z r1 agent:author — imported
