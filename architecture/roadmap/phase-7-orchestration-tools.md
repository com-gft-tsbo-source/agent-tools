# P7 — Orchestration Tools

**Goal**: the prompt-runner loops a Transformation headlessly over both stores and stops when the human is needed.

**Status**: done. Reviewed on 2026-12-31 ([P7 review](reviews/phase-7-review.md)) by an Agent in the Interaction Mode `automatic`; a second Agent approved the review in REVIEW-0166.
- **Settled by the human** (B1 of T-0167): finding 1, the first Task worked without them, whose Clarifications and Review Report they have read ("Read, nothing noticed."); finding 2, `mvn verify` on Windows before the closing.
- **Settled by the Agent**: findings 3 to 18. Fixed in T-0169: 4 to 8 (the steps the Stop Summary names, three failures of the loop, the loop's line at its approvals, tests for four rules, style). Fixed in T-0168: 9 to 12 (README, VISION, `CONTEXT.md`, this file). Deferred to [P9](phase-9-prompts-and-running-agents.md): 13 (`review-task` in a review Run) and 14 ([Stale-pin warnings on linked Review Reports](../../roadmap/ticket/TICKET-0207-stale-pin-warnings-on-linked-review-repo.md)). Accepted: eight tickets decided without the human, among them that `loop --group` stops at a ticket an Agent could work (3); two edge cases of the inputs recorded at `start`, both failing safely (15); records that are hard to read, of a Loop's filter command and of two events in `md` and `text` (16); three slips in how Tasks were worked (17); a build slower than "Build times" in `tools/CLAUDE.md` says (18).
- **Windows**: on 2026-12-31 the human ran the full `mvn verify` at `7eebc8f`: one error, `NioTextFilesTest#aSearchLeavesOutWhatIsDeletedMeanwhile`, everything else green. T-0170 fixed it, and the human ran `NioTextFilesTest` five times at `6f99eef`, all green. No full build ran on Windows at `6f99eef`.
- **Added** after [Detailing P7](../../roadmap/ticket/TICKET-0198-detailing-p7.md): the fix Tasks T-0169 (REVIEW-0167 to REVIEW-0169) and T-0170 (REVIEW-0170).

Formerly the Tool part of P5 (Orchestration), brought forward by [Tools first: renumbering the phases after P3](../../roadmap/ticket/TICKET-0138-tools-first-renumbering-the-phases-after.md); its judgement-call Prompts and the Orchestrator running for real are [P11](phase-11-orchestration-and-planning.md).

**Scope**: `at-prompt-runner loop` on top of `at-prompt-runner next` ([P6](phase-6-the-new-tools.md)): one step after another, its stops and limits, the review Run for a Task without the human, the stop event and the Stop Summary, one Group only, and Parallel Mode. Before it, the fixes a headless loop needs. Tested with the `stub` adapter; no real Agent runs before [P9](phase-9-prompts-and-running-agents.md).

**Detailed** in [Detailing P7](../../roadmap/ticket/TICKET-0198-detailing-p7.md) (the cut, the order, the Group's rules), with the decisions in [The loop of at-prompt-runner](../../roadmap/ticket/TICKET-0197-the-loop-of-at-prompt-runner.md). The open tickets the [P6](reviews/phase-6-review.md) and [P6b](reviews/phase-6b-review.md) reviews and the charting of Impact handling gave to P7 were decided in the same session:
- [The human's report after an Agent's approval](../../roadmap/ticket/TICKET-0196-the-human-s-report-after-an-agent-s-appr.md)
- [Non-ASCII arguments through launcher.cmd](../../roadmap/ticket/TICKET-0157-non-ascii-arguments-through-launcher-cmd.md), [A launcher without a writable TMPDIR](../../roadmap/ticket/TICKET-0158-a-launcher-without-a-writable-tmpdir.md) and [LauncherArgumentsTest under a non-UTF-8 locale](../../roadmap/ticket/TICKET-0162-launcherargumentstest-under-a-non-utf-8.md)
- [An input that changes during its Task's Preflight](../../roadmap/ticket/TICKET-0176-an-input-that-changes-during-its-task-s.md) and [A new glob match created by a Task's own Run](../../roadmap/ticket/TICKET-0161-a-new-glob-match-created-by-a-task-s-own.md)
- [Run records for the commands of Sets and Loops](../../roadmap/ticket/TICKET-0181-run-records-for-the-commands-of-sets-and.md)
- [Do research and errand tickets become Tasks?](../../roadmap/ticket/TICKET-0175-do-research-and-errand-tickets-become-ta.md) They do not, so nothing is built for it.

**Not in P7**: the diagnosis of a Blocker and a Stop Summary written by an Agent ([P11](phase-11-orchestration-and-planning.md)); creating a Group in the loop and the Prompts of a headless Run ([P9](phase-9-prompts-and-running-agents.md)); the Group keywords of `CLAUDE.md`, which stay in the session; Impacts, placed in [P8b](phase-8b-impact-tools.md).

**First use without the human**: the first ordinary Task, T-0156, is worked with "Complete T-0156" before a Group keyword is used, and the human then reads its Clarifications and its Review Report ([P6b review](reviews/phase-6b-review.md) finding 3).

## Deliverables

Group `p7` (G-0010), each Task depending on the one before; its first Task is Detail P7 (T-0136), its last are the review (T-0167) and the closing (T-0168). Numbers without a prefix are tickets; 0197 is [The loop of at-prompt-runner](../../roadmap/ticket/TICKET-0197-the-loop-of-at-prompt-runner.md).

1. **The human's report after an Agent's approval** (T-0156, 0196): a linked Review Report no longer counts as open.
2. **The launchers** (T-0157, 0157, 0158, 0162): `launcher.cmd` through Git Bash, the fallbacks of `launcher.sh`, the test independent of the locale.
3. **Inputs recorded at `start`** (T-0158, 0176, 0161): what a Preflight pins, what an Execute Run reports, new matches of a Task's own Runs.
4. **Commands of Sets and Loops in the History** (T-0159, 0181): the Loop's filter command, the Run schema without unused fields.
5. **The claim of a review in `at-task`** (T-0160, 0197 items 3 and 13): Run and Lease on an `in-review` Task, attempts, release.
6. **The review Run** (T-0161, 0197 item 3): `run --task` on an `in-review` Task, the stage `review` in the Run record.
7. **`at-prompt-runner loop`** (T-0162, 0197 items 1, 2, 4 and 6): the steps, the stops, the events.
8. **Limits and one Group** (T-0163, 0197 items 5 and 8): `max-runs`, `max-duration`, `max-cost-usd`, `--group`.
9. **The Stop Summary** (T-0164, 0197 item 7): `runs/stop-summary.md` from a built-in template.
10. **Approvals and reviews in `at-task ready`** (T-0165, 0197 items 11 and 13): `action`, `--group`, Tasks without outputs.
11. **Parallel Mode** (T-0166, 0197 items 9, 10, 12 and 13): `loop --parallel <n>`.
12. **The findings of the review** (T-0169, findings 4 to 8) and **the file search beside a delete on Windows** (T-0170), both added after the review.

**Settled while building**, by Agents in the Preflights of the Tasks: [TICKET-0199](../../roadmap/ticket/TICKET-0199-inputs-a-preflight-adds-creates-or-loses.md) (what a Preflight pins for an input it adds, creates or loses) amends 0176 and 0161; [TICKET-0201](../../roadmap/ticket/TICKET-0201-the-loop-s-bound-on-repeated-steps.md) (the loop's bound on repeated steps) and [TICKET-0203](../../roadmap/ticket/TICKET-0203-tickets-in-a-loop-over-one-group.md) (tickets in a loop over one Group) amend 0197; [TICKET-0200](../../roadmap/ticket/TICKET-0200-detailing-the-claim-of-a-review.md) (the claim of a review), [TICKET-0202](../../roadmap/ticket/TICKET-0202-detailing-the-events-of-the-loop.md) (the events), [TICKET-0204](../../roadmap/ticket/TICKET-0204-detailing-the-limits-of-the-loop.md) (the limits), [TICKET-0205](../../roadmap/ticket/TICKET-0205-detailing-the-stop-event-for-the-stop-su.md) (the stop event for the Stop Summary) and [TICKET-0206](../../roadmap/ticket/TICKET-0206-detailing-the-set-at-task-ready-returns.md) (what `at-task ready` returns) detail it.

**For the user of the Tools**, since T-0170 (C1 and C2 there, [REVIEW-0170](../../docs/review-report/REVIEW-0170-review-of-t-0170.md) finding 1): a file search that is refused access looks again for about 4.5 s and then fails with access denied.
- Two rare cases were passed over silently before and fail now: a root of the search that cannot be reached, and a file that matches the glob but may not be looked at, such as a link to a forbidden target. A directory that cannot be read failed the search before too, at once.
- It concerns the input globs of Tasks, the check of `at-workspace init` for used directories and `at-template lint`. `at-task next` looks at the inputs of several Tasks and then fails as a whole, not only for the Task whose input it is.
- The remedy is to give access to the path the error names. For a file it is also enough that the glob no longer matches it; a directory that cannot be read fails every search that passes it.

## Done when

1. After an Agent's approval under `review: agent+human`, the human's `at-review create` works at once; a second report beside an unlinked one is still refused.
2. The sh launcher works without a writable `TMPDIR` and `/tmp`, and names the fix when no directory is left; `LauncherArgumentsTest` passes under `LC_ALL=C`; `launcher.cmd` hands over to the sh launcher where Git Bash is found.
3. An input changed by somebody else during a Preflight leads to a new Preflight, one changed during an Execute Run is named in the History; the changes and new matches of the Task's own Runs do neither.
4. A Loop's History has its filter command with the items kept and skipped; the Run schema has no field that nothing writes for Sets, and VISION says what makes a command traceable.
5. Two Runs never review the same Task; a review Run without a verdict counts an attempt and becomes a Blocker above the limit.
6. `run --task` holds a review Run of an `in-review` Task an Agent may review, with a Run record of the stage `review`, and refuses one that is the human's.
7. `at-prompt-runner loop` does one step for each kind of item, goes on after a failed Run and stops with exit 10, 11, 13 and 130 as decided; no input makes it repeat a step forever without counting an attempt.
8. Each limit stops the loop between two Runs with exit 12 or 13; `loop --group` starts nothing outside its Group.
9. Every stop leaves a Stop Summary that says what is done, what is blocked and why, and what the human has to do, with commands that exist.
10. `at-task ready` hands out an Agent's approvals and reviews before the Ready Tasks and takes `--group`.
11. `loop --parallel <n>` never holds more than `n` Runs, runs a ticket and an Execute Run without declared outputs alone, lets active Runs finish on a stop, and is refused for an Agent.
12. With the `stub` adapter the loop works a scratch Workspace from Preflight through review to exit 11, alone and with `--parallel 2`.
13. A Task was worked with "Complete T-NNNN", and the human has read its Clarifications and its Review Report.
14. The human has checked the launchers on Windows.
15. `mvn verify` is green; README, `CONTEXT.md` and the contracts match the commands and terms.

Reviewed as [Reviewing a phase](../../roadmap/ticket/TICKET-0070-reviewing-a-phase.md) decides: a reviewer Task checks these items into `reviews/phase-7-review.md`, the human decides each finding, and a closing Task records the outcome here.
