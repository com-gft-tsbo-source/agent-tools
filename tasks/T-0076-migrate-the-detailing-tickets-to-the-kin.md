---
id: T-01M8S4EKW04379TP7A4231XE46
handle: T-0076
type: task
title: Migrate the Detailing tickets to the kind detail
status: draft
revision: 10
created: 2026-12-01T15:44:23.954865800Z
updated: 2026-12-03T12:48:13.505114500Z
author: agent:meta
refs:
  - id: T-01M8S4EHEAHHVYXX662WJ4597S
    rel: depends-on
    handle: T-0075
  - id: T-01M8XYZRG31MHVVDAPC38FWT34
    rel: depends-on
    handle: T-0083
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
blockers: []
stage: preflight
preflight-pin:
  revision: 8
  refs:
    TICKET-0122: 3
    TICKET-0116: 3
    TICKET-0126: 3
    TICKET-0127: 3
    TICKET-0135: 3
  matches:
    - TICKET-0122
    - TICKET-0116
    - TICKET-0126
    - TICKET-0127
    - TICKET-0135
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
