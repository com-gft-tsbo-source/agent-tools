# P11 — Orchestration and planning

**Goal**: the headless Orchestrator drives a Transformation over both stores for real, its judgement calls made by Prompts.

Formerly the rest of P5 (Orchestration), renumbered by [Tools first: renumbering the phases after P3](../../roadmap/ticket/TICKET-0138-tools-first-renumbering-the-phases-after.md); the loop, its stop conditions and Parallel Mode are Tools of [P7](phase-7-orchestration-tools.md).

**Scope (outline)**: `orchestrator/loop-iteration` on top of the loop of P7: retry vs Blocker on failed Runs and the Stop Summary as its judgement calls, the Map stop of [One next across Tasks and tickets](../../roadmap/ticket/TICKET-0117-one-next-across-tasks-and-tickets.md) item 4 in place of "next Group vs plan revision"; the Orchestrator running a Transformation for real, Parallel Mode included. No Meta-Agent templates: the Transformation Plan is developed on a Roadmap ticket and each Group's Tasks are derived by its Detail Task, both built in [P9](phase-9-prompts-and-running-agents.md) ([Re-scoping P3 and P5 to the Roadmap](../../roadmap/ticket/TICKET-0061-re-scoping-p3-and-p5-to-the-roadmap.md)).

**To add detail**: refine from the experience of P9 and P10.

**Impact handling**: the running Orchestrator works through the Impacts of [P8b](phase-8b-impact-tools.md): assessment work beside Tasks and tickets, guards, recovery after a crash. Fog on the Map ("Impact orchestration"), sharp once [The Impact Document](../../roadmap/ticket/TICKET-0180-the-impact-document.md) is decided.
