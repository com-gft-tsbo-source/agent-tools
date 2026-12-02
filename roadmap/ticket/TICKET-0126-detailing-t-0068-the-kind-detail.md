---
id: TICKET-01M8VDB1WR1DS06G7W62E55S3J
handle: TICKET-0126
type: ticket
title: 'Detailing T-0068: the kind detail'
status: resolved
revision: 3
created: 2026-12-02T12:58:13.275447000Z
updated: 2026-12-02T12:58:35.617970100Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: grilling
gist: 'Detailing T-0068: tasks checked on create and update, no kind change until
  T-0076, lint rules for Detail tickets.'
resolved: 2026-12-02T12:58:35.607021700Z
---
# Detailing T-0068: the kind detail

## Question

How T-0068 builds the kind detail of TICKET-0116 items 4 and 5 in at-roadmap, where TICKET-0116 and TICKET-0122 leave the implementation open, and what of it T-0076 (the migration) relies on.

## Resolution

Grilled with the human on 2026-12-02 (Task T-0068, purpose detail; not recorded, as a Task's session is not). Details the Tasks T-0068 and T-0076 of Group `p3`; the kind `detail` does not exist yet, so this is a `grilling` ticket "Detailing …" as [An uninterrupted Task List](TICKET-0116-an-uninterrupted-task-list.md) item 10 says, and T-0076 migrates it with the others. It pins down the implementation of 0116 items 4, 5 and 11 and of [Detailing P3](TICKET-0122-detailing-p3.md), without amending them. The points that concern T-0068 alone are in its description.

1. **`tasks` is checked wherever it is written**: on `ticket create` and on `ticket update` (changeable until the ticket is resolved), each Handle resolved through the shared ref resolution of `common`; a missing Task is refused (exit 5). It is recorded as the Task's Handle, also when given by Document ID.
2. **No kind change in T-0068**: `ticket update` cannot change a ticket's kind to `detail` (the kind is not in its enum, exit 2) nor a Detail ticket's kind to another one (exit 5). How the migration changes a resolved ticket's kind, `tasks` and refs is T-0076's to settle in its Preflight, which may lift this refusal.
3. **`at-roadmap lint` checks Detail tickets**: an error for a Detail ticket without `tasks`, for one with `amends`, for a `details` ref from a ticket that is not a Detail ticket or to a Detail ticket, and for a Handle in `tasks` that no longer resolves. The same rules hold on create, update and `import-batch`. T-0076 relies on them for "`at-roadmap lint` is clean".

## History

- 2026-12-02T12:58:13.213916300Z r1 agent:meta ticket create content — created
- 2026-12-02T12:58:34.420162700Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-02T12:58:35.611043600Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
