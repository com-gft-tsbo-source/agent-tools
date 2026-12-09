---
id: T-01M8XYZRG31MHVVDAPC38FWT34
handle: T-0083
type: task
title: Let ticket update migrate a resolved Detailing ticket to detail
status: done
revision: 9
created: 2026-12-03T12:45:06.454714800Z
updated: 2026-12-09T13:30:20.232517400Z
author: human:tsbo
refs:
  - id: T-01M8S4EHEAHHVYXX662WJ4597S
    rel: depends-on
    handle: T-0075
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
role: coder
template: work-on-task
review: human
inputs:
  - name: uninterrupted
    glob: roadmap/ticket/TICKET-0116-*.md
  - name: detailing-kind
    glob: roadmap/ticket/TICKET-0126-*.md
  - name: detailing-migration
    glob: roadmap/ticket/TICKET-0135-*.md
rework: 0
attempts: 0
blockers: []
outputs:
  - path: tools/roadmap/src/main/resources/openapi.yaml
  - path: tools/roadmap/src/main/java/com/gft/tsbo/agenttools/roadmap/usecase/Tickets.java
  - path: tools/roadmap/src/test/java/com/gft/tsbo/agenttools/roadmap/DetailCliTest.java
preflight-validation:
  revision: 4
  policy: v1
---
Build in at-roadmap the one change T-0076 needs to migrate the Detailing tickets, as [An uninterrupted Task List](roadmap/ticket/TICKET-0116-an-uninterrupted-task-list.md) item 11 allows ("this one migration may change resolved tickets"), [Detailing T-0068](roadmap/ticket/TICKET-0126-detailing-t-0068-the-kind-detail.md) item 2 leaves to T-0076's Preflight and [Detailing T-0076](roadmap/ticket/TICKET-0135-detailing-t-0076-migrating-resolved-tick.md) item 1 settles:

- `ticket update` accepts `--kind detail` on a resolved ticket of kind `grilling`, only together with `--tasks` (required, checked as `ticket create` checks them) and optionally `--ref` (the refs other than part-of and depends-on, replaced; without it the other refs stay as they are), and no other flag (exit 5). The Resolution, the gist, `resolved` and the status stay as they are.
- The write is checked against the Detail rules of `ticket create` and `lint` (exit 5, nothing written; a left-over `amends` is refused by them) and appends one History line of class `content` for `ticket update`.
- `detail` enters the `kind` enum of `TicketChanges`; `--kind detail` on any ticket that is not a resolved `grilling` ticket (an open or claimed one included) is refused with exit 5, no longer exit 2, so the test in `DetailCliTest.java` that expects 2 changes to 5.
- Every other change of a resolved, out-of-scope or withdrawn ticket stays refused (exit 5), as does changing a Detail ticket's kind; the openapi.yaml description of `ticket update` says so.

Tests in `DetailCliTest.java`: the migration of a resolved `grilling` ticket with `amends` to `detail` with `tasks` and `details`; the migration without `--ref` of one without `amends`, keeping its refs; the refusals (another flag beside it, a kind other than `grilling` or a target other than `detail`, a ticket not resolved, missing `tasks`, a left-over `amends`, a `details` ref to a Detail ticket); the Resolution unchanged byte for byte.

## History

- 2026-12-03T12:45:06.409382300Z r1 human:tsbo create content — created
- 2026-12-03T12:51:32.189971600Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-03T12:54:45.536120900Z r3 agent:coder refine content {description, inputs, outputs} — refined
- 2026-12-03T12:54:47.535812900Z agent:coder log lifecycle — Preflight: input TICKET-0135 added, the Detail ticket that already details T-0083
- 2026-12-03T12:54:49.768107400Z agent:coder log lifecycle — Preflight decision: --ref is optional beside --kind detail; without it the other refs stay, the Detail rules check the result
- 2026-12-03T12:54:52.156120100Z agent:coder log lifecycle — Preflight decision: --kind detail on a ticket that is not a resolved grilling ticket is exit 5 (detail enters the kind enum); DetailCliTest's exit-2 case changes to 5
- 2026-12-03T12:54:54.427452600Z agent:coder log lifecycle — Preflight decision: outputs are roadmap openapi.yaml, Tickets.java and DetailCliTest.java
- 2026-12-03T12:55:01.621275700Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight added TICKET-0135 as input, made --ref optional beside --kind detail, set exit 5 for --kind detail on any ticket other than a resolved grilling one, and named the three output files.; waiting for approval
- 2026-12-03T12:55:42.098551700Z r5 human:tsbo [awaiting-approval → open] approve lifecycle — approved
- 2026-12-03T12:55:53.909169800Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-03T12:57:32.219633400Z agent:coder log lifecycle — Tests for the migration and its refusals written in DetailCliTest (Migration); ticket update lets --kind detail through on a resolved grilling ticket only with --tasks/--ref; contract updated
- 2026-12-03T13:04:23.122972900Z agent:coder log lifecycle — mvn verify green; md output checked in a scratch Workspace (migration, refusals, lint clean); tools/CLAUDE.md names Tickets.requireMigration
- 2026-12-03T13:04:26.038105300Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: ticket update turns a resolved grilling ticket into a Detail ticket with --tasks and optional --ref only, Resolution kept; reviewers should also look at the changed exit (2 to 5) for --kind detail on other tickets and the new clause in tools/CLAUDE.md.; waiting for review
- 2026-12-03T13:05:54.860385300Z r8 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0076
- 2026-12-09T13:30:20.232517400Z r9 human:tsbo migrate lifecycle — moved the Preflight Pin into the refs
