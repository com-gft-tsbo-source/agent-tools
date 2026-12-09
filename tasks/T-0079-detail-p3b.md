---
id: T-01M8S4EVAFH8PFXBM2T45Y5V4D
handle: T-0079
type: task
title: Detail P3b
status: done
revision: 11
created: 2026-12-01T15:44:31.588864100Z
updated: 2026-12-09T13:30:20.192319400Z
author: agent:meta
refs:
  - id: T-01M8S4ERR8QJQJK7T6JJ1E59R6
    rel: depends-on
    handle: T-0078
  - id: TICKET-01M8EGSPYF8PBAKM6BPHWPWM4Y
    rel: input
    handle: TICKET-0061
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01M8S10AKQ4X70KABSW5C5P8NY
    rel: input
    handle: TICKET-0120
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8RFVY276DMGAE0M21N6MGQG
    rel: input
    handle: TICKET-0116
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: PLAN-01M7WAYG70TPV492HHEM4C59AX
    rel: input
    handle: PLAN-0001
    via:
      - id
    pins:
      preflight:
        revision: 4
group: p3b
role: meta
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: phase
    glob: architecture/roadmap/phase-3-analysis-and-authoring.md
  - name: rescope
    glob: roadmap/ticket/TICKET-0061-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0120-*.md
  - name: uninterrupted
    glob: roadmap/ticket/TICKET-0116-*.md
  - name: reviews
    glob: architecture/roadmap/reviews/phase-2b-review.md
  - name: reviews-p3
    glob: architecture/roadmap/reviews/phase-3-review.md
  - name: plan
    id: PLAN-0001
outputs:
  - path: architecture/roadmap/phase-3-analysis-and-authoring.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 6
  policy: v1
---
Derive the next Task List, as [An uninterrupted Task List](roadmap/ticket/TICKET-0116-an-uninterrupted-task-list.md) item 1 puts it at the end of the list: create Group `p3b` and its Tasks from the phase file of P3b (input `phase`) and the tickets it links, with Deliverables and a 'done when' list in the phase file, and record the Detailing as the Detail step of `CLAUDE.md` says (a Detail ticket, a decision ticket where a decision changes). It builds on [Re-scoping P3 and P5 to the Roadmap](roadmap/ticket/TICKET-0061-re-scoping-p3-and-p5-to-the-roadmap.md) (input `rescope`), resolved, which updated the phase file's outline; the deferred findings come from the P2b and P3 reviews (inputs `reviews` and `reviews-p3`).

The session: the Tasks are derived in one grilling session with the human, in the same session as this Task's Preflight, right after its approval, as Detail P3 (T-0065) was: call the Skill tool with `agent-tools-core:grilling` (not another plugin's grilling), as the Detail step of `CLAUDE.md` runs it. Record each round's decisions with `at-task log`.

Scope of the session:

- **A split of P3b**: the session may propose to cut P3b into consecutive phases (P3b, P3c, …) and settle it with the human. A split is a decision: it goes into the decision ticket, the phase files follow it and the Transformation Plan (input `plan`) is changed through `at-doc supersede`, a human command, asked for in the finish summary. Only the first part's Tasks are then created, the last one 'Detail <next part>'; without a split all of P3b becomes Group `p3b`, ending with Review, Close and 'Detail P4'.
- **The open tickets** the phase file's 'To add detail' names (TICKET-0055, 0094, 0102, 0103, 0119, 0133, 0134, 0137) and the Map's fog on prompt-runner, source inventory and Test Project setup are settled one by one: decided in the session (together in at most one `grilling` decision ticket, with `amends` where it changes a decision), left open as an `awaits` of the one Task it affects, or given to a later phase. TICKET-0056 and TICKET-0105 stay out unless the human takes them in. Open tickets are never named by input glob, which would make a Task wait on them.
- **Recording**: one Detail ticket of kind `detail` naming every new Task in `tasks` and a `details` ref to each decision ticket it pins down; at most one decision ticket of kind `grilling`; the phase file gets Deliverables and Done when (its output); Group `p3b` (G-0004) gets its Tasks, each with complete description, inputs and outputs.

The new Tasks, the Detail ticket and the decision ticket have no Handles yet: the finish summary names them.

## History

- 2026-12-01T15:44:31.534320800Z r1 agent:meta — created
- 2026-12-03T09:59:55.822243700Z r2 agent:meta [open → draft] update content {description} — updated
- 2026-12-03T13:30:37.114973200Z r3 agent:meta update content {group} — updated
- 2026-12-04T08:52:51.638311400Z r4 agent:meta [draft → in-progress] start lifecycle — started
- 2026-12-04T09:00:27.306224000Z r5 agent:meta refine content {description, inputs} — refined
- 2026-12-04T09:00:38.426091400Z agent:meta log lifecycle — Preflight Q1 session [Task]: the Detailing grilling runs in this session right after approval, as T-0065; rounds logged on T-0079
- 2026-12-04T09:00:41.530854200Z agent:meta log lifecycle — Preflight Q2 stale wait [Task]: TICKET-0061 is resolved; the description names it as the re-scope the Detailing builds on
- 2026-12-04T09:00:44.721660300Z agent:meta log lifecycle — Preflight Q3 split [Task]: the session may propose cutting P3b into consecutive phases as a decision; only the first part gets Tasks, ending with Detail <next part>
- 2026-12-04T09:00:48.120949500Z agent:meta log lifecycle — Preflight Q4 open tickets [Task]: 0055, 0094, 0102, 0103, 0119, 0133, 0134, 0137 and the fog are settled one by one (decided, awaits of one Task, or later phase); 0056 and 0105 stay out
- 2026-12-04T09:00:51.621097700Z agent:meta log lifecycle — Preflight Q5 inputs [Task]: added the P2b and P3 review files by glob and PLAN-0001 by Handle
- 2026-12-04T09:00:55.199229000Z agent:meta log lifecycle — Preflight Q6 outputs [Task]: the phase file stays the only output; the finish summary names the new Tasks and tickets
- 2026-12-04T09:01:01.367692800Z r6 agent:meta [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight settled the session form, a possible split of P3b, the handling of the open tickets, and added the review files and PLAN-0001 as inputs; waiting for approval
- 2026-12-04T09:03:58.779055800Z r7 human:tsbo [awaiting-approval → open] approve lifecycle — approved
- 2026-12-04T09:04:11.742007900Z r8 agent:meta [open → in-progress] start lifecycle — started
- 2026-12-04T09:20:18.281350000Z agent:meta log lifecycle — Round 1: Q2 PLAN-0001 [detail] - first Task of the new phase supersedes it; Q3 TICKET-0119 [decision] - automatic release skips hand-edited tickets, reports them under skipped, lint names them; Q4 TICKET-0133 [decision] - refine and update get --input name=glob|Handle and --remove-input; Q5 TICKET-0134 [decision] - Detail tickets naming the Task join the Pin refs; Q6 TICKET-0137 [decision] - the Pin ignores changes made by the Task own Runs; Q7 TICKET-0055 [decision] - not yet, to the analysis-at-scale Tools; Q8 TICKET-0094 [decision] - Backlog as a disabled Group by convention plus a lint warning; Q9 TICKET-0102 [detail] - built in the first Tools phase, awaited by its Task; Human: renumber the phases (P3 closed, P3b becomes P4 and so on), build all CLI Tools first incl. the Tool features of old P5 and P7, old P6 last; split old P3b further; Q10 two skills (using and authoring with the Tools), further splits later; Q1, Q10, Q11 reworked in Round 2
- 2026-12-04T09:29:48.189281300Z agent:meta log lifecycle — Round 2: Q12 phase list [decision] - P3 closed; P4 Tool fixes and ticket Prompts, P5 Stages and Dialogues, P6 the new Tools, P7 Orchestration Tools, P8 Analysis-at-scale Tools, P9 Prompts and running Agents, P10 Coding and review, P11 Orchestration and planning, P12 Analysis at scale, P13 HTTP API and MCP; only P4 gets Tasks; Q13 TICKET-0103 [decision] - two skills using-the-tools and authoring-with-the-tools in P9; Q14 old numbers [decision] - mapping table in the decision ticket, Formerly line in each phase file; Q15 file names [detail] - new phase-N files, redirect stubs at the two linked old paths; Q16 Group [Task] - new Group p4, human moves T-0079 to p3 after review, p3b deleted
- 2026-12-04T09:32:53.498948400Z agent:meta log lifecycle — Round 3: Q17 Tasks of p4 [detail] - 1 Supersede PLAN-0001, 2 expired Leases over a hand edit (0119, P2b f7), 3 at-task lint and next wording (P2b f9, P3 f18), 4 adding one input (0133), 5 the Pin preconditions (0134, 0137), 6 --reopen-to flag (P3 f6), 7 citations in help and javadoc (P3 f23), 8 Backlog lint (0094), 9 Sources after create (0102, awaits), 10 ticket Prompts (field template, render --ticket), 11 Review P4, 12 Close P4, 13 Detail P5; Q18 citations [decision] - contracts cite no tickets, javadoc only decision tickets; Q19 P2b f12 [detail] - to P9; Q20 0102 [detail] - decided by the human on the ticket before Task 9
- 2026-12-04T09:34:27.780736300Z agent:meta log lifecycle — Closing: shared understanding confirmed by the human; Parked: none
- 2026-12-04T09:44:14.891157300Z agent:meta log lifecycle — Recorded: TICKET-0138 (decision, amends 0120, 0061, 0010) and TICKET-0139 (Detailing P4); resolved TICKET-0094, 0103, 0119, 0133, 0134, 0137; Group p4 (G-0005) with T-0087 to T-0099; phase files P4 to P13, redirect stubs at the old P3b, P4, P5, P6 and P7 paths (P4 to P6 too, since the frozen PLAN-0001 links them); VISION, README, tools/CLAUDE.md and the Map Destination and fog renumbered
- 2026-12-04T09:44:20.698493000Z r9 agent:meta [in-progress → in-review] finish lifecycle — finished: Detailed P3b as Tools first: TICKET-0138 renumbers the phases (P4-P13, mapping table) and TICKET-0139 details P4 as Group p4 (G-0005) with T-0087 to T-0099; resolved TICKET-0094, 0103, 0119, 0133, 0134, 0137, while 0102 stays open and T-0095 waits on it by input glob. Reviewer: check the Tasks against 0138, 0139 and the resolved tickets, the new phase files (P4 Deliverables and Done when), the five redirect stubs (three more than agreed, since the approved PLAN-0001 links the old P4-P6 files), the Map Destination and fog edits; after review move T-0079 to p3 and delete Group p3b. Aside: at-task approve printed angle brackets as HTML entities in its JSON output.; waiting for review
- 2026-12-04T09:48:44.398512300Z r10 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0084
- 2026-12-09T13:30:20.186200600Z r11 human:tsbo migrate lifecycle — moved the Preflight Pin into the refs
