# P7 — Orchestration Tools

**Goal**: the prompt-runner loops a Transformation headlessly over both stores and stops when the human is needed.

Formerly the Tool part of P5 (Orchestration), brought forward by [Tools first: renumbering the phases after P3](../../roadmap/ticket/TICKET-0138-tools-first-renumbering-the-phases-after.md); its judgement-call Prompts and the Orchestrator running for real are [P11](phase-11-orchestration-and-planning.md).

**Scope (outline)**: the Orchestrator loop on top of `at-prompt-runner next` ([P6](phase-6-the-new-tools.md)); its stop conditions per [Task model](../../roadmap/ticket/TICKET-0007-task-model.md) and [Recovering from aborted Runs](../../roadmap/ticket/TICKET-0013-recovering-from-aborted-runs.md), the Map stop of [One next across Tasks and tickets](../../roadmap/ticket/TICKET-0117-one-next-across-tasks-and-tickets.md) item 4; the mechanics of retry vs Blocker on failed Runs and the shape of the stop event and the Stop Summary, the judgement calls themselves left to a Prompt ([Prompt inventory](../../roadmap/ticket/TICKET-0009-prompt-inventory.md)); Parallel Mode. Tested with stub adapters.

**To add detail**: resolve the Map's fog on the Orchestrator (the shape of the stop event and Stop Summary, how a loop iteration hands a Task to prompt-runner) and on Parallel Mode. Decide the open tickets the [P6 review](reviews/phase-6-review.md) gave to P7:
- The launchers (findings 1 and 11), one Task: [Non-ASCII arguments through launcher.cmd](../../roadmap/ticket/TICKET-0157-non-ascii-arguments-through-launcher-cmd.md), since the loop passes text to the Tools headless, [A launcher without a writable TMPDIR](../../roadmap/ticket/TICKET-0158-a-launcher-without-a-writable-tmpdir.md) and [LauncherArgumentsTest under a non-UTF-8 locale](../../roadmap/ticket/TICKET-0162-launcherargumentstest-under-a-non-utf-8.md).
- [A new glob match created by a Task's own Run](../../roadmap/ticket/TICKET-0161-a-new-glob-match-created-by-a-task-s-own.md) (finding 11), together with TICKET-0176 below: a needless Preflight costs the loop a Run.
- [Run records for the commands of Sets and Loops](../../roadmap/ticket/TICKET-0181-run-records-for-the-commands-of-sets-and.md) (finding 10): the loop runs these commands unattended.

**Impact handling**: charted in T-0133 and placed in [P8b](phase-8b-impact-tools.md); the loop needs no Impacts. Two of its tickets are decided in Detail P7: [Do research and errand tickets become Tasks?](../../roadmap/ticket/TICKET-0175-do-research-and-errand-tickets-become-ta.md), which shapes the loop and `next`, and [An input that changes during its Task's Preflight](../../roadmap/ticket/TICKET-0176-an-input-that-changes-during-its-task-s.md), which headless loops and Parallel Mode make likelier.
