# P5 — Orchestration and planning

**Goal**: the headless Orchestrator loop and Meta-Agents that develop the Transformation Plan with the human and derive Tasks from it.

**Scope (outline)**: Orchestrator loop via `prompt-runner` with `orchestrator/loop-iteration` (three judgement calls: next Group vs plan revision, retry vs Blocker on failed Runs, Stop Summary); stop conditions per [Task model](../../roadmap/ticket/TICKET-0007-task-model.md); Meta-Agent templates `meta/transformation-plan` (draft + Blockers, human Review) and `meta/plan-tasks` (per Group); Parallel Mode.

**To add detail**: resolve the map's fog on Orchestrator, Meta-Agent prompts and Parallel Mode.
