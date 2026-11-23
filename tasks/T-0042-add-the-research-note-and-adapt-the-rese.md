---
id: T-01M841PRV76E198FT81T5VRXS1
handle: T-0042
type: task
title: Add the Research Note and adapt the research skill
status: open
revision: 1
created: 2026-11-23T11:12:22.391607500Z
updated: 2026-11-23T11:12:22.391607500Z
author: agent:meta
refs:
  - id: T-01M841PGGT8Z59MJFQ5BKDBQ2G
    rel: depends-on
group: p2b
role: coder
template: work-on-task
review: human
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/076-detailing-p2b.md
  - name: skills
    glob: architecture/roadmap/tickets/062-adapted-upstream-skills.md
  - name: types
    glob: architecture/roadmap/tickets/016-extensible-frontmatter-and-references.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
outputs:
  - path: types/research-note.schema.json
  - path: types/research-note.body.md
  - path: plugins/core/skills/research/ADAPTATIONS.md
  - path: patches/research.patch
rework: 0
attempts: 0
blockers: []
---
Add the built-in Document Type `research-note` and make the `research` skill write one, as [Detailing P2b](architecture/roadmap/tickets/076-detailing-p2b.md) items 4-6 decide (input `decision`):

- `types/research-note.schema.json`: prefix `NOTE`, `x-owner: at-doc`; fields `question` (string, required) and `sources` (at least one, each with `url` or `path`, `title`, `accessed`); the usual lifecycle. A `derives-from` ref to its ticket is resolved across stores through `resolve`.
- `types/research-note.body.md`: `## Question`, `## Findings` (each claim with its source, `confidence` optional per claim), `## Sources`.
- Tests: `at-doc` creates, lints and submits a Research Note with a ref to a `TICKET-` in a scratch Workspace; a missing source is refused.
- Adapt `plugins/core/skills/research/`: steps 2 and 3 write the findings as a Research Note through `at-doc` (`create --type research-note`, fill the body, `revise`, `submit`; the steps in `architecture/CLAUDE.md`, 'ADRs and specs', apply alike), instead of a Markdown file where the repo keeps notes. Record the change in its `ADAPTATIONS.md`, regenerate the patch with `scripts/skills/refresh.sh`, check with `scripts/skills/check.sh` (CLAUDE.md, 'Adapted upstream skills', and the Bash gotcha on `TMPDIR`). Codebase-agnostic.

Add the type to the README's list of Document Types if it has one. The human runs 'Detail T-0042' before 'Work on T-0042' ([Detailing P2b](architecture/roadmap/tickets/076-detailing-p2b.md) item 15).

## History

- 2026-11-23T11:12:22.371828200Z agent:meta — created
