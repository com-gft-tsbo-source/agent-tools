---
id: G-01M8S451KSZN6REJWNZAJ9G2B2
handle: G-0003
type: group
title: P3 - Preflight and ticket waits
status: enabled
revision: 1
created: 2026-12-01T15:39:10.351211300Z
updated: 2026-12-01T15:39:10.351211300Z
author: agent:meta
refs: []
key: p3
vars:
  phase: P3
defaults:
  template: work-on-task
---
No Task is worked on preconditions that no longer hold: every Task with a prompt passes a Preflight before its work and again after its preconditions changed, and a Task waits on its own while a ticket that concerns it is undecided, without stopping the line. Built on the at-task side, without prompt-runner. See architecture/roadmap/phase-3-preflight-and-waits.md and the tickets it links, above all [Enforcing Preflight and ticket waits in at-task](roadmap/ticket/TICKET-0120-enforcing-preflight-and-ticket-waits-in.md), [An uninterrupted Task List](roadmap/ticket/TICKET-0116-an-uninterrupted-task-list.md) and the Detailing ticket of P3 that each Task names as an input.

How to work on a Task of this Group:

- Read CLAUDE.md and tools/CLAUDE.md first.{{ if not (has "no-code" .task.labels) }} Build and test with `mvn verify` through the Bash tool (see "Environment gotchas (Windows)" in CLAUDE.md); it is green before you start and when you finish.{{ end }}
- Set AGENT_TOOLS_COMMON_AUTHOR=agent:<role> for every at-task, at-doc, at-spec, at-roadmap and at-wayfinder call; the role is in the frontmatter of the Task's file.
- Work on a branch `p3/<short-name>` off the current main.
{{ if not (has "no-code" .task.labels) }}- Work test-first. Test CLI behaviour end to end through CliHarness in a scratch Workspace; tests never touch the repo's own docs/, tasks/ or roadmap/.
- Check the `--format md` output of every new or changed command.
{{ end }}- Name in the finish summary what a reviewer should look at beyond the Task's outputs.
- After finish, stop: commit and open the PR only when the human has reviewed the Task and asks for it.