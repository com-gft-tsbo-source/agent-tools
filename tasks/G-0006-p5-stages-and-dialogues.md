---
id: G-01M96H86N6EPF6WV8S7T9NSR9C
handle: G-0006
type: group
title: P5 - Stages and Dialogues
status: enabled
revision: 1
created: 2026-12-06T20:38:12.906447661Z
updated: 2026-12-06T20:38:12.906447661Z
author: agent:meta
refs: []
key: p5
vars:
  phase: P5
defaults:
  template: work-on-task
---
`at-task` knows every Stage of a Task and every way a Task waits for the human: the Quality check after the Execute Run, and Dialogues that never stop the line. The second phase of Tools first. See architecture/roadmap/phase-5-stages-and-dialogues.md and the tickets it links, above all [Stages and Dialogues in the one value](roadmap/ticket/TICKET-0142-stages-and-dialogues-in-the-one-value.md) and the Detail ticket of P5 that each Task names as an input.

How to work on a Task of this Group:

- Read CLAUDE.md and tools/CLAUDE.md first.{{ if not (has "no-code" .task.labels) }} Build and test with `mvn verify` through the Bash tool (see "Environment gotchas (Windows)" in CLAUDE.md); it is green before you start and when you finish.{{ end }}
- Set AGENT_TOOLS_COMMON_AUTHOR=agent:<role> for every at-task, at-doc, at-spec, at-roadmap and at-wayfinder call; the role is in the frontmatter of the Task's file.
- Work on a branch `p5/<short-name>` off the current main.
{{ if not (has "no-code" .task.labels) }}- Work test-first. Test CLI behaviour end to end through CliHarness in a scratch Workspace; tests never touch the repo's own docs/, tasks/ or roadmap/.
- Check the `--format md` output of every new or changed command.
- Help texts (the contracts) cite no tickets; javadoc cites decision tickets only, never Detail tickets (TICKET-0138 item 6).
{{ end }}- Name in the finish summary what a reviewer should look at beyond the Task's outputs.
- After finish, stop: commit and open the PR only when the human has reviewed the Task and asks for it.