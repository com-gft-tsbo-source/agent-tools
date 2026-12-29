---
id: T-01M9TANXTVGQ7VJWBFNJA731B3
handle: T-0133
type: task
title: Chart Impact handling
status: done
revision: 8
created: 2026-12-14T13:08:11.246315400Z
updated: 2026-12-29T09:15:21.288602766Z
author: agent:meta
refs:
  - id: T-01M96HB4XP2YA1DXKEGVRKHMVS
    rel: depends-on
    handle: T-0110
  - id: TICKET-01M9TAEXCDT3X9KXX0P9BZHCDQ
    rel: input
    handle: TICKET-0156
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01M9D0F32B1B71VQCPPBYDTHF9
    rel: input
    handle: TICKET-0149
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: input
    handle: MAP-0001
    via:
      - glob
    pins:
      preflight:
        revision: 7
  - id: ADR-01M8TWYB8VP65FGSC8XR83F7G9
    rel: input
    handle: ADR-0010
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: ADR-01M8TWYME05G6FZ66X4Z7HG8Q9
    rel: input
    handle: ADR-0011
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01M8RFVY276DMGAE0M21N6MGQG
    rel: input
    handle: TICKET-0116
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8RQ6HJ51173NXFXFV0P1C3X
    rel: input
    handle: TICKET-0117
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M90K8ZRRQ2W5H2KCAWPWX59Q
    rel: input
    handle: TICKET-0141
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MAKQYMBFARZTQG5Y63M3FSK5
    rel: input
    handle: TICKET-0160
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M9TAEXCDT3X9KXX0P9BZHCDQ
    rel: detailed-by
    handle: TICKET-0156
    pins:
      preflight:
        revision: 4
group: p6
role: meta
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: phase
    glob: architecture/roadmap/phase-6-the-new-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0156-*.md
  - name: pins
    glob: roadmap/ticket/TICKET-0149-*.md
  - name: proposal
    glob: architecture/impact-handling/*.md
  - name: map
    glob: roadmap/map/MAP-0001-*.md
  - name: phases
    glob: architecture/roadmap/{phase-7-orchestration-tools,phase-8-analysis-at-scale-tools,phase-9-prompts-and-running-agents,phase-10-coding-and-review,phase-11-orchestration-and-planning,phase-12-analysis-at-scale,phase-13-api-and-mcp}.md
  - name: adrs
    glob: docs/adr/ADR-{0010,0011}-*.md
  - name: scheduling
    glob: roadmap/ticket/TICKET-{0116,0117}-*.md
  - name: run-provenance
    glob: roadmap/ticket/TICKET-{0141,0160}-*.md
outputs:
  - path: roadmap/map/MAP-0001-roadmap-of-agent-tools.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v2
---
Chart the fog patch 'Impact handling (proposal I1-I7)' of MAP-0001's 'Not yet specified' (input `map`), as [Detailing P6](roadmap/ticket/TICKET-0156-detailing-p6.md) (input `detailing`) item 3 decides and [Reference-native Preflight Pins](roadmap/ticket/TICKET-0149-reference-native-preflight-pins.md) (input `pins`) item 5 left it, after the acceptance of P5b: in one wayfinder session with the human, turn the proposal's I1 to I7 (input `proposal`, input, not truth) into tickets on the Map and decide where they sit among the phases (a phase of their own, or folded into P7, P8 or later; input `phases`), so that Detail P7 knows. The point P5b parked goes with it: normalizing the remaining relation fields into refs, and a uniform Pin Context for the ordinary Pin.

**The session**: only the human can start the wayfinder skill. Start the Execute Run, then ask the human to type `/agent-tools-core:wayfinder MAP-0001`; the session tends the Map as `agent:meta`. It weighs the proposal against what is decided since: ADR-0010 and ADR-0011 (input `adrs`), the uninterrupted Task List and the one `next` (input `scheduling`), and the Run on `at-doc` writes with its History (input `run-provenance`), which settles part of I7's open point on Run attribution.

**What it leaves**: open, undecided tickets with their blocking edges where a question is already sharp, not necessarily one per proposal phase, and sharper fog for the rest. Every part of I1 to I7 and the parked point ends up as a ticket, as fog or as out of scope; none is dropped silently. The session resolves no ticket; the one decision it takes is the placement among the phases.

**Where it is recorded**: the tickets, 'Not yet specified' and, where something is ruled out, 'Out of scope' of the Map, all through `at-roadmap`; the placement with its reasons in a log entry on the Map; a scope line linking the tickets in the outline of each phase file that receives Impact handling work. Only where the session decides a new phase, write its phase file and add it to the phase table of `architecture/VISION.md`. The Transformation Plan is left to Close P6 (T-0135). Name the changed phase files and the new tickets in the finish summary.

Change no code; create no Tasks. Check: `at-roadmap lint` reports no error, and every link written resolves.

## History

- 2026-12-14T13:08:11.193669000Z r1 agent:meta create content — created
- 2026-12-29T08:10:24.846014993Z r2 agent:meta [draft → in-progress] start lifecycle — started
- 2026-12-29T08:14:30.553794151Z r3 agent:meta refine content {description, inputs} — refined
- 2026-12-29T08:14:33.518784324Z agent:meta log lifecycle — Preflight decision: the placement goes into a log entry on MAP-0001 and a scope line in each phase file that receives work, VISION's phase table only for a new phase; the Transformation Plan stays with T-0135
- 2026-12-29T08:14:36.990621074Z agent:meta log lifecycle — Preflight decision: the session leaves open tickets with blocking edges where the question is sharp, else fog or out of scope, nothing of I1 to I7 or the parked point dropped silently; it resolves no ticket and decides only the placement
- 2026-12-29T08:14:40.498280844Z agent:meta log lifecycle — Preflight decision: added the inputs map, phases, adrs, scheduling and run-provenance; the Map stays the only output
- 2026-12-29T08:14:43.990898080Z agent:meta log lifecycle — Preflight decision: the human starts the wayfinder session by typing the skill once the Execute Run has started; it works as agent:meta
- 2026-12-29T08:14:59.317041879Z r4 agent:meta [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight: settled with the human where the placement is recorded, what the session leaves open and how it starts; added the inputs map, phases, adrs, scheduling and run-provenance; outputs unchanged.; waiting for approval
- 2026-12-29T08:22:03.076014962Z r5 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-29T08:22:14.714403392Z r6 agent:meta [open → in-progress] start lifecycle — started
- 2026-12-29T08:44:56.223668479Z agent:meta log lifecycle — Charted with the human in two rounds (log of MAP-0001): TICKET-0175 to TICKET-0180 created and wired, Not yet specified and Out of scope updated, phase-8b-impact-tools.md written, P7, P8, P9, P11 and VISION updated; at-roadmap lint without errors, all links resolve
- 2026-12-29T09:14:21.089221052Z r7 agent:meta [in-progress → in-review] finish lifecycle — finished: Charted Impact handling on MAP-0001 with the human: new phase P8b Impact Tools between P8 and P9 with TICKET-0177 to TICKET-0180, TICKET-0175 (work model) and TICKET-0176 (Preflight race) for Detail P7, two fog entries (P8b/P11, P9) and two out-of-scope lines; beyond the output look at phase-8b-impact-tools.md, the changed phase files P7, P8, P9 and P11, VISION's phase table, that T-0135 has to supersede PLAN-0003 for the new Group p8b, and that finish needed the at-task fix on branch p6/map-as-pinned-input.; waiting for review
- 2026-12-29T09:15:21.288082708Z r8 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0131
