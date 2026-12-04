# P5 — Orchestration

**Goal**: the headless Orchestrator loop that drives a Transformation over both stores.

**Scope (outline)**: Orchestrator loop via `prompt-runner` with `orchestrator/loop-iteration` on top of `at-prompt-runner next` (P3b): retry vs Blocker on failed Runs and the Stop Summary as its judgement calls, the Map stop of [One next across Tasks and tickets](../../roadmap/ticket/TICKET-0117-one-next-across-tasks-and-tickets.md) item 4 in place of "next Group vs plan revision"; stop conditions per [Task model](../../roadmap/ticket/TICKET-0007-task-model.md); Parallel Mode. No Meta-Agent templates: the Transformation Plan is developed on a Roadmap ticket and each Group's Tasks are derived by its Detail Task, both built in P3b ([Re-scoping P3 and P5 to the Roadmap](../../roadmap/ticket/TICKET-0061-re-scoping-p3-and-p5-to-the-roadmap.md)).

**To add detail**: resolve the map's fog on the Orchestrator and Parallel Mode.
