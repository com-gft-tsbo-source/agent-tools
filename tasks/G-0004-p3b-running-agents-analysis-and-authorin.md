---
id: G-01M8Y1K0AVEK4GJZ4R43Q16VSG
handle: G-0004
type: group
title: P3b - Detail P3b (renumbered to P4-P6 and P9 by TICKET-0138)
status: enabled
revision: 2
created: 2026-12-03T13:30:34.204946800Z
updated: 2026-12-04T09:55:05.782666600Z
author: agent:meta
refs: []
key: p3b
vars:
  phase: P3b
defaults:
  template: work-on-task
---
Run single Agents reproducibly and produce the first analysis documents and specs from a legacy codebase, built on the Preflight and ticket waits of P3. See architecture/roadmap/phase-3-analysis-and-authoring.md and the tickets it links.

How to work on a Task of this Group:

- Read CLAUDE.md and tools/CLAUDE.md first.{{ if not (has "no-code" .task.labels) }} Build and test with `mvn verify` through the Bash tool (see "Environment gotchas (Windows)" in CLAUDE.md); it is green before you start and when you finish.{{ end }}
- Set AGENT_TOOLS_COMMON_AUTHOR=agent:<role> for every at-task, at-doc, at-spec, at-roadmap and at-wayfinder call; the role is in the frontmatter of the Task's file.
- Work on a branch `p3b/<short-name>` off the current main.
{{ if not (has "no-code" .task.labels) }}- Work test-first. Test CLI behaviour end to end through CliHarness in a scratch Workspace; tests never touch the repo's own docs/, tasks/ or roadmap/.
- Check the `--format md` output of every new or changed command.
{{ end }}- Name in the finish summary what a reviewer should look at beyond the Task's outputs.
- After finish, stop: commit and open the PR only when the human has reviewed the Task and asks for it.