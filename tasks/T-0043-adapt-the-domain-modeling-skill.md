---
id: T-01M841PTQCCY3251RWYPS4HM8M
handle: T-0043
type: task
title: Adapt the domain-modeling skill
status: done
revision: 5
created: 2026-11-23T11:12:24.318465200Z
updated: 2026-11-26T14:24:51.570412400Z
author: agent:meta
refs: []
group: p2b
role: author
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: detail
    glob: architecture/roadmap/tickets/104-detailing-the-domain-modeling-adaptation.md
  - name: decision
    glob: architecture/roadmap/tickets/076-detailing-p2b.md
  - name: skills
    glob: architecture/roadmap/tickets/062-adapted-upstream-skills.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
  - name: doc-steps
    glob: architecture/CLAUDE.md
  - name: adr-type
    glob: types/adr.*
outputs:
  - path: plugins/core/skills/domain-modeling/SKILL.md
  - path: plugins/core/skills/domain-modeling/ADR-FORMAT.md
  - path: plugins/core/skills/domain-modeling/GLOSSARY-FORMAT.md
  - path: plugins/core/skills/domain-modeling/ADAPTATIONS.md
  - path: patches/domain-modeling.patch
rework: 0
attempts: 0
blockers: []
---
Adapt `plugins/core/skills/domain-modeling/` as [Detailing the domain-modeling adaptation](architecture/roadmap/tickets/104-detailing-the-domain-modeling-adaptation.md) decides (input `detail`), on top of [Adapted upstream skills](architecture/roadmap/tickets/062-adapted-upstream-skills.md) items 3, 4 and 8 and [Detailing P2b](architecture/roadmap/tickets/076-detailing-p2b.md) item 4 (inputs `skills`, `decision`). The skill is today an unchanged copy of upstream; `upstream/matt-pocock-skills/` holds the original, `plugins/core/skills/research/` is an adapted skill to model the wording and `ADAPTATIONS.md` on.

Scope:

- **Glossary**: `CONTEXT.md` and `CONTEXT-MAP.md` instead of `GLOSSARY.md` and `GLOSSARY-MAP.md` in `SKILL.md`, `GLOSSARY-FORMAT.md` and the `description`. `GLOSSARY-FORMAT.md` keeps its filename (104 item 2).
- **ADRs through `at-doc`** (the steps in `architecture/CLAUDE.md`, 'ADRs and specs', input `doc-steps`, restated in the skill without naming this repository): one store per Workspace, a context-specific ADR names its context in its title or Context paragraph; `create --type adr`, the body filled along the skeleton (input `adr-type`), `revise`, `submit`, the Handle reported, approving left to the human; `--ref derives-from=<Handle>` for the driving ticket or Task and `--ref depends-on=<ADR Handle>` when known; an approved ADR that a discussion contradicts is named and the human asked to run `supersede`, then the new draft filled in. `ADR-FORMAT.md` keeps 'When to offer an ADR' and 'What qualifies', drops numbering, Status frontmatter and lazy creation of `docs/adr/` (104 items 3 to 6, 8).
- **Author and Workspace**: keep the session's `AGENT_TOOLS_COMMON_AUTHOR`, else `agent:modeler`; `at-doc` from the `PATH` or the Workspace's `dist/bin`; without a Workspace or `at-doc` the whole skill says so and stops (104 items 7, 9).
- domain-modeling calls no other skill, so nothing to qualify; `agents/openai.yaml` stays unchanged. Codebase-agnostic: nothing specific to this repository goes into the skill.

Record each change and its reason in `ADAPTATIONS.md`, then regenerate the patch with `scripts/skills/refresh.sh` and check with `scripts/skills/check.sh` (CLAUDE.md, 'Adapted upstream skills', and the Bash gotcha on `TMPDIR`). Never edit `upstream/` or `patches/` by hand.

Verification (104 item 11): `check.sh` passes; a dry run in a scratch Workspace outside the repository creates, revises and submits an ADR along the skill's steps and adds a term to a `CONTEXT.md`; delete the scratch Workspace afterwards and name the result in the finish summary.

## History

- 2026-11-23T11:12:24.291149900Z agent:meta — created
- 2026-11-26T14:11:00.633030000Z r2 agent:meta — updated description, inputs, outputs
- 2026-11-26T14:16:17.744039900Z r3 agent:author [open → in-progress] — started
- 2026-11-26T14:17:14.367009500Z agent:author — SKILL.md, ADR-FORMAT.md and GLOSSARY-FORMAT.md adapted: CONTEXT.md/CONTEXT-MAP.md, ADRs through at-doc in one store, author, Workspace only
- 2026-11-26T14:18:14.679706200Z agent:author — ADAPTATIONS.md written; refresh.sh regenerated the patch (3 files), check.sh: 6 skills consistent. Dry run in a scratch Workspace: ADR-0001 created, body filled, revise r2, submit r3 (review) as agent:modeler; ADR-0002 with depends-on=ADR-0001; find and lint clean; CONTEXT.md term added; at-doc outside a Workspace exits 2 naming the missing .agent-tools/; scratch deleted
- 2026-11-26T14:18:17.575627200Z r4 agent:author [in-progress → in-review] — finished: domain-modeling adapted (CONTEXT.md, ADRs through at-doc in one store, author, Workspace only), patch regenerated and check.sh clean, dry run passed; beyond the outputs look at the 'Workspace root' wording, the new 'Cross-reference with ADRs' subsection and the 'Context Map' heading, none named in ticket 104; waiting for review
- 2026-11-26T14:24:51.569411100Z r5 human:tsbo [in-review → done] — approved in REVIEW-0055
