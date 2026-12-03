---
id: TICKET-01M8XZ02R85S1MYVEN836NK10P
handle: TICKET-0135
type: ticket
title: 'Detailing T-0076: migrating resolved tickets'
status: resolved
revision: 3
created: 2026-12-03T12:45:16.961813100Z
updated: 2026-12-03T12:45:28.791362600Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8RFVY276DMGAE0M21N6MGQG
    rel: details
    handle: TICKET-0116
  - id: TICKET-01M8VDB1WR1DS06G7W62E55S3J
    rel: details
    handle: TICKET-0126
kind: detail
tasks:
  - T-0076
  - T-0083
gist: 'Detailing T-0076: T-0083 lets ticket update turn a resolved grilling ticket
  into a Detail ticket (kind, tasks, refs only, Resolution kept); T-0076 depends on
  it and migrates with that command.'
resolved: 2026-12-03T12:45:28.776723600Z
---
# Detailing T-0076: migrating resolved tickets

## Question

How T-0076 changes a resolved ticket's kind, tasks and refs, which at-roadmap refuses today (TICKET-0126 item 2), and what T-0083 builds for it.

## Resolution

Grilled with the human on 2026-12-03 (Preflight of T-0076; not recorded, as a Task's session is not). Details the Tasks T-0076 and T-0083 of Group `p3`. It pins down the implementation of [An uninterrupted Task List](TICKET-0116-an-uninterrupted-task-list.md) item 11 and of [Detailing T-0068](TICKET-0126-detailing-t-0068-the-kind-detail.md) item 2, without amending them. The points that concern T-0076 alone are in its description.

1. **How the migration changes a resolved ticket**: at-roadmap has no way today (`ticket update` freezes a resolved ticket and refuses the kind `detail`; `import-batch` writes only new Documents), and editing the files by hand is ruled out. A coder Task T-0083 lifts the refusal narrowly: `ticket update` accepts `--kind detail` on a resolved `grilling` ticket, only together with `--tasks` and `--ref`, keeping the Resolution, the gist, `resolved` and the status, checked against the Detail rules and recorded as one History line of class `content`. Every other change of a frozen ticket stays refused.
2. **Order**: T-0076 depends on T-0083 and stays `no-code` (role meta); it migrates the tickets with that command only.

## History

- 2026-12-03T12:45:16.894491600Z r1 agent:meta ticket create content — created
- 2026-12-03T12:45:27.718096300Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-03T12:45:28.782800100Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
