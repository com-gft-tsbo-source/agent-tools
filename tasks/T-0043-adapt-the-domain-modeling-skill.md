---
id: T-01M841PTQCCY3251RWYPS4HM8M
handle: T-0043
type: task
title: Adapt the domain-modeling skill
status: open
revision: 1
created: 2026-11-23T11:12:24.318465200Z
updated: 2026-11-23T11:12:24.318465200Z
author: agent:meta
refs: []
group: p2b
role: author
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: skills
    glob: architecture/roadmap/tickets/062-adapted-upstream-skills.md
  - name: decision
    glob: architecture/roadmap/tickets/076-detailing-p2b.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
outputs:
  - path: plugins/core/skills/domain-modeling/ADAPTATIONS.md
  - path: patches/domain-modeling.patch
rework: 0
attempts: 0
blockers: []
---
Adapt `plugins/core/skills/domain-modeling/` as [Adapted upstream skills](architecture/roadmap/tickets/062-adapted-upstream-skills.md) items 3, 4 and 8 and [Detailing P2b](architecture/roadmap/tickets/076-detailing-p2b.md) item 4 decide (inputs `skills`, `decision`): it writes ADRs through `at-doc` (the steps in `architecture/CLAUDE.md`, 'ADRs and specs'), works in agent-tools Workspaces only, keeps `CONTEXT.md` as the glossary, and calls other skills fully qualified (`agent-tools-core:<name>`). Record each change and its reason in its `ADAPTATIONS.md`, then regenerate the patch with `scripts/skills/refresh.sh` and check with `scripts/skills/check.sh` (CLAUDE.md, 'Adapted upstream skills', and the Bash gotcha on `TMPDIR`). Never edit `upstream/` or `patches/` by hand. Codebase-agnostic: nothing specific to this repository goes into the skill.

## History

- 2026-11-23T11:12:24.291149900Z agent:meta — created
