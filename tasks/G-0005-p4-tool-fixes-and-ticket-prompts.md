---
id: G-01M906KE92CQY8BDAGZ5SZY1M4
handle: G-0005
type: group
title: P4 - Tool fixes and ticket Prompts
status: enabled
revision: 2
created: 2026-12-04T09:36:40.253992700Z
updated: 2026-12-04T09:37:10.674208700Z
author: agent:meta
refs: []
key: p4
vars:
  phase: P4
defaults:
  template: work-on-task
---
The existing Tools close the gaps the P2b and P3 reviews left and the small tickets that P3b was to decide, and `at-template` renders a Prompt for a ticket; the Transformation Plan follows the new phase list. The first phase of Tools first. See architecture/roadmap/phase-4-tool-fixes-and-ticket-prompts.md and the tickets it links, above all [Tools first: renumbering the phases after P3](roadmap/ticket/TICKET-0138-tools-first-renumbering-the-phases-after.md) and the Detail ticket of P4 that each Task names as an input.

How to work on a Task of this Group:

- Read CLAUDE.md and tools/CLAUDE.md first.{{ if not (has "no-code" .task.labels) }} Build and test with `mvn verify` through the Bash tool (see "Environment gotchas (Windows)" in CLAUDE.md); it is green before you start and when you finish.{{ end }}
- Set AGENT_TOOLS_COMMON_AUTHOR=agent:<role> for every at-task, at-doc, at-spec, at-roadmap and at-wayfinder call; the role is in the frontmatter of the Task's file.
- Work on a branch `p4/<short-name>` off the current main.
{{ if not (has "no-code" .task.labels) }}- Work test-first. Test CLI behaviour end to end through CliHarness in a scratch Workspace; tests never touch the repo's own docs/, tasks/ or roadmap/.
- Check the `--format md` output of every new or changed command.
- Help texts (the contracts) cite no tickets; javadoc cites decision tickets only, never Detail tickets (TICKET-0138 item 6).
{{ end }}- Name in the finish summary what a reviewer should look at beyond the Task's outputs.
- After finish, stop: commit and open the PR only when the human has reviewed the Task and asks for it.