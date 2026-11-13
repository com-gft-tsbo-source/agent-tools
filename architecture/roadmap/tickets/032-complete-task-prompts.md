---
id: 032
title: Complete Task Prompts
labels: [wayfinder:grilling]
status: closed
assignee: Thomas Brunko
blocked_by: [9, 14]
---

## Question

The human started T-0004 with a long hand-written prompt: which CLAUDE.md files to read, how to build, which Agent Commands to use, which phase sections and tickets to read, which points to ask about first, the branch, the scope, the tests, and to stop after `finish`. The Task List exists so that "Work on T-0005" is enough. `at-template render --task T-0004` gave only the title, a one-sentence description, the outputs and three Agent Commands. Where does each part of such a prompt belong?

## Resolution

Proposed by the agent, decided by the human. Amends [Prompt inventory](009-prompt-inventory.md) (the `work-on-task` template) and uses [Group definitions and variables](014-group-definitions-and-variables.md) as decided. No new term, no ADR.

1. **How to work in a Group** (repository conventions, build, branch, test style, when to stop): the Group's description. The Prompt data gain `group.description`, and `work-on-task` renders it under "Working in this Group". Templates stay codebase-agnostic; the conventions are Workspace data.
2. **What to read**: the Task's `inputs`, named; Documents by Handle, other files (phase files, tickets) by glob. `work-on-task` tells the Agent to read them first and to decide nothing they leave open or contradict, but to ask with `blocker add`.
3. **What to build and how to test it**: the Task's description, written in full when the Task is detailed.
4. **Open points**: settled with the human before the Task starts (a ticket, written into the inputs), so the Run needs no questions. What still comes up goes through `blocker add`.
5. **Starting**: the Agent Commands partial names `at-task start <task> --revision <n>` for an Agent that no runner started; the revision is in the Task file's frontmatter.
6. **The human's request** "Work on T-NNNN" means rendering the Task's Prompt and following it (recorded in the repo's `CLAUDE.md`).
7. Applied first to Group `p2` and T-0005. The other open `p2` Tasks get full descriptions and inputs when they are detailed, each before it starts.
