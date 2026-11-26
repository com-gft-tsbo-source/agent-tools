---
id: 104
title: Detailing the domain-modeling adaptation
labels: [wayfinder:grilling]
status: closed
assignee: Thomas Brunko
blocked_by: [62, 76]
---

## Question

Detailing T-0043, which adapts the `domain-modeling` skill as [Adapted upstream skills](062-adapted-upstream-skills.md) items 3, 4 and 8 and [Detailing P2b](076-detailing-p2b.md) item 4 decide: ADR writes through `at-doc`, Workspaces only, `CONTEXT.md` as the glossary. Upstream leaves open what the doc Tool settles differently: its `GLOSSARY-MAP.md` and per-context `docs/adr/` directories, a one-paragraph ADR with an optional Status frontmatter and numbering by scanning `docs/adr/`, against `at-doc`'s single store, its body skeleton, its lifecycle and Handles. Open as well: what the skill does when a discussion contradicts an approved ADR (`supersede` is not an Agent Command), how far it takes an ADR, its author (unset, the Tools record `human:<user>`), its refs, what it does outside a Workspace, the Task's clause on fully qualified calls (domain-modeling calls no other skill), the outputs and the verification.

## Resolution

Grilled with the human on 2026-11-26. Details [Adapted upstream skills](062-adapted-upstream-skills.md) item 4 and [Detailing P2b](076-detailing-p2b.md) item 4. No new term, no ADR. One point raised in the session is recorded as an open ticket: [Contexts in the doc store](105-contexts-in-the-doc-store.md).

1. **Glossary names**: the glossary is `CONTEXT.md`, the multi-context map `CONTEXT-MAP.md`, in `SKILL.md`, the format file and the `description`.
2. **The format file keeps its name**: `GLOSSARY-FORMAT.md` keeps its filename, only its content changes. The patches are written with `--no-renames`, so a renamed file would be a delete and an add, and every upstream change to it a conflict in `scripts/skills/update.sh`; unrenamed, it merges three-way. `ADAPTATIONS.md` says so.
3. **One ADR store**: all ADRs of a Workspace are in its one store; a context-specific ADR names its context in its title or its Context paragraph. Upstream's per-context `docs/adr/` directories are dropped. A context in the doc store is [Contexts in the doc store](105-contexts-in-the-doc-store.md).
4. **ADR body**: the skill fills the skeleton of `at-doc create --type adr` (Context, Decision, Why) in a few sentences; `## Considered Options` and `## Consequences` may stay empty when they add nothing. `ADR-FORMAT.md` keeps "When to offer an ADR" and "What qualifies" unchanged and drops the numbering, the Status frontmatter and the lazy creation of `docs/adr/`, which `at-doc` does.
5. **Changing a decision**: an approved ADR is never edited. When a discussion contradicts one, the skill names the contradiction and asks the human to run `supersede <Handle> --revision <n>` (a human command of `at-spec` and `at-doc`), then fills in the new draft. A draft or reviewed ADR it changes with `revise`.
6. **How far**: the skill runs `at-doc create --type adr --title "…"`, fills in the body, runs `at-doc revise` and `at-doc submit`, and reports the Handle. Approving is the human's.
7. **Author**: the skill keeps the `AGENT_TOOLS_COMMON_AUTHOR` the session has set, for instance a Task's role; if none is set, it uses `agent:modeler`.
8. **Refs**: `--ref derives-from=<Handle>` for the ticket or Task that drives the decision, `--ref depends-on=<ADR Handle>` for ADRs it builds on, whenever they are known.
9. **Workspace only**: the skill calls `at-doc` from the `PATH` or the Workspace's `dist/bin`. Without a Workspace or without `at-doc`, the whole skill, glossary work included, says so and stops.
10. **No calls to other skills**: domain-modeling calls none (076 item 4), so there is nothing to qualify; the other adapted skills keep their calls fully qualified (`agent-tools-core:<name>`). `agents/openai.yaml` stays unchanged. Codebase-agnostic; `ADAPTATIONS.md` records each change and why; the patch is regenerated with `scripts/skills/refresh.sh` and checked with `scripts/skills/check.sh`.
11. **Verification**: besides `check.sh`, a dry run in a scratch Workspace outside the repository: an ADR created, revised and submitted along the skill's steps, and a term added to a `CONTEXT.md`; the finish summary names the result. The scratch Workspace is deleted afterwards.
12. **Outputs of T-0043**: `SKILL.md`, `ADR-FORMAT.md`, `GLOSSARY-FORMAT.md` and `ADAPTATIONS.md` of the skill, and `patches/domain-modeling.patch`; T-0045 (setup and wayfinder) builds on them.
