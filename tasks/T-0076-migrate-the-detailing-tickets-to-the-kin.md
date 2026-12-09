---
id: T-01M8S4EKW04379TP7A4231XE46
handle: T-0076
type: task
title: Migrate the Detailing tickets to the kind detail
status: done
revision: 22
created: 2026-12-01T15:44:23.954865800Z
updated: 2026-12-09T13:30:20.124971400Z
author: agent:meta
refs:
  - id: T-01M8S4EHEAHHVYXX662WJ4597S
    rel: depends-on
    handle: T-0075
  - id: T-01M8XYZRG31MHVVDAPC38FWT34
    rel: depends-on
    handle: T-0083
  - id: TICKET-01M8S45RKQ6PNEH39H1F1JJQRH
    rel: input
    handle: TICKET-0122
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
  - id: TICKET-01M8VDB1WR1DS06G7W62E55S3J
    rel: input
    handle: TICKET-0126
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8VFED6GV3QYFKPX4RN6T65F
    rel: input
    handle: TICKET-0127
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8XZ02R85S1MYVEN836NK10P
    rel: input
    handle: TICKET-0135
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8XZ02R85S1MYVEN836NK10P
    rel: detailed-by
    handle: TICKET-0135
    pins:
      preflight:
        revision: 3
group: p3
role: meta
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: phase
    glob: architecture/roadmap/phase-3-preflight-and-waits.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0122-*.md
  - name: uninterrupted
    glob: roadmap/ticket/TICKET-0116-*.md
  - name: detailing-kind
    glob: roadmap/ticket/TICKET-0126-*.md
  - name: detailing-draft
    glob: roadmap/ticket/TICKET-0127-*.md
  - name: detailing-migration
    glob: roadmap/ticket/TICKET-0135-*.md
rework: 0
attempts: 0
blockers:
  - id: B1
    question: 'TICKET-0136: after migrating TICKET-0126 to detail, TICKET-0135 (a
      resolved Detail ticket) still has ''details TICKET-0126'', which at-roadmap
      lint reports as an error; 0135''s refs can''t be changed through at-roadmap
      and hand edits are ruled out. Leave 0126 as grilling, let ticket update rewrite
      a resolved Detail ticket''s details refs (coder Task), or something else?'
    raised-by: agent:meta
    raised: 2026-12-03T13:21:41.470086200Z
    answer: Leave TICKET-0126 as grilling (TICKET-0136).
    resolved-by: human:tsbo
    resolved: 2026-12-03T13:24:20.683052100Z
preflight-validation:
  revision: 18
  policy: v1
---
Migrate the Detailing tickets as [An uninterrupted Task List](roadmap/ticket/TICKET-0116-an-uninterrupted-task-list.md) item 11 decides, now that the Tools and skills handle `detail`, with the `ticket update --kind detail` that T-0083 builds for resolved `grilling` tickets ([Detailing T-0076](roadmap/ticket/TICKET-0135-detailing-t-0076-migrating-resolved-tick.md)):

- **Which tickets**: every ticket from TICKET-0077 to 0114, titled "Detailing …" or not (0078, 0080, 0083, 0087, 0088, 0090, 0093, 0095 included; 0088 is uncertain), except 0094, 0102, 0103 and 0105, which stay `grilling`; and the interim `grilling` tickets "Detailing …" of 0116 item 10: TICKET-0118, 0122, 0125, 0126, 0127, 0128, 0129 and 0131. TICKET-0065 and 0076 are not checked.
- **Classify first**: for each ticket record the outcome (`detail` or stays `grilling`), the reason, and for `detail` the planned `tasks` and refs, with `at-task log`, before changing any ticket. One that holds implementation detail only becomes `detail`; one with any architecture content stays `grilling` whole; when in doubt, it stays `grilling`.
- **`tasks`**: every Task whose inputs name the ticket by glob, plus every Task Handle the Resolution names as detailed (not a mention inside a ticket Handle such as TICKET-0076). A ticket for which no Task resolves stays `grilling`, with that reason.
- **Refs**: each `amends` becomes `details`. An `amends` to a ticket that is itself migrated becomes `details` to the decision tickets that target details, followed transitively (e.g. 0109 then details 0062 and 0076); the direct link stays in the Resolution text. The Resolution and gist stay verbatim.
- Change the tickets only through `at-roadmap ticket update <ticket> --revision <n> --kind detail --tasks … --ref …`; no file is edited by hand.

Write the list of checked tickets with the outcome and the reason for each into the finish summary. Check that `at-roadmap lint` is clean and that `at-roadmap show MAP-0001` lists the migrated tickets under Details.

## History

- 2026-12-01T15:44:23.902215400Z r1 agent:meta — created
- 2026-12-02T12:59:19.061200700Z r2 agent:meta update content {description, inputs} — updated
- 2026-12-02T13:36:51.571062900Z r3 agent:meta update content {description, inputs} — updated
- 2026-12-03T12:36:37.328072600Z r4 agent:meta [open → draft] stale lifecycle — preconditions changed since the Preflight: no Pin
- 2026-12-03T12:36:46.337708900Z r5 agent:meta [draft → in-progress] start lifecycle — started
- 2026-12-03T12:45:49.944181100Z r6 agent:meta refine content {description, inputs} — refined
- 2026-12-03T12:45:52.708962300Z agent:meta log lifecycle — Preflight Q1 [detail]: T-0083 builds ticket update --kind detail for resolved grilling tickets; T-0076 depends on it (TICKET-0135)
- 2026-12-03T12:45:55.938626900Z agent:meta log lifecycle — Preflight Q2 [Task]: check all of TICKET-0077..0114 except 0094/0102/0103/0105, plus 0118, 0122, 0125-0129, 0131; not 0065, 0076
- 2026-12-03T12:45:59.047736900Z agent:meta log lifecycle — Preflight Q3 [Task]: amends to a migrated ticket becomes details to that ticket's detailed decision tickets, transitively
- 2026-12-03T12:46:02.197801700Z agent:meta log lifecycle — Preflight Q4 [Task]: tasks = Tasks whose inputs name the ticket plus Task Handles named as detailed; none resolves -> stays grilling
- 2026-12-03T12:46:05.337112700Z agent:meta log lifecycle — Preflight Q5 [Task]: classify and log every ticket before migrating; in doubt stays grilling
- 2026-12-03T12:46:16.109682600Z r7 agent:meta refine content {description} — refined
- 2026-12-03T12:46:20.962470000Z r8 agent:meta [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight: no way existed to change a resolved ticket's kind; new coder Task T-0083 builds ticket update --kind detail for resolved grilling tickets (Detail ticket TICKET-0135); T-0076 refined: scope all of 0077-0114 bar 0094/0102/0103/0105 plus interim 0118/0122/0125-0129/0131, transitive details for chained amends, tasks from input globs, classify before migrating.; waiting for approval
- 2026-12-03T12:47:41.293146900Z r9 human:tsbo [awaiting-approval → open] approve lifecycle — approved
- 2026-12-03T12:48:13.505114500Z r10 human:tsbo [open → draft] update content {depends-on} — updated
- 2026-12-03T13:13:13.387606000Z r11 agent:meta [draft → in-progress] start lifecycle — started
- 2026-12-03T13:13:26.916574200Z agent:meta log lifecycle — Preflight: nothing found; checked the description against TICKET-0116/0122/0126/0127/0135, the new depends-on T-0083 (done; ticket update --kind detail is built), and open tickets 0119/0133/0134 (none an input)
- 2026-12-03T13:13:31.385747900Z r12 agent:meta [in-progress → open] finish lifecycle — finished the Preflight: Preflight: nothing found; the only change since the approved Preflight is the dependency on T-0083, which is done and provides ticket update --kind detail.
- 2026-12-03T13:13:42.575191800Z r13 agent:meta [open → in-progress] start lifecycle — started
- 2026-12-03T13:18:23.965575400Z agent:meta log lifecycle — Classification rule: detail = pins down how named Tasks build what decisions settled (classes, flags and messages of decided commands, tests, outputs, Task split); stays grilling for a CONTEXT.md term or ADR, a change of what a decision says, a new user-facing concept, anything beyond its Tasks, being the target of a decision's amends, or no Task resolving; in doubt grilling
- 2026-12-03T13:18:26.675668000Z agent:meta log lifecycle — Classify TICKET-0077: grilling: adds three terms to CONTEXT.md (Snapshot, Run Snapshot, effective schema) and item 3 states the Task model for P3 (no draft status)
- 2026-12-03T13:18:29.765604300Z agent:meta log lifecycle — Classify TICKET-0078: grilling: a decision, not a Detailing; new list/lint behaviour in at-task, at-template and at-roadmap, amending 0008, 0049, 0059
- 2026-12-03T13:18:32.831021300Z agent:meta log lifecycle — Classify TICKET-0079: grilling: implementation only, but no Task resolves (its Resolution names none, no Task input names it)
- 2026-12-03T13:18:35.948603300Z agent:meta log lifecycle — Classify TICKET-0080: grilling: new status draft, Consult Levels, new terms in CONTEXT.md, reverses 0057 items 2 and 7
- 2026-12-03T13:18:38.926319100Z agent:meta log lifecycle — Classify TICKET-0081: detail: Lease refactor into common, classes, tests and outputs of T-0036 only; tasks T-0036; amends 0058 -> details 0058
- 2026-12-03T13:18:41.946169000Z agent:meta log lifecycle — Classify TICKET-0082: grilling: new term Leaf operation, two ADRs (successor of ADR 0006), the x-leaf concept and the Workspace-type owner rule
- 2026-12-03T13:18:44.896137500Z agent:meta log lifecycle — Classify TICKET-0083: grilling: new term Pin, pins on refs in every store, amends eight decisions
- 2026-12-03T13:18:47.842015300Z agent:meta log lifecycle — Classify TICKET-0084: grilling: the ADR Deciding is kept apart from implementing, the type map and no blocking edges into other stores (amends 0059)
- 2026-12-03T13:18:50.922730600Z agent:meta log lifecycle — Classify TICKET-0085: grilling: new term Content revision in CONTEXT.md, a Tool field of every lifecycle type
- 2026-12-03T13:18:53.962363500Z agent:meta log lifecycle — Classify TICKET-0086: grilling: item 1 introduces the rN revision marker in every History line, a format later shared by every store (0093 item 3, 0122 item 3); in doubt
- 2026-12-03T13:18:57.093175900Z agent:meta log lifecycle — Classify TICKET-0087: grilling: a decision on a Blocker; errors as JSON and reports as the response for every Tool, amending 0005 and 0029
- 2026-12-03T13:19:00.175698000Z agent:meta log lifecycle — Classify TICKET-0088: grilling: uncertain (0116 item 11); decided on a Blocker, drops 0086's Markdown form of the refusal; in doubt
- 2026-12-03T13:19:03.262747700Z agent:meta log lifecycle — Classify TICKET-0089: grilling: item 4 rejects 0011 item 5's Blocker path for group update (refuses instead), item 2 rules out raising on the Group description; changes decided behaviour
- 2026-12-03T13:19:06.327210700Z agent:meta log lifecycle — Classify TICKET-0090: grilling: a decision on a Blocker settling what a Group var change means for every member (semantics of group update)
- 2026-12-03T13:19:09.527199900Z agent:meta log lifecycle — Classify TICKET-0091: grilling: replaces 0083 item 12's window (start of the current round, not the later of first start and last finish)
- 2026-12-03T13:19:12.687308200Z agent:meta log lifecycle — Classify TICKET-0092: detail: implements 0087 item 3 (Result.Report, adapters, tests, outputs) for T-0055 only; tasks T-0055; amends 0039, 0040 -> details 0039, 0040
- 2026-12-03T13:19:15.859309500Z agent:meta log lifecycle — Classify TICKET-0093: grilling: per-store open statuses amend 0083 item 6, new roadmap behaviour (--blocked-by "" , list hiding withdrawn), raises the open ticket 0094 beyond its Tasks
- 2026-12-03T13:19:18.877497500Z agent:meta log lifecycle — Classify TICKET-0095: grilling: implementation only, but no Task resolves (its Resolution names none, no Task input names it)
- 2026-12-03T13:19:21.963269000Z agent:meta log lifecycle — Classify TICKET-0096: grilling: implementation only, but no Task resolves (T-0038 is named only for a test, not as detailed; no Task input names it)
- 2026-12-03T13:19:25.152093600Z agent:meta log lifecycle — Classify TICKET-0097: grilling: amends 0059 items 10, 11 and 13 (frontier over all active Maps, the stops across Maps, per-kind Lease lengths), contract of new commands
- 2026-12-03T13:19:28.289327900Z agent:meta log lifecycle — Classify TICKET-0098: grilling: amends 0059 items 6 and 14 (reach refused while claimed, reach refuses an Agent: a human-only rule)
- 2026-12-03T13:19:31.357874000Z agent:meta log lifecycle — Classify TICKET-0099: grilling: a new Tool at-wayfinder, the import-batch leaf, new Tasks, amends 0076 items 10, 11 and 14
- 2026-12-03T13:19:34.385945900Z agent:meta log lifecycle — Classify TICKET-0100: detail: fixture, History texts, violations, link handling and tests of at-wayfinder import within 0099; tasks T-0058 (named) plus T-0059, T-0063 (input globs); amends 0099 -> details 0099
- 2026-12-03T13:19:37.555203700Z agent:meta log lifecycle — Classify TICKET-0101: grilling: defines the research-note type's schema and teaches common's validator minItems and anyOf for every type and contract; raises the open tickets 0102 and 0103
- 2026-12-03T13:19:40.920823200Z agent:meta log lifecycle — Classify TICKET-0104: grilling: item 3 drops per-context ADR stores (one ADR store per Workspace), item 5 how a decision is changed; raises the open ticket 0105
- 2026-12-03T13:19:44.159326400Z agent:meta log lifecycle — Classify TICKET-0106: grilling: the grilling skill's handover contract and recording on Maps, amending 0076 item 4; used by every caller
- 2026-12-03T13:19:47.400011600Z agent:meta log lifecycle — Classify TICKET-0107: grilling: amends 0076 items 4 and 5 (setup not called, ticket resolve, Research Note linked by text), the tracker doc's mapping
- 2026-12-03T13:19:50.558472500Z agent:meta log lifecycle — Classify TICKET-0108: grilling: reinterprets 0060's one wayfinder session as one sitting of several sessions (amends 0060 and 0076 item 8); in doubt
- 2026-12-03T13:19:53.809780600Z agent:meta log lifecycle — Classify TICKET-0109: grilling: new wayfinder invocation (tend the map) and three new Tasks; amends 0106, 0107 and 0108
- 2026-12-03T13:19:57.359144100Z agent:meta log lifecycle — Classify TICKET-0110: detail: the written-record fix (index lock, move retry, reindex as repair, log/release refuse hand edits) of T-0060 within 0109 items 2 and 11; tasks T-0060; amends 0109 -> details 0109
- 2026-12-03T13:20:00.938952000Z agent:meta log lifecycle — Classify TICKET-0111: grilling: item 1 adds an invocation without argument and items 5-6 change what tending does, amending 0109 item 5's user-facing skill behaviour; in doubt
- 2026-12-03T13:20:04.029710900Z agent:meta log lifecycle — Classify TICKET-0112: detail: the wording fixes 0109 items 3, 4, 7, 8 and 10 decide, for T-0062 only; tasks T-0062; amends 0109 -> details 0109
- 2026-12-03T13:20:07.456118700Z agent:meta log lifecycle — Classify TICKET-0113: grilling: item 5 switches the decision conventions in CLAUDE.md and architecture/CLAUDE.md, later amended by the decision 0116
- 2026-12-03T13:20:10.729907200Z agent:meta log lifecycle — Classify TICKET-0114: grilling: amended by the decision ticket 0115 (item 12), so it is treated as a decision; a Detail ticket is never an amends target
- 2026-12-03T13:20:14.055108700Z agent:meta log lifecycle — Classify TICKET-0118: grilling: item 6 places deferred findings and open tickets into the P3 and P7 phase files, item 5 creates a ticket; reaches beyond the Task List
- 2026-12-03T13:20:17.332646800Z agent:meta log lifecycle — Classify TICKET-0122: grilling: item 2 sets the phase file's Deliverables and Done when (planning, as the item itself says), item 9 replaces 0080 item 5's reopen --to by redo --to
- 2026-12-03T13:20:20.650600800Z agent:meta log lifecycle — Classify TICKET-0125: detail: the History line parser for T-0067 and T-0071, reading 0122 item 3; tasks T-0067, T-0071 (named and by input glob); no amends, so no details ref
- 2026-12-03T13:20:23.962469800Z agent:meta log lifecycle — Classify TICKET-0126: detail: implementation of 0116 items 4, 5 and 11 for T-0068; tasks T-0068, T-0076 (named) plus T-0083 (input glob); no amends, so no details ref
- 2026-12-03T13:20:27.379461800Z agent:meta log lifecycle — Classify TICKET-0127: grilling: item 2 sets the Task model's stage field, which the decision ticket 0132 amends; a Detail ticket is never an amends target
- 2026-12-03T13:20:30.693570400Z agent:meta log lifecycle — Classify TICKET-0128: detail: implementation of 0120, 0121 and 0033 for T-0070 to T-0073; tasks T-0070, T-0071, T-0072, T-0073 (named) plus T-0082 (input glob); no amends, so no details ref
- 2026-12-03T13:20:34.065328800Z agent:meta log lifecycle — Classify TICKET-0129: detail: the awaits tickets in the Preflight Pin for T-0071 and T-0073; tasks T-0071, T-0073; no amends, so no details ref
- 2026-12-03T13:20:37.406292400Z agent:meta log lifecycle — Classify TICKET-0131: detail: rendering the Preflight Prompt for T-0072 and T-0073; tasks T-0072, T-0073 (named and by input glob); no amends, so no details ref
- 2026-12-03T13:21:38.678686500Z agent:meta log lifecycle — Migrated with ticket update --kind detail: 0081, 0092, 0100, 0110, 0112, 0125, 0126, 0128, 0129, 0131 (all exit 0); show MAP-0001 lists them under Details. at-roadmap lint: 1 error, TICKET-0135 details TICKET-0126, now a Detail ticket; opened TICKET-0136
- 2026-12-03T13:21:41.470086200Z r14 agent:meta [in-progress → open] blocker add lifecycle — blocker raised: TICKET-0136: after migrating TICKET-0126 to detail, TICKET-0135 (a resolved Detail ticket) still has 'details TICKET-0126', which at-roadmap lint reports as an error; 0135's refs can't be changed through at-roadmap and hand edits are ruled out. Leave 0126 as grilling, let ticket update rewrite a resolved Detail ticket's details refs (coder Task), or something else?
- 2026-12-03T13:24:20.683052100Z r15 human:tsbo blocker resolve lifecycle — blocker B1 resolved: Leave TICKET-0126 as grilling (TICKET-0136).
- 2026-12-03T13:24:34.655872400Z r16 agent:meta [open → draft] stale lifecycle — preconditions changed since the Preflight: TICKET-0126 r3→r4
- 2026-12-03T13:24:53.600315700Z r17 agent:meta [draft → in-progress] start lifecycle — started
- 2026-12-03T13:24:55.622879700Z agent:meta log lifecycle — Preflight: nothing found; the stale input TICKET-0126 was changed by this Task's own migration and is restored to grilling r3 as TICKET-0136 decides; checked TICKET-0136 and B1's answer
- 2026-12-03T13:25:00.326433400Z r18 agent:meta [in-progress → open] finish lifecycle — finished the Preflight: Preflight: nothing found; 0126's change was T-0076's own migration, undone per TICKET-0136.
- 2026-12-03T13:25:12.822339100Z r19 agent:meta [open → in-progress] start lifecycle — started
- 2026-12-03T13:25:14.678408600Z agent:meta log lifecycle — Reclassify TICKET-0126: stays grilling, as the human decided in TICKET-0136 (TICKET-0135 details it); its migration is undone (file restored to r3, at-roadmap reindex)
- 2026-12-03T13:25:28.189276800Z r20 agent:meta [in-progress → in-review] finish lifecycle — finished: Migrated to detail (implementation only, tasks from the Resolution and input globs, amends->details): 0081 (T-0036; 0058), 0092 (T-0055; 0039, 0040), 0100 (T-0058/0059/0063; 0099), 0110 (T-0060; 0109), 0112 (T-0062; 0109), 0125 (T-0067/0071), 0128 (T-0070..0073, T-0082), 0129 (T-0071/0073), 0131 (T-0072/0073). Stay grilling: no Task resolves: 0079, 0095, 0096; target of a decision's amends: 0114 (0115), 0127 (0132), 0126 (detailed by 0135, TICKET-0136); CONTEXT.md term or ADR: 0077, 0080, 0082, 0083, 0084, 0085; change what a decision says or a new user-facing concept: 0078, 0087, 0089, 0090, 0091, 0093, 0097, 0098, 0099, 0101, 0104, 0106, 0107, 0109, 0113; beyond the Task List: 0118, 0122; in doubt: 0086, 0088, 0108, 0111. Reasons per ticket are in the History. at-roadmap lint clean, show MAP-0001 lists the nine under Details. Reviewer: the doubtful calls, the strict no-Task rule (6 of 0077-0114 migrated vs. the first count of 15), and the reindex after restoring 0126.; waiting for review
- 2026-12-03T13:26:27.507450800Z r21 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0077
- 2026-12-09T13:30:20.124971400Z r22 human:tsbo migrate lifecycle — moved the Preflight Pin into the refs
