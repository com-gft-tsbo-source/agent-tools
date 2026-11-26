---
id: T-01M841PYFVEQ939C1F1S5ZVH9H
handle: T-0045
type: task
title: Adapt setup with the tracker doc, wayfinder and prototype
status: open
revision: 2
created: 2026-11-23T11:12:28.171323800Z
updated: 2026-11-26T14:46:20.101499900Z
author: agent:meta
refs:
  - id: T-01M841PMFE9RQQ4ZJK85CRF10F
    rel: depends-on
    handle: T-0040
  - id: T-01M841PRV76E198FT81T5VRXS1
    rel: depends-on
    handle: T-0042
  - id: T-01M841PTQCCY3251RWYPS4HM8M
    rel: depends-on
    handle: T-0043
  - id: T-01M841PWFMZPHKVGV1CSDJAKH0
    rel: depends-on
    handle: T-0044
group: p2b
role: author
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/076-detailing-p2b.md
  - name: tracker
    glob: architecture/roadmap/tickets/060-a-tracker-doc-for-the-wayfinder-skill.md
  - name: skills
    glob: architecture/roadmap/tickets/062-adapted-upstream-skills.md
  - name: contract
    glob: architecture/roadmap/tickets/059-the-roadmap-contract.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
  - name: grilling
    glob: plugins/core/skills/grilling/SKILL.md
outputs:
  - path: plugins/core/skills/setup-matt-pocock-skills/issue-tracker-agent-tools.md
  - path: plugins/core/skills/setup-matt-pocock-skills/ADAPTATIONS.md
  - path: plugins/core/skills/wayfinder/ADAPTATIONS.md
  - path: plugins/core/skills/prototype/ADAPTATIONS.md
  - path: patches/setup-matt-pocock-skills.patch
  - path: patches/wayfinder.patch
  - path: patches/prototype.patch
  - path: architecture/README.md
rework: 0
attempts: 0
blockers: []
---
Make the wayfinder skill run on `at-roadmap`, as [A tracker doc for the wayfinder skill](architecture/roadmap/tickets/060-a-tracker-doc-for-the-wayfinder-skill.md) (input `tracker`), [Adapted upstream skills](architecture/roadmap/tickets/062-adapted-upstream-skills.md) (input `skills`) and [Detailing P2b](architecture/roadmap/tickets/076-detailing-p2b.md) items 4, 5 and 7 (input `decision`) decide:

- `setup-matt-pocock-skills`: `issue-tracker-agent-tools.md` with the 'Wayfinding operations' mapped onto `at-roadmap` (the list in 060, plus the `part-of` ref on `ticket create`, `ticket withdraw` for a deleted ticket, `log` after each round, `rule-out` for Out of scope; [The roadmap contract](architecture/roadmap/tickets/059-the-roadmap-contract.md), input `contract`); the GitHub, GitLab and local trackers and the triage labels removed; a minimal Workspace where `.agent-tools/` is missing; setup writes `docs/agents/issue-tracker.md`.
- `wayfinder`: calls fully qualified (`agent-tools-core:<name>`); research subagents push no branch, their findings go into the ticket's Resolution via `at-roadmap resolve`, longer material into a Research Note; prototype tickets keep their artifact in the Workspace or a scratch directory, linked from the Resolution. For a HITL ticket and for the Map, wayfinder invokes `agent-tools-core:grilling` with the subject's Handle, the purpose, the Run and the frame, as its 'Starting a session' says (input `grilling`, [Detailing the grilling adaptation](architecture/roadmap/tickets/106-detailing-the-grilling-adaptation.md)), and turns the points it parks into open tickets or fog on the Map.
- `prototype`: step 6 only, without a branch or an issue, as above; the rest stays for P3.
- `at-roadmap` is called from `dist/bin` or the `PATH`; `plugins/core/` holds no launchers. Bring the `plugins/core/` and `plugins/framework/` lines of `architecture/README.md` in line (P2 review finding 18).

`ADAPTATIONS.md`, `refresh.sh` and `check.sh` for all three skills. Codebase-agnostic.

## History

- 2026-11-23T11:12:28.152055700Z agent:meta — created
- 2026-11-26T14:46:20.099997900Z r2 agent:meta — updated description, inputs
