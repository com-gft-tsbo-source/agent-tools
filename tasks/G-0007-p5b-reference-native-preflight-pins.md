---
id: G-01M9D2PT2AZ656PKW5JXZ8J5ZW
handle: G-0007
type: group
title: P5b - Reference-native Preflight Pins
status: enabled
revision: 1
created: 2026-12-09T09:38:43.942491000Z
updated: 2026-12-09T09:38:43.942491000Z
author: agent:meta
refs: []
key: p5b
vars:
  phase: P5b
defaults:
  template: work-on-task
---
One place for the Pins of a Document: the Preflight Pin moves into the Task's `refs`, the Task keeps a Preflight Validation Record, and `at-migrate preflight-pins` converts the existing Tasks; what Preflight, readiness and scheduling do stays the same. Inserted between P5 and P6 as P2b was. See architecture/roadmap/phase-5b-reference-native-preflight-pins.md and the tickets it links, above all [Reference-native Preflight Pins](roadmap/ticket/TICKET-0149-reference-native-preflight-pins.md) and the Detail ticket of P5b that each Task names as an input.

How to work on a Task of this Group:

- Read CLAUDE.md and tools/CLAUDE.md first.{{ if not (has "no-code" .task.labels) }} Build and test with `mvn verify` through the Bash tool (see "Environment gotchas (Windows)" in CLAUDE.md); it is green before you start and when you finish.{{ end }}
- Set AGENT_TOOLS_COMMON_AUTHOR=agent:<role> for every at-task, at-doc, at-spec, at-roadmap and at-wayfinder call; the role is in the frontmatter of the Task's file.
- Work on a branch `p5b/<short-name>` off the current main.
{{ if not (has "no-code" .task.labels) }}- Work test-first. Test CLI behaviour end to end through CliHarness in a scratch Workspace; tests never touch the repo's own docs/, tasks/ or roadmap/.
- Check the `--format md` output of every new or changed command.
- Help texts (the contracts) cite no tickets; javadoc cites decision tickets only, never Detail tickets (TICKET-0138 item 6).
{{ end }}- Name in the finish summary what a reviewer should look at beyond the Task's outputs.
- After finish, stop: commit and open the PR only when the human has reviewed the Task and asks for it.