---
id: T-01M8S4B9QFQ1GC0YPSYYN1EGG0
handle: T-0068
type: task
title: Add the ticket kind detail to at-roadmap
status: open
revision: 1
created: 2026-12-01T15:42:35.266817900Z
updated: 2026-12-01T15:42:35.266817900Z
author: agent:meta
refs:
  - id: T-01M8S4B7C7562EG9WSFV48GY6Z
    rel: depends-on
    handle: T-0067
group: p3
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-3-preflight-and-waits.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0122-*.md
  - name: uninterrupted
    glob: roadmap/ticket/TICKET-0116-*.md
outputs:
  - path: types/ticket.schema.json
rework: 0
attempts: 0
blockers: []
---
Build the kind `detail` of [An uninterrupted Task List](roadmap/ticket/TICKET-0116-an-uninterrupted-task-list.md) items 4 and 5 in `at-roadmap`:

- `ticket create --kind detail` with a required field `tasks`: the Handles of the Tasks it details, checked on create through the shared ref resolution of `common` (`OwnerReferences`; a missing Task is refused) and only recorded afterwards. Filterable with `tasks ~ T-NNNN`. Its driver is derived as `human`, as for `grilling`.
- A Detail ticket stays `part-of` its Map but is listed neither in Decisions so far nor in the frontier or `next`; `at-roadmap show` lists it in a section `Details` of its own, grouped by Task.
- No `amends` from a Detail ticket (refused, exit 5). A new rel `details` (targets `ticket`), declared in `types/ticket.schema.json`, points from a Detail ticket to the decision ticket whose implementation it pins down; `ticket show` of the decision ticket prints `Detailed by` beside `Amended by`.
- `--help`, the OpenAPI contract and `--format md` say all of this; new operations write the marked History of T-0067.

Tests: CLI tests in a scratch Workspace for create (missing `tasks`, unknown Task, `amends` refused), the filter, `show` with its Details section and the frontier without Detail tickets, and `ticket show` with Detailed by.

## History

- 2026-12-01T15:42:35.223578900Z r1 agent:meta — created
