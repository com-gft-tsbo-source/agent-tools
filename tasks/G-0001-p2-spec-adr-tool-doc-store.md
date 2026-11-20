---
id: G-01M75ED9EXBYNJAKXV3J9KCDE1
handle: G-0001
type: group
title: P2 - spec/ADR Tool + doc store
status: enabled
revision: 5
created: 2026-11-11T13:57:55.806274900Z
updated: 2026-11-20T14:43:16.904253800Z
author: agent:meta
refs: []
key: p2
vars:
  phase: P2
defaults:
  template: work-on-task
---
Manage specs, ADRs and all other Documents in the Workspace; validate Document Types and links. See architecture/roadmap/phase-2-specs-and-documents.md and the tickets it links.

How to work on a Task of this Group:

- Read CLAUDE.md and tools/CLAUDE.md first.{{ if not (has "no-code" .task.labels) }} Build and test with `mvn verify` through the Bash tool (see "Environment gotchas (Windows)" in CLAUDE.md); it is green before you start and when you finish.{{ end }}
- Set AGENT_TOOLS_COMMON_AUTHOR=agent:<role> for every at-task, at-doc and at-spec call; the role is in the frontmatter of the Task's file.
- Work on a branch `p2/<short-name>` off the current main.
{{ if not (has "no-code" .task.labels) }}- Work test-first. Test CLI behaviour end to end through CliHarness in a scratch Workspace; tests never touch the repo's own docs/ or tasks/.
- Check the `--format md` output of every new or changed command.
{{ end }}- Name in the finish summary what a reviewer should look at beyond the Task's outputs.
- After finish, stop: commit and open the PR only when the human has reviewed the Task and asks for it.