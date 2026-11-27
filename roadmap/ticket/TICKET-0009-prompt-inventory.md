---
id: TICKET-01M8EGSPY11ZEHHR16ECMA4XZB
handle: TICKET-0009
type: ticket
title: Prompt inventory
status: resolved
revision: 1
created: 2026-11-27T12:48:31.681791700Z
updated: 2026-11-27T12:48:31.681791700Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY1J6GFH9ZEFGKX4NDA
    rel: depends-on
    handle: TICKET-0007
kind: grilling
gist: one template per role × step (13 templates, P3–P5), generic reviewers with per-type
  checklist partials, Transformation Brief as eighth Document Type, target architecture
  may emerge after analysis, Orchestrator's three judgement calls.
resolved: 2026-11-27T12:48:31.601935800Z
---
# Prompt inventory

## Question

Which Prompt Templates does the framework need — per role (Orchestrator, Meta-, Analyst-, Author-, Coder-, Review-Agent) and per step — what input and output documents does each declare, and in which phase is each introduced? Prompts must be codebase-agnostic (no Test Project specifics), and may use only Agent Commands (see [Task model](TICKET-0007-task-model.md)); each prompt's Tool usage defines which Agent Commands the other Tools need.

## Resolution

> Amended by [Drafts and Consult Levels](TICKET-0080-drafts-and-consult-levels.md): `dialogue/consult` carries the consulting Stage's rendered Prompt, the History since the Task entered that Stage and the progress, and has the Agent follow `plugins/core/skills/grilling/SKILL.md` of the installation.

> Amended by [Preflight and Quality check](TICKET-0033-preflight-and-quality-check.md): built-in templates `preflight-task`, `quality-check-code` and `quality-check-document`, criteria from checklist partials; `render --task` renders the template of the Task's current Stage.

> Amended by [Complete Task Prompts](TICKET-0032-complete-task-prompts.md): `work-on-task` also renders the Group's description and tells the Agent to read its inputs and ask with `blocker add` about whatever they leave open; the Agent Commands partial names `start`.

Terms added to `CONTEXT.md`: Transformation Brief (new Document Type `brief`), Stop Summary.

> Amended by [Sets and iteration](TICKET-0012-sets-and-iteration.md): Prompt Templates and partials are written in Go `text/template` syntax ([ADR 0004](../../docs/adr/ADR-0004-go-text-template-as-the-single-template.md)); per-batch results use the new `finding` Document Type.
>
> Amended by [Self-hosting Workspace](TICKET-0010-self-hosting-workspace.md): templates name inputs by role, not Document Type, and declare the Transformation `kinds` they support (`migration`: all; `creation`: no analysts; `documentation`: no coders, no `review-code`).

**Principles**
- One template per **role × step**; the Task description carries the Task-specific part (which module, which component).
- Everything project-specific (target stack, goals, constraints, document language) lives in the **Transformation Brief**, never in a template.
- Templates and generated Documents are in English; the Brief may set `language` for generated Documents.
- No framework-specific prompts: from P3 on, the framework itself is built with the generic set on its own Workspace. P1–P2 use hand-written prompts outside the inventory.

**Flow**: Brief → source-inventory → analyses → approved target ADR(s) → Transformation Plan → Tasks per Group → specs → Target Source, with Reviews throughout. The Brief's `target-architecture: given | to-be-proposed` decides whether `author/target-adr` documents a given architecture or proposes 2–3 options in one draft ADR plus a Blocker "which option?"; either way the architecture is approved through Review before `meta/transformation-plan` runs.

**Inventory**

| Phase | Role | Template | Inputs | Outputs |
|---|---|---|---|---|
| P1 | — | demo template (see [Template tool syntax and features](TICKET-0008-template-tool-syntax-and-features.md)) | Task | — |
| P3 | analyst | `system-overview` | Brief, source-inventory result, Legacy Source | `analysis` (architecture overview, module list) |
| P3 | analyst | `module-analysis` | overview, one module's sources | `analysis` per module (responsibility, interfaces, behaviour, data) |
| P3 | analyst | `behaviour-inventory` | Legacy Source, existing tests | `analysis` (observable behaviour, regression baseline) |
| P3 | author | `target-adr` | Brief, analyses | `adr` (given architecture, or options + Blocker) |
| P3 | author | `component-spec` | Transformation Plan, module analyses, ADRs | `spec` per target component |
| P3 | reviewer | `review-document` | Document under review + its inputs, checklist partial per Document Type | `review-report` |
| P4 | author | `acceptance-spec` | behaviour inventory, component spec | `spec` (acceptance criteria, test cases) |
| P4 | coder | `implement-component` | component spec, acceptance spec, ADRs | Target Source |
| P4 | coder | `implement-tests` | acceptance spec | Target Source (tests) |
| P4 | reviewer | `review-code` | Target Source, spec, checklist partial | `review-report` |
| P5 | meta | `transformation-plan` | Brief, analyses, approved target ADR(s) | `transformation-plan` (Groups, order) + Blockers with open questions |
| P5 | meta | `plan-tasks` | approved `transformation-plan`, one Group | Tasks for that Group via `at-task create` |
| P5 | orchestrator | `loop-iteration` | `next`/`ready` result, Workspace status | dispatch, stop with Stop Summary, or a planning Task |

**Partials**: `_partials/agent-commands` (per role), `_partials/document-conventions` (frontmatter, Handles, `refs`), `_partials/blocker-protocol` (raise a Blocker instead of guessing), `_partials/finish-checklist`, `_partials/checklists/<document-type>` (review criteria, overridable per Workspace via the Template Search Path).

**Reviewers**: two generic templates (`review-document`, `review-code`); criteria come from per-type checklist partials.

**Orchestrator judgement** (everything else stays deterministic in the Tools):
1. Group finished → plan the next Group (create a `plan-tasks` Task) or revise the Transformation Plan first.
2. Failed Run → ~~retry once, or raise a Blocker~~ the retry decision became a Tool rule (attempts limit) in [Recovering from aborted Runs](TICKET-0013-recovering-from-aborted-runs.md); the Orchestrator writes the **diagnosis** into the automatically raised Blocker. New partial `_partials/progress-logging`.
3. On every stop → write a **Stop Summary** for the human (done, blocked and why, what is needed).

**Working with the human on the Transformation Plan**: asynchronous — draft + one Blocker per open question; answers lead to a revised draft in the next Run; approval is a human Review.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/009-prompt-inventory.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.601935800Z r1 agent:author — imported
