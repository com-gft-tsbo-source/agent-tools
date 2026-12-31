---
id: G-01MB11VZ986PPQAVJAR456K256
handle: G-0010
type: group
title: P7 - Orchestration Tools
status: enabled
revision: 3
created: 2026-12-29T14:04:34.988234578Z
updated: 2026-12-30T22:50:46.477553789Z
author: agent:wayfinder
refs: []
key: p7
vars:
  phase: P7
defaults:
  template: work-on-task
interaction-mode: automatic
---
The prompt-runner loops a Transformation headlessly over both stores and stops when the human is needed, as [The loop of at-prompt-runner](roadmap/ticket/TICKET-0197-the-loop-of-at-prompt-runner.md) decides. See architecture/roadmap/phase-7-orchestration-tools.md and the Detail ticket of P7 that each Task names as an input.

The first ordinary Task of this Group (T-0156 at its Detailing) is worked with "Complete T-NNNN" before a Group keyword is used; the human then reads its Clarifications and its Review Report.

How to work on a Task of this Group:

- Read CLAUDE.md first{{ if not (has "no-code" .task.labels) }}, and tools/CLAUDE.md. Build and test with `mvn verify` (on Windows see "Environment gotchas (Windows)" in CLAUDE.md); it is green when you finish. Before you start, run no full build when `main` is known to be green (CI passed on exactly the commit your branch starts from, or, while there is no CI run for it, a full `mvn verify` did), only `mvn package -DskipTests`, so that `dist/` is current. While working, run only the affected tests; the full build runs once at the end, after your last change. A Task that changes only text needs no full build, only the checks tools/CLAUDE.md names ([Building and testing while working on a Task](roadmap/ticket/TICKET-0194-building-and-testing-while-working-on-a.md)){{ end }}.
- Set AGENT_TOOLS_COMMON_AUTHOR=agent:<role> for every at-task, at-doc, at-spec, at-roadmap and at-wayfinder call; the role is in the frontmatter of the Task's file.
- Work on a branch `p7/<short-name>` off the current main.
{{ if not (has "no-code" .task.labels) }}- Work test-first. Test CLI behaviour end to end through CliHarness in a scratch Workspace; tests never touch the repo's own docs/, tasks/ or roadmap/.
- at-prompt-runner starts no real Agent: tests take the Agent's part through the Agent Commands or the `stub` adapter. Never run `at-prompt-runner loop` on this repository's own Workspace.
- Check the `--format md` output of every new or changed command.
- Help texts (the contracts) cite no tickets; javadoc cites decision tickets only, never Detail tickets.
{{ end }}- Name in the finish summary what a reviewer should look at beyond the Task's outputs.
- After finish, stop: commit and open the PR only when the human has reviewed the Task and asks for it.

## History

- 2026-12-30T22:50:46.476372470Z r3 human:brunko workmode lifecycle — automatic: Complete group p7
