---
id: T-01M8S4EKW04379TP7A4231XE46
handle: T-0076
type: task
title: Migrate the Detailing tickets to the kind detail
status: open
revision: 1
created: 2026-12-01T15:44:23.954865800Z
updated: 2026-12-01T15:44:23.954865800Z
author: agent:meta
refs:
  - id: T-01M8S4EHEAHHVYXX662WJ4597S
    rel: depends-on
    handle: T-0075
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
rework: 0
attempts: 0
blockers: []
---
Migrate the Detailing tickets as [An uninterrupted Task List](roadmap/ticket/TICKET-0116-an-uninterrupted-task-list.md) item 11 decides, now that the Tools and skills handle `detail`:

- Check each `grilling` ticket titled "Detailing …" on MAP-0001 again (15 of TICKET-0077 to 0114 held implementation detail only by a first count; TICKET-0088 is uncertain). One that holds implementation detail only becomes kind `detail`, gets the Handles of the Tasks it details in `tasks`, and its `amends` refs become `details`; its Resolution stays verbatim. This one migration may change resolved tickets.
- Tickets with any architecture content stay `grilling` whole, as do 0094, 0102, 0103 and 0105.
- The interim `grilling` tickets of 0116 item 10 are migrated the same way: TICKET-0118 (Detailing the P2b closing) and TICKET-0122 (Detailing P3).
- Change the tickets only through `at-roadmap`. If it offers no way to change a resolved ticket's kind and refs, raise it in the Preflight before doing anything.

Write the list of checked tickets with the outcome and the reason for each into the finish summary. Check that `at-roadmap lint` is clean and that `at-roadmap show MAP-0001` lists the migrated tickets under Details.

## History

- 2026-12-01T15:44:23.902215400Z r1 agent:meta — created
