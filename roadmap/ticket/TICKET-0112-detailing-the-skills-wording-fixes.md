---
id: TICKET-01M8EGSPYN0EJAAVXQD51JA21Y
handle: TICKET-0112
type: ticket
title: Detailing the skills' wording fixes
status: resolved
revision: 2
created: 2026-11-27T12:48:31.701850900Z
updated: 2026-12-03T13:20:56.857250100Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYNGVQQPBSPRJ2N3S2T
    rel: depends-on
    handle: TICKET-0109
  - id: TICKET-01M8EGSPYNYMKD33JX4SWTFY8K
    rel: depends-on
    handle: TICKET-0111
  - id: TICKET-01M8EGSPYNGVQQPBSPRJ2N3S2T
    rel: details
    handle: TICKET-0109
kind: detail
gist: 'T-0062: research subagents act as `agent:researcher` for every call, do not
  log and research directly; wayfinder links assets relative to the ticket''s file
  and keeps a task''s files in the Workspace or a scratch directory; the closing message
  names `at-doc approve` per Note; grilling looks up facts only in the Workspace without
  consent; setup''s draft and one-section steps are binding; README documents the
  install after the tree; new `ADAPTATIONS.md` entries replace the old ones; T-0062
  commits only on the human''s word.'
resolved: 2026-11-27T12:48:31.631499800Z
tasks:
  - T-0062
---
# Detailing the skills' wording fixes

## Question

[Detailing the test chart's follow-ups](TICKET-0109-detailing-the-test-chart-s-follow-ups.md) items 3, 4 and 7 to 10 give T-0062 the wording fixes of the [P2b test chart](../../architecture/roadmap/reviews/p2b-test-chart.md). Reading the skills as [Detailing the wayfinder invocation](TICKET-0111-detailing-the-wayfinder-invocation.md) left them showed that several anchors the Task names do not exist under that name, and that some sentences and `ADAPTATIONS.md` entries contradict the fixes. Still open: when T-0062 commits and what it reads; how the research subagent gets its author and knows it is the research agent; where wayfinder states the link base, a `task`'s files and the closing message; how grilling's fact rule, setup's binding steps and the tracker doc's `--blocked-by` are worded; where README's install route goes; and what happens to the old `ADAPTATIONS.md` entries.

## Resolution

Grilled with the human on 2026-11-27. This ticket details and amends 109 items 3, 4, 7, 8 and 10. No new term, no ADR. Line numbers refer to main after T-0061.

1. **Commit only on the human's word**: T-0062 commits through the Bash tool, so the pre-commit hook runs, when the human asks for the commit after the review, as the p2b Group says (as 111 item 7).
2. **Inputs**: T-0062 also reads 111, the touched skills' `ADAPTATIONS.md`, and upstream's `SKILL.md` of the touched skills (`upstream/matt-pocock-skills/skills/**/SKILL.md`), the latter only to read. The finish summary names each upstream sentence that changed.
3. **The research subagent's author and logging (finding 5)**: wayfinder's "In an agent-tools Workspace" rule (`agent:wayfinder` unless the session set an author) gets an exception: research subagents act as `agent:researcher`. The Research tickets section says what wayfinder writes into the subagent's prompt: the ticket's Handle, that it is the research agent, `AGENT_TOOLS_COMMON_AUTHOR=agent:researcher` for every call, `at-roadmap` included, and no `log`. Research's `SKILL.md` widens `agent:researcher` from every `at-doc` call to every call (107 item 12).
4. **Research as the research agent (finding 6)**: research's opening sentence ("Spin up a background agent …") gets a condition: when the prompt says it is the research agent, it skips the background agent and researches directly. The marker is the sentence of item 3 in wayfinder's prompt.
5. **The link base in wayfinder (finding 8)**: one clause in upstream's "Assets created while resolving a ticket are linked from the issue", by a path relative to the ticket's file. It covers research, errand and prototype resolutions alike.
6. **A `task`'s files (finding 11)**: not in upstream's Ticket Types, but in the adapted "Logging and prototypes" sentence: a prototype or a task's files stay in the Workspace, or in a scratch directory on the human's word (asked before building), never on a branch.
7. **The closing message (finding 16)**: the Research tickets sentence becomes: in the message that ends the session, name each submitted Note with `at-doc approve <NOTE> --revision n`, and the research tickets whose subagent has not finished yet. Charting's "Stop" step stops with that closing message.
8. **Grilling's facts (finding 14)**: upstream's "a fact from the environment (filesystem, tools, etc.)" becomes a fact from the Workspace, found by a sub-agent with a fresh context window; anything outside the Workspace (other projects, the user's home, installed toolchains) only with the user's consent.
9. **Setup (finding 15)**: step 3 adds that nothing is written before the user has seen and accepted the draft; step 2 adds never two sections in one message; step 5 names which skills of `agent-tools-core` (`/agent-tools-core:<name>`) read the files, and no other skill. No list of names, so it does not go stale.
10. **`--blocked-by` (finding 9)**: the tracker doc's Blocking line and "Update a ticket" both say that `--blocked-by` replaces the whole set.
11. **README (finding 1)**: a short paragraph "Installing `agent-tools-core`" right after the repository tree's code block, with the two steps of 109 item 9. `extraKnownMarketplaces` appears nowhere outside the planning docs, so nothing is removed.
12. **`ADAPTATIONS.md`**: each touched skill gets a new entry naming its finding and the earlier entry it replaces (prototype's Workspace-root link, grilling's and wayfinder's author, research's `at-doc`-only author). Old entries stay unchanged, as Resolutions do.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/112-detailing-the-skills-wording-fixes.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.631499800Z r1 agent:author — imported
- 2026-12-03T13:20:56.845898400Z r2 agent:meta ticket update content {kind, ref, tasks} — updated
