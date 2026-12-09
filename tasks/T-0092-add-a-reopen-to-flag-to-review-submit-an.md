---
id: T-01M906QEQKSKN4EW5GW1Y2A03Y
handle: T-0092
type: task
title: Add a --reopen-to flag to review submit and at-review create
status: done
revision: 9
created: 2026-12-04T09:38:51.786256400Z
updated: 2026-12-09T13:30:20.405333600Z
author: agent:meta
refs:
  - id: T-01M906Q73DDHANT4KRBYER2YB7
    rel: depends-on
    handle: T-0091
  - id: TICKET-01M906V39HH12SPYGEXTP69KQV
    rel: input
    handle: TICKET-0139
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPYG09AYKC45B6VTXV1E
    rel: input
    handle: TICKET-0080
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M906V39HH12SPYGEXTP69KQV
    rel: detailed-by
    handle: TICKET-0139
    pins:
      preflight:
        revision: 3
group: p4
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-4-tool-fixes-and-ticket-prompts.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0139-*.md
  - name: review-p3
    glob: architecture/roadmap/reviews/phase-3-review.md
  - name: drafts
    glob: roadmap/ticket/TICKET-0080-*.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
  - path: tools/doc/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v1
---
P3 review finding 6 (input `review-p3`): `at-task review submit` and `at-review create` get a flag `--reopen-to <draft|open>` beside the field `reopen-to` of the Review Report ([Drafts and Consult Levels](roadmap/ticket/TICKET-0080-drafts-and-consult-levels.md) item 6, input `drafts`); the default stays `open`.

Behaviour, settled in the Preflight:

- `at-review create --reopen-to <draft|open>` writes `reopen-to` into the new draft Report. Giving it together with `--field reopen-to=...` is refused (exit 5, naming both), even when the values agree; `--field reopen-to=` alone keeps working. `at-review submit` and `at-doc create` get no flag.
- `at-task review submit --reopen-to <draft|open>` is an override for that one call: the Task goes to the given status, whatever the Report's `reopen-to` holds. The Report stays untouched (at-task never changes it); the History line says where the Task went. Without the flag the Report's field decides, as today.
- With verdict `approved` the flag is refused (exit 5) for either value, before anything is written or changed: on create the verdict is `--verdict`, on submit the Report's verdict. A value other than `draft` or `open` is exit 2 from the contract's enum.
- Both contracts (`tools/task/src/main/resources/openapi.yaml`, `tools/doc/src/main/resources/openapi.yaml`) document the flag in the help of `review submit` and `review create`, replacing the mention of `--field reopen-to=draft`; `architecture/README.md` stays as it is.

Tests (through CliHarness): both commands with `--reopen-to draft` send the Task to `draft` (on submit with a Report that carries no field, and with one that says `open`); the default stays `open`; the refusals (approved on both commands, both flag and `--field` on create); the test `TaskCliTest$ReviewSubmit#reopenToOpenIsTheDefault` no longer sets the field (P3 review finding 24); `theHelpNamesReopenTo` and `ReviewCliTest`'s assertion on `--field reopen-to=draft.` follow the new help.

## History

- 2026-12-04T09:38:51.732120300Z r1 agent:meta create content — created
- 2026-12-04T21:37:14.916903337Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-04T21:39:32.229730031Z r3 agent:coder refine content {description} — refined
- 2026-12-04T21:39:34.184310365Z agent:coder log lifecycle — Preflight decisions: --reopen-to on at-task review submit overrides the Report's field for that call (Report untouched), on at-review create writes the field; refused (exit 5) with verdict approved for either value and when given with --field reopen-to=; scope: both contracts' help, tests, no flag on at-review submit, README untouched
- 2026-12-04T21:39:37.598788255Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight settled the semantics of --reopen-to (override on submit, field on create), its refusals and the scope, and recorded them in the description.; waiting for approval
- 2026-12-04T21:40:58.532558593Z r5 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-04T21:41:37.271617399Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-04T21:48:23.354435183Z agent:coder log lifecycle — Built --reopen-to: override on at-task review submit, field on at-review create; refusals and tests; mvn verify green
- 2026-12-04T21:48:26.308712945Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: Added --reopen-to <draft|open> to at-task review submit (override for the call, Report untouched) and at-review create (writes the field), refused with verdict approved and beside --field reopen-to=; contracts, help and tests updated, mvn verify green.; waiting for review
- 2026-12-04T21:49:51.360789765Z r8 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0090
- 2026-12-09T13:30:20.405333600Z r9 human:tsbo migrate lifecycle — moved the Preflight Pin into the refs
