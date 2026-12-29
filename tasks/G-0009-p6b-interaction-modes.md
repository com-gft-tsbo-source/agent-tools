---
id: G-01MB11VY30R3NWQ2RPBQ57332P
handle: G-0009
type: group
title: P6b - Interaction Modes
status: enabled
revision: 1
created: 2026-12-29T14:04:33.763913636Z
updated: 2026-12-29T14:04:33.763913636Z
author: agent:wayfinder
refs: []
key: p6b
vars:
  phase: P6b
defaults:
  template: work-on-task
---
How much the work on Tasks and Groups involves the human: the modes `co-work`, `supported` and `automatic`, as [Interaction Modes](roadmap/ticket/TICKET-0183-interaction-modes.md) decides. See architecture/roadmap/phase-6b-interaction-modes.md.

This Group is worked in the way before the modes exist, with the human in every Preflight, approval and review. Its Detail Task completes these rules.

How to work on a Task of this Group:

- Read CLAUDE.md first, and tools/CLAUDE.md before you work on code.
- Set AGENT_TOOLS_COMMON_AUTHOR=agent:<role> for every at-task, at-doc, at-spec, at-roadmap and at-wayfinder call; the role is in the frontmatter of the Task's file.
- Work on a branch `p6b/<short-name>` off the current main.
- Name in the finish summary what a reviewer should look at beyond the Task's outputs.
- After finish, stop: commit and open the PR only when the human has reviewed the Task and asks for it.