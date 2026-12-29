---
id: G-01MB11VZ986PPQAVJAR456K256
handle: G-0010
type: group
title: P7 - Orchestration Tools
status: enabled
revision: 1
created: 2026-12-29T14:04:34.988234578Z
updated: 2026-12-29T14:04:34.988234578Z
author: agent:wayfinder
refs: []
key: p7
vars:
  phase: P7
defaults:
  template: work-on-task
---
The prompt-runner loops a Transformation headlessly over both stores and stops when the human is needed. See architecture/roadmap/phase-7-orchestration-tools.md.

This Group holds only its Detail Task, which derives the others and completes these rules.

How to work on a Task of this Group:

- Read CLAUDE.md first, and tools/CLAUDE.md before you work on code.
- Set AGENT_TOOLS_COMMON_AUTHOR=agent:<role> for every at-task, at-doc, at-spec, at-roadmap and at-wayfinder call; the role is in the frontmatter of the Task's file.
- Work on a branch `p7/<short-name>` off the current main.