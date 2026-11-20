---
id: T-01M75EDDVPNZGVNP1MXTK3N7AG
handle: T-0009
type: task
title: Write the framework's Transformation Plan
status: done
revision: 10
created: 2026-11-11T13:58:00.330217900Z
updated: 2026-11-20T11:36:20.565109000Z
author: agent:meta
refs:
  - id: T-01M75EDBXVBS4069041CR026AX
    rel: depends-on
  - id: T-01M75EDDC986HWTK6YR9P9DBHG
    rel: depends-on
group: p2
role: author
review: human
rework: 0
attempts: 0
blockers: []
template: work-on-task
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/069-the-framework-s-transformation-plan.md
  - name: self-hosting
    glob: architecture/roadmap/tickets/010-self-hosting-workspace.md
  - name: roadmap
    glob: architecture/roadmap/tickets/047-the-build-roadmap-as-documents.md
  - name: prompt-inventory
    glob: architecture/roadmap/tickets/009-prompt-inventory.md
  - name: phases
    glob: architecture/roadmap/phase-*.md
  - name: schema
    glob: dist/types/transformation-plan.schema.json
  - name: brief
    id: BRIEF-0001
outputs:
  - type: transformation-plan
---
Write the framework's Transformation Plan: a `transformation-plan` Document whose Groups are the phases from P2 on, derived from the `phases` input. The decisions are in the `decision` input ([The framework's Transformation Plan](architecture/roadmap/tickets/069-the-framework-s-transformation-plan.md)), which refines item 2 of the `self-hosting` input and amends item 5 of the `roadmap` input. The Plan is a working input and a rolling-wave outline (`roadmap` item 13): from P5 on, `meta/plan-tasks` and the "Detail Group N" step read it for a Group's goal, its place in the order and where its details are. It is not a copy of the phase files. This Task changes no code and no file outside `docs/transformation-plan/`.

## Scope

1. **Create** the Plan with `at-doc create --type transformation-plan --title "agent-tools framework" --body @<file>`, the JSON request holding the `refs`. Read the `schema` input first; it needs no fields beyond the defaults.
2. **Refs**: `derives-from` T-0009 (the output requires it) and `depends-on` the `brief` input (BRIEF-0001), named `brief`. No ADR refs: they come in through the Brief.
3. **Body**, in exactly these four sections, written for an Agent that plans one Group:
   - `## Purpose`: what this Transformation builds, in one paragraph, citing the Brief reference-style as `[BRIEF-0001][brief]`.
   - `## Before this Plan`: one line that P0 and P1 were done before the Task List existed; they are no Groups.
   - `## Groups`: one `### <key>: <title>` per Group in this Planned Order: `p2`, `p2b`, `p3`, `p4`, `p5`, `p6`, `p7`, one per phase file. Each holds **Goal** (one sentence, from the phase file's goal), **Scope** (one paragraph of outline), **Depends on** (earlier Groups by key) and **Details** (a plain inline link to the phase file). Take the `p2` title from the existing Group G-0001. Do not copy deliverables or "done when": the phase files stay the authority for them.
   - `## Rolling wave`: a Group is detailed just before it starts: its open decisions are settled, its at-task Group is created and its Tasks are derived from it. The Plan is superseded only when the Group list changes (a Group added, removed or reordered, a goal changed, a key renamed), not when a phase file's scope or deliverables change.
   Record no progress (no "done", "in progress", "next"): the Task List shows it. Add no Evidence Anchors. Create no at-task Groups. Do not add a `transformation-plan.body.md` skeleton and do not change the schema.
4. **Record** the body edit with `at-doc revise <PLAN> --revision <n>`.

## Checks

There are no tests, since no code changes. Run `mvn verify` once, only to build `dist/`. Then:

- `at-doc lint <PLAN>` reports no errors; fix and `revise` until it does.
- `at-doc show <PLAN> --format md` reads well: the four sections, seven Groups in order, the resolved `brief` ref.
- Every phase file from P2 on has exactly one Group, and every Group links an existing phase file.
- `at-doc submit <PLAN> --revision <n>` moves it to review; then `at-task finish`.

Do not approve the Plan. After the finish the human reviews the Task with a Review Report and then approves the Plan with `at-doc approve`, which meets P2's "done when" 8. Name both steps in the finish summary.

## History

- 2026-11-11T13:58:00.307653300Z agent:meta — created
- 2026-11-12T09:19:58.461202300Z agent:meta — updated depends-on
- 2026-11-12T09:20:23.911776Z agent:meta — updated depends-on
- 2026-11-12T11:27:13.210698600Z agent:meta — updated template
- 2026-11-12T11:28:16.537295500Z agent:meta — updated inputs, outputs
- 2026-11-19T12:48:30.791457200Z human:tsbo — updated description
- 2026-11-20T10:31:02.848206500Z agent:meta — updated description, inputs, outputs
- 2026-11-20T11:19:33.821380000Z agent:author [open → in-progress] — started
- 2026-11-20T11:19:58.136713800Z agent:author — Read the inputs; built dist with mvn verify; created the Plan with refs derives-from T-0009 and depends-on BRIEF-0001 as brief.
- 2026-11-20T11:20:35.123619500Z agent:author — Wrote the body (Purpose, Before this Plan, seven Groups p2..p7 with Goal, Scope, Depends on, Details, Rolling wave); revised to revision 2; lint clean; every phase file from P2 on has one Group and every link resolves.
- 2026-11-20T11:20:37.866509500Z agent:author [in-progress → in-review] — finished: PLAN-0001 (agent-tools framework) is written, lint-clean and in review; next the human reviews T-0009 with a Review Report and then approves the Plan with at-doc approve PLAN-0001 --revision 3 (P2 done-when 8); beyond the output, check the Depends on lines (p3 after p2b, p6 and p7 both after p5) and that each Scope stays an outline of its phase file.; waiting for review
- 2026-11-20T11:36:20.565109000Z human:tsbo [in-review → done] — approved in REVIEW-0029
