---
id: G-01MB6A7Y3T1KG8HX2T09RZ3KX0
handle: G-0011
type: group
title: P8 - Analysis-at-scale Tools
status: enabled
revision: 4
created: 2026-12-31T15:07:07.774427753Z
updated: 2026-12-31T15:33:02.774826931Z
author: agent:meta
refs: []
key: p8
vars:
  phase: P8
defaults:
  template: work-on-task
interaction-mode: co-work
---
The deterministic Tools for reconstructing large legacy codebases: Extractors, chunks and `at-facts`, `at-reflexion` with its Document Types, merging Findings, and repeating Loops, scope and token batching in the Task model. See architecture/roadmap/phase-8-analysis-at-scale-tools.md and the Detail ticket of P8 that each Task names as an input.

How to work on a Task of this Group:

- Read CLAUDE.md first{{ if not (has "no-code" .task.labels) }}, and tools/CLAUDE.md. Build and test with `mvn verify` (on Windows see "Environment gotchas (Windows)" in CLAUDE.md); it is green when you finish. Before you start, run no full build when `main` is known to be green (CI passed on exactly the commit your branch starts from, or, while there is no CI run for it, a full `mvn verify` did), only `mvn package -DskipTests`, so that `dist/` is current. While working, run only the affected tests; the full build runs once at the end, after your last change. A Task that changes only text needs no full build, only the checks tools/CLAUDE.md names ([Building and testing while working on a Task](roadmap/ticket/TICKET-0194-building-and-testing-while-working-on-a.md)){{ end }}.
- Set AGENT_TOOLS_COMMON_AUTHOR=agent:<role> for every at-task, at-doc, at-spec, at-roadmap and at-wayfinder call; the role is in the frontmatter of the Task's file.
- Work on the branch `p8/group`: the whole Group shares it, one commit per Task, made by the main session once the Task is `done`.
{{ if not (has "no-code" .task.labels) }}- Work test-first. Test CLI behaviour end to end through CliHarness in a scratch Workspace; tests never touch the repo's own docs/, tasks/ or roadmap/.
- at-prompt-runner starts no real Agent: tests take the Agent's part through the Agent Commands or the `stub` adapter. Never run `at-prompt-runner loop` on this repository's own Workspace.
- Test sources (code, SQL, configuration to scan) are small and made up for the purpose, never taken from the Test Project; nothing specific to one codebase enters the framework.
- Check the `--format md` output of every new or changed command.
- Help texts (the contracts) cite no tickets; javadoc cites decision tickets only, never Detail tickets.
{{ end }}- Name in the finish summary what a reviewer should look at beyond the Task's outputs.
- After finish, stop: commit nothing and open no PR yourself; the PR comes when the Group is done, or earlier when the human asks.

## History

- 2026-12-31T15:07:14.915871969Z r2 agent:meta workmode lifecycle — supported: Work on p8
- 2026-12-31T15:33:02.772824074Z r4 agent:meta workmode lifecycle — co-work: Please swicht to co-work
