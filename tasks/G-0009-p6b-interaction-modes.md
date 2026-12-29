---
id: G-01MB11VY30R3NWQ2RPBQ57332P
handle: G-0009
type: group
title: P6b - Interaction Modes
status: enabled
revision: 3
created: 2026-12-29T14:04:33.763913636Z
updated: 2026-12-29T21:01:31.601303067Z
author: agent:wayfinder
refs: []
key: p6b
vars:
  phase: P6b
defaults:
  template: work-on-task
---
How much the work on Tasks and Groups involves the human: the modes `co-work`, `supported` and `automatic`, as [Interaction Modes](roadmap/ticket/TICKET-0183-interaction-modes.md) decides and [Interaction Modes in the Tools](roadmap/ticket/TICKET-0184-interaction-modes-in-the-tools.md) builds them in. See architecture/roadmap/phase-6b-interaction-modes.md and the Detail ticket of P6b that each Task names as an input.

This Group is worked in the way before the modes exist, with the human in every Preflight, approval and review: no Task uses the new modes on itself or on this Workspace's Tasks.

How to work on a Task of this Group:

- Read CLAUDE.md first{{ if not (has "no-code" .task.labels) }}, and tools/CLAUDE.md. Build and test with `mvn verify` (on Windows see "Environment gotchas (Windows)" in CLAUDE.md); it is green before you start and when you finish. While working, run only the affected tests; the full build runs once at the end, after your last change ([Building and testing while working on a Task](roadmap/ticket/TICKET-0194-building-and-testing-while-working-on-a.md)){{ end }}.
- Set AGENT_TOOLS_COMMON_AUTHOR=agent:<role> for every at-task, at-doc, at-spec, at-roadmap and at-wayfinder call; the role is in the frontmatter of the Task's file.
- Work on a branch `p6b/<short-name>` off the current main.
{{ if not (has "no-code" .task.labels) }}- Work test-first. Test CLI behaviour end to end through CliHarness in a scratch Workspace; tests never touch the repo's own docs/, tasks/ or roadmap/.
- Run no real Agent: tests take the Agent's part through the Agent Commands or the `stub` adapter.
- Check the `--format md` output of every new or changed command.
- Help texts (the contracts) cite no tickets; javadoc cites decision tickets only, never Detail tickets.
{{ end }}- Name in the finish summary what a reviewer should look at beyond the Task's outputs.
- After finish, stop: commit and open the PR only when the human has reviewed the Task and asks for it.
