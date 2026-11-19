# P2b — The roadmap Tool

**Goal**: decide with a Tool of its own: a Roadmap per effort, with Map and decision tickets, kept strictly apart from the Task List and the doc store, usable by the wayfinder skill in Claude Code before prompt-runner exists.

**Scope (outline)**: the move of shared machinery into `common` per [Moving shared machinery into common](tickets/058-moving-shared-machinery-into-common.md); the `roadmap` Tool (`tools/roadmap/`) exposed as `at-roadmap` per [The roadmap contract](tickets/059-the-roadmap-contract.md): Map and ticket Document Types in `roadmap/`, ticket lifecycle `open → claimed → resolved | out-of-scope`, generated Decisions so far, `amends`, Run and Lease, one ticket per Run, chained Roadmaps with `reach`, cross-store references checked by `lint`; [A tracker doc for the wayfinder skill](tickets/060-a-tracker-doc-for-the-wayfinder-skill.md); the six upstream skills adapted in the `agent-tools-core` plugin per [Adapted upstream skills](tickets/062-adapted-upstream-skills.md) (import done: pristine copies, unchanged adapted copies, scripts, hook, plugin skeleton and marketplace; next, one adaptation per Tool).

**Not in P2b**: migrating this repository's own Roadmap into the store; Prompt Templates for Roadmap work and prompt-runner driving tickets (P3, per [Re-scoping P3 and P5 to the Roadmap](tickets/061-re-scoping-p3-and-p5-to-the-roadmap.md)); Frontends `at-map`/`at-ticket`.

**To add detail**: resolve 058 and 059; decide whether `awaiting-human` ([Planned dialogues with the human](tickets/057-planned-dialogues-with-the-human.md)) is built here or with the Preflight in P3.
