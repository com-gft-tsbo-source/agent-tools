---
id: T-01M7WX4XXHK7VPGBW12SDAAAZ5
handle: T-0043
type: task
title: Adapt setup with the tracker doc, and wayfinder
status: open
revision: 1
created: 2026-11-20T16:38:02.429922300Z
updated: 2026-11-20T16:38:02.429922300Z
author: agent:meta
refs:
  - id: T-01M7WX4PC7630K5FM1DAJX0PTT
    rel: depends-on
  - id: T-01M7WX4T58GFDPFTVC0T18A1Z9
    rel: depends-on
  - id: T-01M7WX4W04DRF4KN3XQ3QJV8A8
    rel: depends-on
group: p2b
role: author
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/075-detailing-p2b.md
  - name: tracker
    glob: architecture/roadmap/tickets/060-a-tracker-doc-for-the-wayfinder-skill.md
  - name: skills
    glob: architecture/roadmap/tickets/062-adapted-upstream-skills.md
  - name: contract
    glob: architecture/roadmap/tickets/059-the-roadmap-contract.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
outputs:
  - path: plugins/core/skills/setup-matt-pocock-skills/issue-tracker-agent-tools.md
  - path: plugins/core/skills/setup-matt-pocock-skills/ADAPTATIONS.md
  - path: plugins/core/skills/wayfinder/ADAPTATIONS.md
  - path: patches/setup-matt-pocock-skills.patch
  - path: patches/wayfinder.patch
  - path: architecture/README.md
rework: 0
attempts: 0
blockers: []
---
Make the wayfinder skill run on `at-roadmap`, as [A tracker doc for the wayfinder skill](architecture/roadmap/tickets/060-a-tracker-doc-for-the-wayfinder-skill.md) (input `tracker`), [Adapted upstream skills](architecture/roadmap/tickets/062-adapted-upstream-skills.md) (input `skills`) and [Detailing P2b](architecture/roadmap/tickets/075-detailing-p2b.md) items 4-6 (input `decision`) decide:

- `setup-matt-pocock-skills`: `issue-tracker-agent-tools.md` with the "Wayfinding operations" mapped onto `at-roadmap` (the list in 060, plus `ticket withdraw` for a deleted ticket, `log` after each round, `rule-out` for Out of scope); the GitHub, GitLab and local trackers and the triage labels removed; a minimal Workspace where `.agent-tools/` is missing; setup writes `docs/agents/issue-tracker.md`.
- `wayfinder`: calls fully qualified; research subagents push no branch, their findings go into the ticket's Resolution via `at-roadmap resolve`, longer material into a Document written with `at-doc`.
- `at-roadmap` is called from `dist/bin` or the `PATH`; `plugins/core/` holds no launchers. Bring the `plugins/core/` and `plugins/framework/` lines of `architecture/README.md` in line (P2 review finding 18).

`ADAPTATIONS.md`, `refresh.sh` and `check.sh` for both skills. Codebase-agnostic.

## History

- 2026-11-20T16:38:02.417854300Z agent:meta — created
