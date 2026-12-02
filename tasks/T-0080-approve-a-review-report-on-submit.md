---
id: T-01M8V0R576VZK82GH3YVT5QYDH
handle: T-0080
type: task
title: Approve a Review Report on submit
status: done
revision: 5
created: 2026-12-02T09:18:11.195050600Z
updated: 2026-12-02T09:45:05.187243400Z
author: agent:meta
refs: []
group: p3
role: coder
template: work-on-task
review: human
labels: []
inputs:
  - name: phase
    glob: architecture/roadmap/phase-3-preflight-and-waits.md
  - name: decision
    glob: roadmap/ticket/TICKET-0123-*.md
  - name: review-executable
    glob: roadmap/ticket/TICKET-0053-*.md
  - name: submitting
    glob: roadmap/ticket/TICKET-0030-*.md
  - name: frontends
    glob: roadmap/ticket/TICKET-0065-*.md
outputs:
  - path: tools/doc/src/main/java/com/gft/tsbo/agenttools/doc/usecase/Reviews.java
rework: 0
attempts: 0
blockers: []
---
Build [Faster approvals with at-review](roadmap/ticket/TICKET-0123-faster-approvals-with-at-review.md) (input `decision`), which amends items 4 and 5 of [The review Executable](roadmap/ticket/TICKET-0053-the-review-executable.md) (input `review-executable`). A Task of its own between T-0066 and T-0067; it is not part of the P3 scope in the phase file and changes nothing there.

- **`create`** (`review.create` in `tools/doc/src/main/resources/openapi.yaml`, `Reviews.create`): with `--verdict approved` the draft's body is pre-filled as an approval: the Summary says the Task is approved, Findings stays empty. With `--verdict changes-requested` the body stays the review-report skeleton as today. The status is `draft` in both cases.
- **`submit`** (`review.submit`, `Reviews.submit`): a draft whose verdict is `approved` at the time of `submit` goes straight to `approved`, recorded in `approved` as `approve` records it (by, at, revision), then it is linked through `at-task review submit` as today, so the Task goes to `done`. A draft with `changes-requested` goes to `review` and is linked as today; a report in `review` or `approved` is only linked; a superseded one is refused.
- **Unchanged**: `at-review approve`; `at-doc submit` of a Review Report (to `review`, no link, TICKET-0065 item 6, input `frontends`); `at-task review submit` and its checks (TICKET-0030, input `submitting`). `submit` and `approve` of `at-review` stay human commands.
- Update the contract descriptions of `review.create` and `review.submit`, and the `at-review` usage in `docs/` or `CLAUDE.md` files that describe the approval path, if any name it.

Tests: `create --verdict approved` writes a draft with the approval body, `changes-requested` the skeleton; `submit` of an approving draft leaves the report `approved` with its `approved` record and the Task `done`; `submit` of a `changes-requested` draft leaves the report in `review` and the Task `open` with rework + 1; a verdict changed by editing the file and `revise` before `submit` decides; `at-doc submit` of an approving draft still only moves it to `review`.

## History

- 2026-12-02T09:18:11.147959300Z r1 agent:meta — created
- 2026-12-02T09:18:25.006001500Z r2 agent:meta — updated labels
- 2026-12-02T09:37:26.773717100Z r3 agent:coder [open → in-progress] — started
- 2026-12-02T09:39:29.431005400Z agent:coder — Reviews.submit approves an approving draft (Lifecycle.approve) before linking; contract descriptions of review.create/submit and tools/CLAUDE.md updated; tests adjusted and added in ReviewCliTest and ReviewExecutableCliTest
- 2026-12-02T09:43:14.949231700Z agent:coder — mvn verify green; md output of at-review create/submit checked in a scratch Workspace
- 2026-12-02T09:43:22.110828500Z r4 agent:coder [in-progress → in-review] — finished: at-review submit now approves a draft whose verdict is approved (as approve records it) and links it, so the Task is done in one command; create already pre-fills the approval skeleton (TICKET-0071), unchanged; reviewer: note at-task still judges a human review by the report's author, so an Agent-created approving draft submitted by a human is refused for a human-review Task, and the submit response of an approving draft carries approve's superseded list; waiting for review
- 2026-12-02T09:45:05.187243400Z r5 human:tsbo [in-review → done] — approved in REVIEW-0065
