---
id: G-01M9TAFCJWPGVA2FS5V9TJS4CH
handle: G-0008
type: group
title: P6 - The new Tools
status: enabled
revision: 1
created: 2026-12-14T13:04:36.986059900Z
updated: 2026-12-14T13:04:36.986059900Z
author: agent:meta
refs: []
key: p6
vars:
  phase: P6
defaults:
  template: work-on-task
---
The Tools that run Agents and know a Workspace's sources: `at-prompt-runner` (`run` per Stage, `run --ticket`, `next`, the exec adapter for Command Tasks), `at-workspace` (`init`, `status`) and the `facts` Tool exposed as `at-source-inventory`; before them the four fixes the phase file gives to P6. See architecture/roadmap/phase-6-the-new-tools.md and the tickets it links, above all [prompt-runner and source-inventory in P6](roadmap/ticket/TICKET-0155-prompt-runner-and-source-inventory-in-p6.md) and the Detail ticket of P6 that each Task names as an input.

How to work on a Task of this Group:

- Read CLAUDE.md and tools/CLAUDE.md first.{{ if not (has "no-code" .task.labels) }} Build and test with `mvn verify` through the Bash tool (see "Environment gotchas (Windows)" in CLAUDE.md); it is green before you start and when you finish.{{ end }}
- Set AGENT_TOOLS_COMMON_AUTHOR=agent:<role> for every at-task, at-doc, at-spec, at-roadmap and at-wayfinder call; the role is in the frontmatter of the Task's file.
- Work on a branch `p6/<short-name>` off the current main.
{{ if not (has "no-code" .task.labels) }}- Work test-first. Test CLI behaviour end to end through CliHarness in a scratch Workspace; tests never touch the repo's own docs/, tasks/ or roadmap/.
- Run no real Agent: the prompt-runner is tested with the `stub` adapter, the `claude` adapter against recorded output only.
- Check the `--format md` output of every new or changed command.
- Help texts (the contracts) cite no tickets; javadoc cites decision tickets only, never Detail tickets (TICKET-0138 item 6).
{{ end }}- Name in the finish summary what a reviewer should look at beyond the Task's outputs.
- After finish, stop: commit and open the PR only when the human has reviewed the Task and asks for it.