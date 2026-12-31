# P8b — Impact Tools

**Goal**: when a decision, spec or other Document changes, the Tools show everything the change may reach, and one Impact Document follows the correction to its end, with the human deciding.

Inserted between P8 and P9 as P2b and P5b were, nothing renumbered; placed by the charting of Impact handling (T-0133, in the log of [MAP-0001](../../roadmap/map/MAP-0001-roadmap-of-agent-tools.md)). Input, not truth: the [Impact handling proposal](../impact-handling/README.md), whose I0 became [P5b](phase-5b-reference-native-preflight-pins.md). It comes after P8, whose relation traversal over Facts the graph can learn from, and before P9, since the Tools are built before the prompts that use them. P7 does not need it: assessment work joins `at-prompt-runner next` here.

**Scope (outline)**:
- **Relationship graph** (I2): one read-only model of the relations of all stores, readable in both directions, its gaps reported; it also answers the multi-step link traversal over Documents that P8 left to it ([Repeating Loops, scope and token batching](../../roadmap/ticket/TICKET-0213-repeating-loops-scope-and-token-batching.md) item 5).
- **Recorded changes** (I2): what a change changed, before and after, kept without git.
- **Calculation** (I4): a deterministic, explained list of what a change may reach. Being reached blocks and reopens nothing.
- **Impact Document** (I5): one per correction process, with its affected Documents, assessments, corrections and verifications, workable by hand.
- **Tool side of the orchestration** (I7): the hand-over of changes to Impacts, guards, and assessment work in `next`.

The skills and Prompts (I6) are [P9](phase-9-prompts-and-running-agents.md), the use in the running Orchestrator [P11](phase-11-orchestration-and-planning.md). I1 has no phase: its decisions are spread over the tickets below and those of [P7](phase-7-orchestration-tools.md), its baseline belongs to this phase's Detailing.

**To add detail**: decide, in this order, [The relationship graph across the stores](../../roadmap/ticket/TICKET-0177-the-relationship-graph-across-the-stores.md), [Recording what a change changed](../../roadmap/ticket/TICKET-0178-recording-what-a-change-changed.md), [Calculating what a change may reach](../../roadmap/ticket/TICKET-0179-calculating-what-a-change-may-reach.md) and [The Impact Document](../../roadmap/ticket/TICKET-0180-the-impact-document.md); then resolve the Map's fog "Impact orchestration" for the Tool side. [Do research and errand tickets become Tasks?](../../roadmap/ticket/TICKET-0175-do-research-and-errand-tickets-become-ta.md) was decided in P7: they do not, and no ticket waits on a Task. New terms go into `CONTEXT.md` when their ticket settles them. The Detail Task writes the procedure of the review and the closing into the descriptions of the two Tasks, since their templates come in P9 ([The review and the closing of a Group as special Tasks](../../roadmap/ticket/TICKET-0208-the-review-and-the-closing-of-a-group-as.md) items 2, 3, 5 and 12).
