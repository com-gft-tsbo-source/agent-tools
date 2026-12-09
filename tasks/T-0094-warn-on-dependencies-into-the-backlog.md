---
id: T-01M906QR8ZMQTXJ3PT8N0MNB1C
handle: T-0094
type: task
title: Warn on dependencies into the Backlog
status: done
revision: 9
created: 2026-12-04T09:39:01.561723900Z
updated: 2026-12-09T13:30:20.452057500Z
author: agent:meta
refs:
  - id: T-01M906QK92ZPKWFFVRP2N424P0
    rel: depends-on
    handle: T-0093
  - id: TICKET-01M906V39HH12SPYGEXTP69KQV
    rel: input
    handle: TICKET-0139
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPYGVMVSNAJQ745XZ0J7
    rel: input
    handle: TICKET-0094
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M906V39HH12SPYGEXTP69KQV
    rel: detailed-by
    handle: TICKET-0139
    pins:
      preflight:
        revision: 3
group: p4
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-4-tool-fixes-and-ticket-prompts.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0139-*.md
  - name: ticket
    glob: roadmap/ticket/TICKET-0094-*.md
outputs:
  - path: CONTEXT.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v1
---
Build [A Group for open points](roadmap/ticket/TICKET-0094-a-group-for-open-points.md) (input `ticket`): no new mechanism, the Backlog is a disabled Group (by convention `backlog`). `at-task lint` warns when a work entry (Task, Set or Loop) of an enabled Group has a `depends-on` to a work entry of a disabled Group: `depends-on <Handle> is in the disabled Group <Group Handle>.` It warns whatever the target's state, a final one included, and independently of the error `depends-on <Handle> is in a later Group.`: a target in a later disabled Group (a Backlog kept last) gets both. `CONTEXT.md` gets the term Backlog: a disabled Group, kept last, that holds open points no Agent works on until the human moves them into a phase with `at-task update --group`. Remove `backlog` from the _Avoid_ lines of Frontier, Fog of war and Task List, keeping their other words.

Tests: the warning on a scratch Workspace, for a Task and for a Set or Loop on either side, and for a done target; both the warning and the error for a target in a later disabled Group; none when both Groups are enabled or both disabled.

## History

- 2026-12-04T09:39:01.510365200Z r1 agent:meta create content — created
- 2026-12-04T22:24:50.055898018Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-04T22:24:59.601415028Z r3 agent:coder refine content {description} — refined
- 2026-12-04T22:25:01.538905214Z agent:coder log lifecycle — Preflight: remove 'backlog' from the _Avoid_ lines of Frontier, Fog of war and Task List in CONTEXT.md
- 2026-12-04T22:25:03.705335551Z agent:coder log lifecycle — Preflight: report the disabled-Group warning and the later-Group error independently; both for a Backlog kept last
- 2026-12-04T22:25:05.849697394Z agent:coder log lifecycle — Preflight: the warning covers Tasks, Sets and Loops on both sides, like the existing depends-on checks
- 2026-12-04T22:25:08.078323700Z agent:coder log lifecycle — Preflight: warn whatever the target's state, a done one included
- 2026-12-04T22:25:14.129786255Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight settled four points with the human (backlog off the _Avoid_ lines, warning independent of the later-Group error, Sets and Loops covered, final targets included) and refined the description and tests.; waiting for approval
- 2026-12-04T22:29:25.666196996Z r5 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-04T22:29:32.927933517Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-04T22:36:01.443043783Z agent:coder log lifecycle — lint warns on a depends-on from an enabled Group into a disabled one (ReadModel.lint), tests in GroupsCliTest.Backlog, contract description extended; CONTEXT.md defines Backlog and drops backlog from three Avoid lines; mvn verify green, md output checked
- 2026-12-04T22:36:04.424470141Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: lint warns on a depends-on from an enabled into a disabled Group (Tasks, Sets, Loops, any target state, alongside the later-Group error) and CONTEXT.md defines Backlog; beyond the outputs a reviewer should look at ReadModel.lint, GroupsCliTest.Backlog and the lint description in openapi.yaml, and note that Planning.checkGroupOrder checks only Tasks' depends-on, not Sets' and Loops'.; waiting for review
- 2026-12-04T22:37:37.906189144Z r8 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0092
- 2026-12-09T13:30:20.452057500Z r9 human:tsbo migrate lifecycle — moved the Preflight Pin into the refs
