---
id: T-01M75EDED889TJS6PYN1ATKPAT
handle: T-0010
type: task
title: P2 review
status: done
revision: 13
created: 2026-11-11T13:58:00.888855900Z
updated: 2026-11-20T12:44:18.004367900Z
author: agent:meta
refs:
  - id: T-01M75ED9XBCKMG3J9JD04A61S3
    rel: depends-on
  - id: T-01M77VXD4WW8HTEK1DM7NRTC4E
    rel: depends-on
  - id: T-01M75EDAEBMPR34DPKV7KMWMKQ
    rel: depends-on
  - id: T-01M75EDAYBT38V6RZFWDBQE0NS
    rel: depends-on
  - id: T-01M782EN0CM5S367Q0X0WMPFTX
    rel: depends-on
  - id: T-01M75EDBCCSNPX4FMGYVZZPX23
    rel: depends-on
  - id: T-01M75EDBXVBS4069041CR026AX
    rel: depends-on
  - id: T-01M7ABKVAF4MPZYYX2DGZVF34V
    rel: depends-on
  - id: T-01M75EDCE4NE9V01FH8R9DRF5S
    rel: depends-on
  - id: T-01M78BK2PT177AQ4FAF196WYGE
    rel: depends-on
  - id: T-01M7AB6T1N7QVQ8BWNKK10AXM5
    rel: depends-on
  - id: T-01M75EDCXD8AD9V8753ZR81695
    rel: depends-on
  - id: T-01M77M2G7SZNA8RRXTG6FQNZ6G
    rel: depends-on
  - id: T-01M782ENH3H7RVJZPW4QG1ETRG
    rel: depends-on
  - id: T-01M7MAPFZPJ073H3WCTA5QQSF1
    rel: depends-on
  - id: T-01M7MD7YD1MAGXAX5XW46D5RSY
    rel: depends-on
  - id: T-01M7MFYJF51D6A6G5AQ7PPSVKQ
    rel: depends-on
  - id: T-01M7MWQPEEKFPXQWQF9ABTQ3SR
    rel: depends-on
  - id: T-01M7MWR0BWYXGEFSW6KXAKXCJA
    rel: depends-on
  - id: T-01M7MWR1AEJ2NP9PHBE6BM18TS
    rel: depends-on
  - id: T-01M7MWR2BA5AAF4ZFV9R4MQZ5K
    rel: depends-on
  - id: T-01M7MWR38D51HJ8HJSTTEJ3Q77
    rel: depends-on
  - id: T-01M7MWR48G04BABJF8XPP8TQKY
    rel: depends-on
  - id: T-01M7SK4NQKRMNQ088M4F9TGZW7
    rel: depends-on
  - id: T-01M75EDDC986HWTK6YR9P9DBHG
    rel: depends-on
  - id: T-01M75EDDVPNZGVNP1MXTK3N7AG
    rel: depends-on
  - id: T-01M7SMB03W7P3TXHP5M6XXWYFX
    rel: depends-on
group: p2
role: reviewer
review: human
rework: 0
attempts: 0
blockers: []
template: work-on-task
outputs:
  - path: architecture/roadmap/reviews/phase-2-review.md
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/070-reviewing-a-phase.md
  - name: phase
    glob: architecture/roadmap/phase-2-specs-and-documents.md
  - name: tickets
    glob: architecture/roadmap/tickets/*.md
  - name: map
    glob: architecture/roadmap/map.md
  - name: readme
    glob: architecture/README.md
  - name: context
    glob: CONTEXT.md
  - name: plan
    id: PLAN-0001
---
Review P2 against its "done when" list before P2b starts, as [Reviewing a phase](architecture/roadmap/tickets/070-reviewing-a-phase.md) decides. You prepare the review; the human decides. You change no code and no docs, and you create no Tasks: your only output is the review file.

## Scope

1. **Done when**: check each of the 11 items in the phase file's "Done when" list. For each, give a verdict (*met*, *partly*, *not met*) and its evidence:
   - the tests that cover it, by class and method;
   - where no test covers it end to end, a short command sequence run in a scratch Workspace (a fresh directory in the scratchpad, with the Executables run from inside it), with the output quoted.
2. **Drift between Tasks**: compare
   - the phase file's Deliverables with the Detail tickets they link (a ticket's "Amended by" notes count);
   - `architecture/README.md` (layout and Tools table), `CONTEXT.md`, `CLAUDE.md`, `tools/CLAUDE.md` and `architecture/CLAUDE.md` with the code and the `--help` of the Executables;
   - the open tickets on the map (`status: open` in `architecture/roadmap/tickets/`) with the phase files: each must be assigned to a later phase.
   Do not review code quality or Clean Architecture: every Task had its own review.
3. **Findings**: every *partly*, *not met* and drift row becomes a numbered finding with one proposed outcome and a reason: *fix in P2* (a new `p2` Task that closing P2 waits for), *defer to P2b/P3/…* (recorded in the phase file) or *accept* (recorded as a choice). The human decides per finding when reviewing this Task.

## Evidence rules

- Run `mvn verify` once at the start, through the Bash tool as CLAUDE.md says; it builds `dist/` and must be green. Report it in the review if it is not.
- On the repo's own Workspace run only read-only commands: `at-doc lint`, `at-doc list`, `at-task list`, `at-task show`, `--help`. Never write to the repo's `docs/` or `tasks/`.
- Quote outputs short: the lines that prove the point.

## The review file

Write `architecture/roadmap/reviews/phase-2-review.md` (create the directory) in English with a title `# P2 review` and three sections:

- `## Done when`: a table with one row per item: number, item (short), verdict, evidence.
- `## Drift`: a table with one row per mismatch: file, what it says, what the code or ticket says. Write "None." if there is none.
- `## Findings`: a numbered list; each finding names its source (a Done-when item or a Drift row), the proposed outcome and the reason, and ends with `Decision:` left empty for the human. Write "None." if there is none.

## Working rules that do not apply

This Task writes no code: "work test-first" and "check the `--format md` output of every new or changed command" from the Group's rules do not apply. Work on branch `p2/phase-review`; the only file you commit is the review file, and only when the human asks.

## Finish

In the finish summary give the counts (items met / partly / not met, drift rows, findings) and name the findings a reviewer should look at first. The human then reviews this Task with `at-review`; that Review Report is P2's verdict, and the Task "Close P2" records it in the phase file.

## History

- 2026-11-11T13:58:00.867316400Z agent:meta — created
- 2026-11-12T11:27:14.262648400Z agent:meta — updated template
- 2026-11-12T11:28:17.655973300Z agent:meta — updated outputs
- 2026-11-12T14:28:30.620501400Z agent:meta — updated depends-on
- 2026-11-12T17:06:40.674700600Z agent:meta — updated depends-on
- 2026-11-17T13:57:15.730937600Z agent:meta — updated depends-on
- 2026-11-19T09:45:27.017310800Z agent:meta — updated depends-on
- 2026-11-19T10:06:31.372615400Z agent:meta — updated depends-on
- 2026-11-19T17:09:48.086292600Z agent:meta — updated depends-on
- 2026-11-20T11:52:38.638558100Z agent:meta — updated description, inputs, outputs, depends-on
- 2026-11-20T11:59:48.404236300Z agent:reviewer [open → in-progress] — started
- 2026-11-20T12:00:45.054761200Z agent:reviewer — Read the inputs; mvn verify green; dispatched evidence checks for done-when 1-11 and the drift checks.
- 2026-11-20T12:05:38.142123700Z agent:reviewer — Items 1-3 and both drift checks in; reproduced the jsonl --fields bug and the missing-hash refusal on submit.
- 2026-11-20T12:10:38.868379100Z agent:reviewer — Wrote architecture/roadmap/reviews/phase-2-review.md: 11 done-when rows, 15 drift rows, 23 findings with proposed outcomes.
- 2026-11-20T12:10:40.967382100Z agent:reviewer [in-progress → in-review] — finished: P2 review written to architecture/roadmap/reviews/phase-2-review.md: 8 of 11 done-when items met, 3 partly (2, 3, 10), 0 not met; 15 drift rows; 23 findings (13 fix in P2, 3 defer to P2b, 7 accept); look first at findings 1 (jsonl --fields prints refs instead of Documents, in common's Renderer), 2 (submit does not fill a missing evidence hash) and 3 (at-doc create drops unknown body keys), and at the proposal to bundle the code fixes (1-4, 7, 8) and the doc fixes (11-13, 15, 16) into two new p2 Tasks before T-0029.; waiting for review
- 2026-11-20T12:44:18.004367900Z human:tsbo [in-review → done] — approved in REVIEW-0030
