---
id: TICKET-01M8EGSPYGYR7CQT38WEVJJ6WQ
handle: TICKET-0070
type: ticket
title: Reviewing a phase
status: resolved
revision: 1
created: 2026-11-27T12:48:31.696523900Z
updated: 2026-11-27T12:48:31.696523900Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYBCWJQSRCRRSXHQBSS
    rel: depends-on
    handle: TICKET-0041
  - id: TICKET-01M8EGSPYCJZY0W9HH947GYKBW
    rel: depends-on
    handle: TICKET-0053
kind: grilling
gist: '`agent:reviewer` checks every "done when" item with evidence (tests or a scratch-Workspace
  transcript) and the drift between Tasks, writing `architecture/roadmap/reviews/phase-<N>-review.md`,
  not a Review Report; it changes nothing and proposes per finding fix in the phase,
  defer or accept; the human''s Review Report on the review Task is the verdict; a
  separate `agent:meta` Task closes the phase (Status line, `CLAUDE.md` state, map;
  T-0029 for P2).'
resolved: 2026-11-27T12:48:31.617150900Z
---
# Reviewing a phase

## Question

Detailing T-0010: the outline Task "P2 review" (`role: reviewer`) promises a `review-report` Document with a `derives-from` reference to the Task. [The review Executable](TICKET-0053-the-review-executable.md) makes a Review Report's lint require exactly one `reviews` ref to a Task, and `create --task` works only for a Task `in-review`; a reviewer working on T-0010 could only write a report that fails lint. The P1a and P1b reviews were done by the human in conversation and recorded as a Status line in their phase files. Open: who reviews and in what form, what the review checks, what happens to findings, how evidence is gathered, which Group rules apply to a reviewer who writes no code, who closes the phase, and the Task's description, order and outputs.

## Resolution

> Amended by [Closing P2](TICKET-0073-closing-p2.md): the closing Task also fills the "Decision:" lines of the review file, which is one of its outputs, and names every open ticket the review finds unscheduled in a later phase file.

Decided by the human while detailing P2 Task T-0010. Uses [Outputs as a contract](TICKET-0041-outputs-as-a-contract.md) (a file output by `path`) and leaves [The review Executable](TICKET-0053-the-review-executable.md) unchanged. No new term, no ADR.

1. **The Agent prepares, the human decides**: `agent:reviewer` checks the phase and writes its result into a plain file. The human then reviews T-0010 with `at-review` as for any Task; that approved Review Report is the phase's verdict. The phase review is not itself a Review Report, so the lint rule of 053 stays as it is.
2. **What is checked**: every "done when" item of the phase file, plus drift between Tasks: the phase file against its Detail tickets; README's Tools table, `CONTEXT.md` and the `CLAUDE.md` files against the code; every open ticket on the map assigned to a later phase. No Clean-Architecture or idiom review of the code: each Task had its own review; such a pass is a Task of its own if wanted.
3. **Findings**: the reviewer changes no code and no docs. It proposes for each finding one outcome: *fix in the phase* (a new Task of the Group, which the closing waits for), *defer to …* (recorded in the phase file, as the P1a review did) or *accept* (recorded as a choice). The human decides per finding while reviewing; the reviewer creates no Tasks.
4. **The review file**: `architecture/roadmap/reviews/phase-<N>-review.md`, named in the outputs by `path`. Three sections: `## Done when`, a table with one row per item (item, verdict *met / partly / not met*, evidence); `## Drift`, a table with one row per mismatch (file, what it says, what the code or ticket says); `## Findings`, numbered, each with the proposed outcome and a reason, and room for the human's decision.
5. **Evidence**: per "done when" item the covering tests by class and method; where no test covers an item end to end, a short command sequence in a scratch Workspace with its output quoted. On the repo Workspace only read-only commands (`at-doc lint`, `at-doc list`, `at-task list`). `mvn verify` once at the start.
6. **Group rules**: "work test-first" and "check the `--format md` output" do not apply to a reviewer; the description says so. The branch rule holds (`p2/phase-review`); only the review file is committed, and only when the human asks.
7. **Closing the phase**: a separate `agent:meta` Task "Close P<N>" in the same Group (for P2: T-0029, an outline), depending on the review Task and on every fix Task added from its findings. It writes the phase file's Status line (done, reviewed on a date, with the deferrals and accepted choices), the "State:" line in `CLAUDE.md` and the map.
8. **T-0010**: the description names P2b, not P3, as the phase that waits for the review; T-0010 depends on every other Task of `p2` that existed before it; a fix Task added from its findings joins the `depends-on` of T-0029. Inputs: this ticket, the P2 phase file, the tickets by glob, the map, `architecture/README.md`, `CONTEXT.md` and PLAN-0001 by Handle. The single output is `architecture/roadmap/reviews/phase-2-review.md`.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/070-reviewing-a-phase.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.617150900Z r1 agent:author — imported
