---
id: TICKET-01M8RBQ2RDZYVDZCJBKX43RY6H
handle: TICKET-0115
type: ticket
title: Ruled-out lines in the scratch import
status: resolved
revision: 3
created: 2026-12-01T08:32:06.947447200Z
updated: 2026-12-01T08:32:08.665033700Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8RA72CHQFJKRGEGMZR7QY67
    rel: depends-on
    handle: TICKET-0114
  - id: TICKET-01M8RA72CHQFJKRGEGMZR7QY67
    rel: amends
    handle: TICKET-0114
kind: grilling
gist: 'T-0059: a `wontfix` ticket''s line is dropped from the map''s `## Out of scope`,
  as Decisions so far is dropped, since `at-roadmap show` generates it from the `reason`;
  lines linking no ticket stay.'
resolved: 2026-12-01T08:32:08.657969100Z
---
# Ruled-out lines in the scratch import

## Question

[Detailing the scratch import](TICKET-0114-detailing-the-scratch-import.md) item 12 keeps a `wontfix` ticket's line verbatim in the map's `## Out of scope`, its text after `): ` becoming the ticket's `reason`. But `at-roadmap show` (`Maps.show`) appends a generated line for every out-of-scope ticket of the Map to `## Out of scope`, from its `reason`, so the imported Map would show each ruled-out ticket twice. Raised as a Blocker while working on T-0059.

## Resolution

Decided by the human on 2026-12-01, answering T-0059's Blocker. Amends [Detailing the scratch import](TICKET-0114-detailing-the-scratch-import.md) item 12. No change to `at-roadmap`, no new term, no ADR.

1. **The line is dropped**: `at-wayfinder import --dialect scratch` removes each line of the map's `## Out of scope` that links a ticket of the batch, after taking its `reason` from it; the section keeps every other line (comments, prose, bullets linking no ticket) as written. `at-roadmap show` then lists each ruled-out ticket once, generated from its `reason`, as Decisions so far is generated from the gists (076 item 11).
2. **Unchanged**: the violations of 114 item 12 (a `wontfix` ticket without a line, two lines for one ticket, a line linking a ticket that is not `wontfix`) and the rebasing of the `reason`'s links. Rejected: keeping the line and accepting the duplicate; changing `at-roadmap show` to skip tickets already linked in the section.

## History

- 2026-12-01T08:32:06.885061300Z r1 agent:meta — created
- 2026-12-01T08:32:07.804817400Z r2 agent:meta [open → claimed] — claimed
- 2026-12-01T08:32:08.659503400Z r3 agent:meta [claimed → resolved] — resolved
