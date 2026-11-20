---
id: T-01M7WX4T58GFDPFTVC0T18A1Z9
handle: T-0041
type: task
title: Adapt the domain-modeling skill
status: open
revision: 1
created: 2026-11-20T16:37:58.582557300Z
updated: 2026-11-20T16:37:58.582557300Z
author: agent:meta
refs: []
group: p2b
role: author
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/062-adapted-upstream-skills.md
  - name: detail
    glob: architecture/roadmap/tickets/075-detailing-p2b.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
outputs:
  - path: plugins/core/skills/domain-modeling/ADAPTATIONS.md
  - path: patches/domain-modeling.patch
rework: 0
attempts: 0
blockers: []
---
Adapt `plugins/core/skills/domain-modeling/` as [Adapted upstream skills](architecture/roadmap/tickets/062-adapted-upstream-skills.md) items 3, 4 and 8 decide (input `decision`): it writes ADRs through `at-doc` (the steps in `architecture/CLAUDE.md`, "ADRs and specs"), works in agent-tools Workspaces only, keeps `CONTEXT.md` as the glossary, and calls other skills fully qualified (`agent-tools-core:<name>`). Record each change and its reason in its `ADAPTATIONS.md`, then regenerate the patch with `scripts/skills/refresh.sh` and check with `scripts/skills/check.sh` (CLAUDE.md, "Adapted upstream skills", and the Bash gotcha on `TMPDIR`). Never edit `upstream/` or `patches/` by hand. Codebase-agnostic: nothing specific to this repository goes into the skill.

## History

- 2026-11-20T16:37:58.557829800Z agent:meta — created
