---
id: G-01M841HHTV9KHHSN36C4BMWXHF
handle: G-0002
type: group
title: P2b - roadmap Tool
status: enabled
revision: 3
created: 2026-11-23T11:09:31.373751800Z
updated: 2026-11-27T13:19:17.895043400Z
author: agent:meta
refs: []
key: p2b
vars:
  phase: P2b
defaults:
  template: work-on-task
---
Decide with a Tool of its own: Roadmaps with Map and decision tickets in their own store, apart from the Task List and the doc store, usable by the wayfinder skill in Claude Code. See architecture/roadmap/phase-2b-roadmap.md and the tickets it links, above all [Moving shared machinery into common](roadmap/ticket/TICKET-0058-moving-shared-machinery-into-common.md), [The roadmap contract](roadmap/ticket/TICKET-0059-the-roadmap-contract.md) and [Detailing P2b](roadmap/ticket/TICKET-0076-detailing-p2b.md).

How to work on a Task of this Group:

- Read CLAUDE.md and tools/CLAUDE.md first.{{ if not (has "no-code" .task.labels) }} Build and test with `mvn verify` through the Bash tool (see "Environment gotchas (Windows)" in CLAUDE.md); it is green before you start and when you finish.{{ end }}
- Set AGENT_TOOLS_COMMON_AUTHOR=agent:<role> for every at-task, at-doc, at-spec, at-roadmap and at-wayfinder call; the role is in the frontmatter of the Task's file.
- Work on a branch `p2b/<short-name>` off the current main.
{{ if not (has "no-code" .task.labels) }}- Work test-first. Test CLI behaviour end to end through CliHarness in a scratch Workspace; tests never touch the repo's own docs/, tasks/ or roadmap/.
- Check the `--format md` output of every new or changed command.
{{ end }}- Name in the finish summary what a reviewer should look at beyond the Task's outputs.
- After finish, stop: commit and open the PR only when the human has reviewed the Task and asks for it.