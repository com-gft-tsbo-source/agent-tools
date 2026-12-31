# P7 review

Review of [P7](../phase-7-orchestration-tools.md) by `agent:reviewer` in T-0167, as [Reviewing a phase](../../../roadmap/ticket/TICKET-0070-reviewing-a-phase.md) decides, with its amendment by [Closing P2](../../../roadmap/ticket/TICKET-0073-closing-p2.md). The Group runs in the Interaction Mode `automatic`: the reviewer settled the outcomes it may settle, marked "decided by the Agent". The human answered findings 1 and 2 on 2026-12-31 (B1 of T-0167). The verdicts and the evidence are those of the review, at `f1a392f`; what came later, the fixes and the human's build on Windows, is under [After the review](#after-the-review).

`mvn verify` was green: exit 0 on 2026-12-31 at `f1a392f` (branch `p7/group`), 2561 tests, none failing, one skipped (`ProcessShellTest#cmdAndPowershellReadTheScriptAsItIsWritten`, for Windows only), in 348 s, in a fresh clone. CI was green on `main` at `ac29ac5` ([run 52856311162](https://github.com/com-gft-tsbo-source/agent-tools/actions/runs/52856311162)), which has T-0156 and T-0157; it has not run on T-0158 to T-0166, whose branch is pushed at `f1a392f` but has no PR yet, and runs with the Group's PR. End-to-end runs used fresh scratch Workspaces outside the repo, the launchers of that build and the `stub` adapter. On the repo Workspace only read-only checks ran, besides this Task's own Agent Commands and the creation of TICKET-0207:
- `at-task lint`: 179 entries, 0 errors, 0 warnings.
- `at-roadmap lint`: 206 Documents, 0 issues.
- `at-doc lint`: 184 Documents, 0 errors, 11 `stale-pin` warnings (finding 14).
- `at-template lint --dir prompts`: clean.
- `scripts/skills/check.sh`: "6 skills consistent with upstream v1.3.2".
- `grep TICKET-` over the contracts and `types/`: no hit.

The review covers every Task of Group `p7` from T-0156 on, and T-0136 (Detail P7). Test names are `Class$Nested#method` under `tools/*/src/test/java/com/gft/tsbo/agenttools/` and, for `assembly/…`, `assembly/src/test/java/com/gft/tsbo/agenttools/assembly/`.

## Done when

| # | Item | Verdict | Evidence |
|---|------|---------|----------|
| 1 | After an Agent's approval under `review: agent+human` the human's `at-review create` works at once; a second report beside an unlinked one is refused | met | `task/ReviewExecutableCliTest#theHumansOwnReportWorksAtOnceAfterTheAgentsApproval`, `#reviewListNamesTheLinkedReportsOnly`. Scratch: beside the unlinked report `create` got exit 4; after `at-task review submit` it gave REVIEW-0002, whose `submit` made the Task `done`. |
| 2 | The sh launcher works without a writable `TMPDIR` and `/tmp` and names the fix; `LauncherArgumentsTest` passes under `LC_ALL=C`; `launcher.cmd` hands over to the sh launcher | met | `assembly/LauncherArgumentsTest#withoutAWritableTmpdirTheFileGoesToTempThenHomeThenTheInstallation`, `#withoutAnyWritableDirectoryTheLauncherRefusesAndNamesTheFix`. Scratch: with `TMPDIR=/gone` a title "→ ✓ 漢字" came back intact; with `HOME` and the installation unwritable too, exit 1 and "set TMPDIR to a writable directory". `LauncherArgumentsTest` run alone under `LC_ALL=C`: green; CI builds under it. `launcher.cmd`: item 14. |
| 3 | An input changed by somebody else during a Preflight leads to a new Preflight, during an Execute Run it is named in the History; the Task's own changes do neither | met | `task/InputsAtStartCliTest$APreflight` (9), `$ARefine` (4), `$AnExecuteRun` (9). Scratch: a ticket resolved during the Preflight gave "preconditions changed since the Preflight: new match TICKET-0002" and a new Preflight; one during the Execute Run gave "inputs changed since the start: new match TICKET-0003". |
| 4 | A Loop's History has its filter command with the items kept and skipped; no unused field in the Run schema; VISION says what makes a command traceable | met | `task/SetsAndLoopsCliTest#aLoopsHistoryHasItsFilterCommandAndTheItemsKeptAndSkipped`, `#aSetsHistoryHasItsCommandExitCodeAndOutputHash`. `types/run.schema.json` has lost `generator`, `output-hash` and `changed-files`; VISION, "Large inputs in small Tasks". |
| 5 | Two Runs never review the same Task; a review Run without a verdict counts an attempt and becomes a Blocker | met | `task/ReviewClaimCliTest$TheClaim#aSecondOneIsAConflictNamingTheHolder`, `$ItsEnd#failedRunsAboveTheLimitRaiseABlocker`; `assembly/RunReviewTest#anEndWithoutAVerdictCountsUpToTheBlocker`. Scratch: three review Runs without a verdict failed, then the Blocker, exit 10, the Task still `in-review`. |
| 6 | `run --task` holds a review Run with a record of the stage `review`, and refuses the human's | met | `RunReviewTest` (11), among them `#anApprovalMakesTheTaskDone`, `#theHumansReviewIsRefused`. Scratch: the records of three Tasks have `stage: review` three times; the human's review got exit 5, "its review is the human's". |
| 7 | `loop` does one step for each kind of item, goes on after a failed Run, stops with 10, 11, 13 and 130, and repeats nothing forever | met | `assembly/LoopTest` (39 cases), `promptrunner/usecase/RunLoopTest` (25). Scratch: a failing Task ran three times to its Blocker; a ticket never resolved stopped after three Runs (`repeated`, exit 10); the usage limit gave 13 at no attempt; SIGINT to the process group gave the exit code 130, `stopped` last, the Task back in `draft` at 0 attempts. |
| 8 | Each limit stops the loop between two Runs with 12 or 13; `loop --group` starts nothing outside its Group | met | `LoopTest#theNumberOfRunsIsLimited`, `#theTimeIsLimitedBetweenRuns`, `#theCostIsLimitedAndRunsWithoutOneAreCounted`, `#aFinishedGroupEndsTheLoopAndLeavesTheOthersAlone`. Scratch: `max-runs` 12, `max-cost-usd` and `max-duration` 13, each after the running Run; `--group a` ended with 11 and left Group `b` untouched. |
| 9 | Every stop leaves a Stop Summary with what is done, what is blocked and why, and what the human has to do, with commands that exist | partly | `assembly/StopSummaryTest` (28), whose `#everyCommandExistsAndTheLayoutHolds` checks each command against the contracts; `LoopTest#theSecondStopReplacesTheSummaryOfTheFirst`, `#anErrorThatEndsTheLoopIsSummedUpToo`. Scratch: a Blocker resolved with the printed command, then the printed loop command, exit 11. But after `loop --group` the command that "shows the step" can show another one (finding 4), and an unexpected failure of `next` leaves no summary (finding 5). |
| 10 | `at-task ready` hands out an Agent's approvals and reviews before the Ready Tasks and takes `--group` | met | `task/ReadyCliTest$AgentSteps` (8), `$WithoutOutputs` (6), `$OneGroup` (7). |
| 11 | `loop --parallel <n>` never holds more than `n` Runs, runs a ticket and an Execute Run without outputs alone, lets active Runs finish, and is refused for an Agent | met | `promptrunner/usecase/ParallelLoopTest` (18), among them `#runsAsManyAtOnceAsGrantedAndNeverMore`; `assembly/LoopParallelTest`: `#whatConflictsWaitsAndWhatHasNoOutputsAndATicketRunAlone`, `#aBlockerLetsTheOtherRunFinishAndStartsNothing`, `#anAgentCannotGrantIt`. Scratch, below: two at a time, a Task with the same output waited; exit 5 for `agent:coder`. |
| 12 | With the `stub` the loop works a scratch Workspace from Preflight through review to exit 11, alone and with `--parallel 2` | met | `LoopTest#worksATaskWithoutTheHumanFromItsPreflightToItsReview`, `LoopParallelTest#worksThreeTasksFromTheirPreflightToTheirReviewTwoAtATime`. Scratch, below. |
| 13 | A Task was worked with "Complete T-NNNN", and the human has read its Clarifications and its Review Report | met | T-0156 was worked under "Complete T-0156" (its History, `workmode … automatic: Complete T-0156`) and approved by a second Agent in REVIEW-0154. The human's answer of 2026-12-31 to B1 of T-0167, asked whether they had read C1 to C5 and the report and what they noticed: "Read, nothing noticed." |
| 14 | The human has checked the launchers on Windows | met | The human's report of 2026-12-30, on `main` after PR #282, in the History of T-0167: every step worked, `launcher.cmd` through Git Bash (non-ASCII text, a wildcard, `--body @file`, the exit code), the sh launcher with an unwritable `TMPDIR`, `launcher.cmd` without Git Bash; `--body @file` through `bash` from PowerShell fails, as `CLAUDE.md` warns. `bin/`, `Launcher` and `WindowsArguments` have not changed since. |
| 15 | `mvn verify` is green; README, `CONTEXT.md` and the contracts match the commands and terms | partly | Exit 0, above. The contracts, `tools/CLAUDE.md` and the terms in `CONTEXT.md` (Review Run, Lease, Parallel Mode, Stop Summary) match. README lacks the limits of the loop in its configuration table and the Stop Summary (finding 9). |

### Scratch Workspaces

One after another, then in Parallel Mode, where T-0003 has the same output as T-0001 (events shortened):

```
$ at-prompt-runner loop                       → exit 11, 6 Runs
  T-0001 preflight, execute, review · T-0002 preflight, execute, review
$ at-prompt-runner loop --parallel 2          → exit 11, 9 Runs, three Tasks done
  start RUN-0001 T-0001 preflight · start RUN-0002 T-0002 preflight
  end RUN-0001 · start RUN-0003 T-0001 execute · end RUN-0002 · start RUN-0004 T-0002 execute
  end RUN-0003 · start RUN-0005 T-0001 review · end RUN-0004 · start RUN-0006 T-0002 review
  end RUN-0005 · start RUN-0007 T-0003 preflight · … T-0003 execute, review
$ AGENT_TOOLS_COMMON_AUTHOR=agent:coder at-prompt-runner loop --parallel 2
                                              → exit 5: Only a human grants Parallel Mode (--parallel).
```

Finding 4: a Group `a` with a Ready Task T-0001, a Group `b` whose T-0002 has a template that does not render:

```
$ at-prompt-runner loop --group b             → exit 10, refused: T-0002 execute was refused again: …
  Stop Summary: "The step cannot be started. Put right what refuses it; the command shows the step."
                at-prompt-runner next --format md
$ at-prompt-runner next                       → T-0001
```

### Test results

From `target/surefire-reports/TEST-*.xml`, before (`cf4c8b5`, from the [P6b review](phase-6b-review.md)) and now (`f1a392f`):

| Module | Before | Now | Difference |
|--------|-------:|----:|-----------:|
| common | 682 | 691 | +9 |
| doc | 225 | 230 | +5 |
| facts | 55 | 55 | 0 |
| hello | 9 | 9 | 0 |
| migrate | 25 | 25 | 0 |
| prompt-runner | 139 | 215 | +76 |
| roadmap | 207 | 207 | 0 |
| task | 654 | 727 | +73 |
| template | 153 | 153 | 0 |
| wayfinder | 60 | 60 | 0 |
| workspace | 38 | 38 | 0 |
| assembly | 53 | 151 | +98 |
| **total** | **2300** | **2561** | **+261** |

A comparison of the names of the test methods of both commits shows one removed: `NextForAGroupCliTest#readyStillListsThemAsWaiting`, whose rule 0197 item 11 reverses. What is left of it is in `ReadyCliTest$AgentSteps#theHumansStayWithTheHuman`.

## Decisions taken without the human

Agents resolved these eight tickets while building. Each was checked here against the tickets it fills or pins down: none contradicts an existing decision, an ADR or the Whitelist, and none reaches into a later phase. The human may change any of them with a ticket that amends it (finding 3).

| Ticket | From | What it decides | Worth a look |
|--------|------|-----------------|--------------|
| [TICKET-0199](../../../roadmap/ticket/TICKET-0199-inputs-a-preflight-adds-creates-or-loses.md) (decision; amends 0176, 0161) | T-0158 | What a Preflight pins for an input `refine` added, one that is gone, and a match an own Run created | An own match that somebody else changed afterwards does make the Pin stale. |
| [TICKET-0200](../../../roadmap/ticket/TICKET-0200-detailing-the-claim-of-a-review.md) (detail) | T-0160 | `at-task review claim`, its refusals and ends, the attempts of a review | A session without a Run may still submit a review and so end a Run's claim. |
| [TICKET-0201](../../../roadmap/ticket/TICKET-0201-the-loop-s-bound-on-repeated-steps.md) (decision; amends 0197) | T-0162 | The loop's own bound on steps nobody else counts | A ticket gets at most `attempts-limit` + 1 Runs per call. |
| [TICKET-0202](../../../roadmap/ticket/TICKET-0202-detailing-the-events-of-the-loop.md) (detail) | T-0162 | The fields of the events | |
| [TICKET-0203](../../../roadmap/ticket/TICKET-0203-tickets-in-a-loop-over-one-group.md) (decision; amends 0197) | T-0163 | `loop --group` starts no ticket | **The loop stops with exit 10 at a ticket an Agent could work**, since a ticket belongs to no Group. |
| [TICKET-0204](../../../roadmap/ticket/TICKET-0204-detailing-the-limits-of-the-loop.md) (detail) | T-0163 | When limits are checked and what they measure | The last Run may exceed the cost and the time. |
| [TICKET-0205](../../../roadmap/ticket/TICKET-0205-detailing-the-stop-event-for-the-stop-su.md) (detail) | T-0164 | The fields of the stop event for the Stop Summary | |
| [TICKET-0206](../../../roadmap/ticket/TICKET-0206-detailing-the-set-at-task-ready-returns.md) (detail) | T-0165 | What `at-task ready` returns together | A Task without declared outputs runs after all other ready work, whatever its Planned Order. |

The tickets the human decided in the Detailing (0157, 0158, 0161, 0162, 0176, 0181, 0196) are built as decided; [TICKET-0175](../../../roadmap/ticket/TICKET-0175-do-research-and-errand-tickets-become-ta.md) needs nothing built.

## Drift

| File | What it says | What the code or ticket says |
|------|--------------|------------------------------|
| `architecture/roadmap/phase-7-orchestration-tools.md` | Names 0197, 0198 and the tickets decided in the Detailing | Not named: TICKET-0199 to TICKET-0206, above; three of them amend a ticket it names. |
| `architecture/README.md`, configuration of `prompt-runner` | `adapter`, `timeout`, `adapters.<name>` | `loop` with `max-runs`, `max-duration`, `max-cost-usd` is missing (0197 item 5); the Tools table names `prompt-runner.loop` only in passing. |
| `architecture/README.md`, Tools table and directory tree | `loop` without the Stop Summary; `runs/`: "Run records" | Every stop writes `runs/stop-summary.md` from the template `stop-summary` (0197 item 7). |
| `architecture/VISION.md`, "Actors" and "How it runs" 5 and 6 | The Orchestrator, an Agent, "runs headless, looped by `at-prompt-runner`" and "writes a Stop Summary" | The Tool drives the loop and writes the Stop Summary without AI; the Orchestrator is called for judgement calls from P11 on (0197 items 1 and 7). |
| `CONTEXT.md`, Preflight Pin | "a vanished one always makes it stale; under the comparison rules `v2` a Document's change likewise" | "likewise" means the rule on own Runs, from which the inserted clause cut it off. |
| `prompts/review-task.md` | "This session is no Run of the Task" | Untrue in a review Run. [TICKET-0166](../../../roadmap/ticket/TICKET-0166-the-task-prompts-in-a-headless-run.md) decides how Prompts tell a headless Run from a session, and names only the Preflight Prompt and `work-on-task`. |

`tools/CLAUDE.md`, `architecture/CLAUDE.md`, `docs/agents/`, P8 to P13 and the rest of `CONTEXT.md` match. PLAN-0005 still has the right Groups. The State line of `CLAUDE.md` and VISION's P7 row ("detailed") wait for T-0168, as for every phase.

### The open tickets on the Map

All ten that were open before this review have a phase:
- P8: [TICKET-0055](../../../roadmap/ticket/TICKET-0055-a-finding-executable.md), [TICKET-0159](../../../roadmap/ticket/TICKET-0159-instance-tasks-and-their-group-s-other-d.md).
- P8b: [TICKET-0177](../../../roadmap/ticket/TICKET-0177-the-relationship-graph-across-the-stores.md), [TICKET-0178](../../../roadmap/ticket/TICKET-0178-recording-what-a-change-changed.md), [TICKET-0179](../../../roadmap/ticket/TICKET-0179-calculating-what-a-change-may-reach.md), [TICKET-0180](../../../roadmap/ticket/TICKET-0180-the-impact-document.md).
- P9: [TICKET-0163](../../../roadmap/ticket/TICKET-0163-domain-terms-settled-in-a-preflight-or-d.md), [TICKET-0166](../../../roadmap/ticket/TICKET-0166-the-task-prompts-in-a-headless-run.md).
- P10: [TICKET-0056](../../../roadmap/ticket/TICKET-0056-specialised-executables-for-agents.md).
- P12: [TICKET-0105](../../../roadmap/ticket/TICKET-0105-contexts-in-the-doc-store.md).

This review opened one more:

| Ticket | Proposed phase | Why |
|--------|----------------|-----|
| [0207](../../../roadmap/ticket/TICKET-0207-stale-pin-warnings-on-linked-review-repo.md) Stale-pin warnings on linked Review Reports | P9 | The first real Agent Runs multiply such reports; until then the warnings only disturb (finding 14). |

### The Tasks of Group p7

T-0136 and T-0157 were worked with the human, T-0156 without them ("Complete T-0156"), as T-0158 to T-0170 under "Complete group p7".

| Task | Title | Deliverable | Review |
|------|-------|-------------|--------|
| T-0136 | Detail P7 | planning (0197, 0198) | REVIEW-0153, human |
| T-0156 | The human's report after an Agent's approval | 1 | REVIEW-0154, Agent |
| T-0157 | The launchers | 2 | REVIEW-0155, human |
| T-0158 | Inputs recorded at `start` | 3 (0199) | REVIEW-0156, Agent |
| T-0159 | Commands of Sets and Loops in the History | 4 | REVIEW-0157, Agent |
| T-0160 | The claim of a review in `at-task` | 5 (0200) | REVIEW-0158, Agent |
| T-0161 | The review Run | 6 | REVIEW-0159, Agent |
| T-0162 | The loop of `at-prompt-runner` | 7 (0201, 0202) | REVIEW-0160, Agent |
| T-0163 | Limits and one Group in the loop | 8 (0203, 0204) | REVIEW-0161, Agent |
| T-0164 | The Stop Summary | 9 (0205) | REVIEW-0162 (changes requested), REVIEW-0163, Agent |
| T-0165 | Approvals and reviews in `at-task ready` | 10 (0206) | REVIEW-0164, Agent |
| T-0166 | Parallel Mode in the loop | 11 | REVIEW-0165, Agent |
| T-0167 | P7 review | review | REVIEW-0166, Agent |
| T-0168 | Close P7 | closing | |
| T-0169 | Fix the code findings of the P7 review | findings 4 to 8, added after the review | REVIEW-0167 and REVIEW-0168 (changes requested), REVIEW-0169, Agent |
| T-0170 | Fix the file search beside a delete on Windows | finding 2, added after the review | REVIEW-0170, Agent |

## Findings

The human settled findings 1 and 2, the Agent the others. The closing Task, T-0168, added to each "Decision:" line what was done.

### Settled by the human

1. **What the human saw in the first Task without them was not recorded.** Source: Done when 13. Proposed: **fix in P7**: the human says whether they have read the Clarifications C1 to C5 of T-0156 (`tasks/T-0156-the-human-s-report-after-an-agent-s-appr.md`) and its Review Report ([REVIEW-0154](../../../docs/review-report/REVIEW-0154-review-of-t-0156.md)), and what they noticed; T-0168 writes it into the phase file. Reason: the [P6b review](phase-6b-review.md) (finding 3) placed this look before the first use of a Group keyword, since one Task shows a weak Prompt at little cost, and only the human can say it. Nine Tasks have been worked that way since.
   Decision: fix in P7, the human's: "Read, nothing noticed." (B1 of T-0167, 2026-12-31). Done in T-0168 (the phase file's Status).
2. **What P7 built after the launchers has not run on Windows.** Source: Done when 14 and 15. The human's check covers T-0156 and T-0157; CI is Linux only. New since are the loop's threads, its Ctrl-C handling and most of the new tests (T-0158 to T-0166). Proposed: **fix in P7**: the human runs `mvn verify` once on Windows on `p7/group` before T-0168 writes the Status line; a failure becomes a fix Task. Reason: Windows is a supported platform, and the same run found 10 failures after P6 and one after P6b.
   Decision: fix in P7, the human's: "I will run mvn verify on Windows before P7 is closed." (B1 of T-0167, 2026-12-31). Done: the human ran it on 2026-12-31 at `7eebc8f`, with one error, which T-0170 fixed; then `NioTextFilesTest` five times at `6f99eef`, all green ([After the review](#after-the-review)).
   The reviewer's advice, not part of the answer: run it once the fixes of findings 4 to 8 are on the branch, since they change the same code.

### Settled by the Agent

3. **Eight tickets were decided without the human.** Source: "Decisions taken without the human". Proposed: **accept**. Reason: each stays within what the mode `automatic` lets an Agent decide. The one most likely to surprise is 0203: `loop --group` stops at a ticket an Agent could work.
   Decision: accept, decided by the Agent (C3).
4. **The Stop Summary can show the wrong step after `loop --group`.** Source: Done when 9; REVIEW-0163 finding 5, reproduced above. `HumanSteps` prints `at-prompt-runner next`, which has no `--group`, for the causes `repeated` and `refused`. Besides, at the usage limit in Parallel Mode only the first aborted Run gets a step (`HumanSteps.aborted`, REVIEW-0165 finding 3). Proposed: **fix in P7**: name the step's own Task or ticket in the command, and give each Run aborted for another reason its step. Reason: the text promises that the command shows the step.
   Decision: fix in P7, in a new Task, decided by the Agent (C4). Done in T-0169.
5. **Three failures leave the loop badly.** Source: Done when 9; REVIEW-0165 findings 1, 2 and 4, confirmed by reading the code. In `RunLoop`, an `Error` on the calling thread leaves active Agents running, and an unexpected exception of `next` in `blockers` loses the Runs, the totals and the Stop Summary; `ShutdownInterruption.guard` prints an internal error, "Shutdown in progress", when Ctrl-C comes before the loop has begun (older than P7). Proposed: **fix in P7**. Reason: rare, but a headless loop runs unattended, and each fix is a few lines.
   Decision: fix in P7, in the same Task, decided by the Agent (C5). Done in T-0169.
6. **An approval the loop gives looks like the human's.** Source: REVIEW-0160 finding 2. The History says `human:<name> … approve lifecycle — approved` when a human started the loop, without naming the loop. Proposed: **fix in P7**: the loop leaves a line in the History, as `at-task log` writes it, that it gave the approval. Reason: P6b's goal is that the human sees afterwards which decisions were theirs; the author stays as T-0162 C5 settled it.
   Decision: fix in P7, in the same Task, decided by the Agent (C6). Done in T-0169.
7. **Four rules have no test.** Source: REVIEW-0160 finding 3, REVIEW-0161 finding 3, REVIEW-0164 findings 1 and 5. The exit code 130 of the process after SIGINT (right when run by hand); `loop --group` with only claimed tickets left, exit 14 (0203 item 2); a Quality check of a Task without outputs beside other Runs (0206 item 3); the order of `ready` with `fields:`. Proposed: **fix in P7**. Reason: cheap beside findings 4 to 6, in the same classes.
   Decision: fix in P7, in the same Task, decided by the Agent (C7). Done in T-0169.
8. **Small points of style in the code.** Source: REVIEW-0154 findings 3 and 4, REVIEW-0156 finding 3, REVIEW-0160 finding 7. `TaskHistory.LINKED` repeats as a pattern the messages `Transitions.submitReview` writes, so that a reworded message would silently make linked reports count as open; overlong lines in `StopReason` and `FakeTaskModule` and in the contract of `at-task` (`finish`). Proposed: **fix in P7**. Reason: the first can break item 1 unnoticed.
   Decision: fix in P7, in the same Task, decided by the Agent (C8). Done in T-0169.
9. **README lacks the limits of the loop and the Stop Summary.** Source: Done when 15; Drift rows 2 and 3. Proposed: **fix in P7**, in T-0168. Reason: README's table is where the configuration of a Tool is looked up.
   Decision: fix in P7, decided by the Agent (C9). Done in T-0168.
10. **VISION gives the Orchestrator what the Tool does.** Source: Drift row 4. Proposed: **fix in P7**, in T-0168: the Tool loops and writes the Stop Summary, the Orchestrator makes the judgement calls from P11 on. Reason: decided already (0197 items 1 and 7), only the file is behind.
    Decision: fix in P7, decided by the Agent (C10). Done in T-0168, in VISION and in the entry Orchestrator of `CONTEXT.md` (REVIEW-0166 finding 4).
11. **"likewise" in `CONTEXT.md` points at the wrong rule.** Source: Drift row 5; REVIEW-0156 finding 4. Proposed: **fix in P7**, in T-0168. Reason: read as it stands, it says the opposite of the rule.
    Decision: fix in P7, decided by the Agent (C11). Done in T-0168.
12. **The phase file does not name the tickets resolved while building.** Source: Drift row 1. Proposed: **fix in P7**, in T-0168. Reason: three of them amend tickets it names; the P6b review had the same finding.
    Decision: fix in P7, decided by the Agent (C12). Done in T-0168.
13. **`review-task` says it is no Run, also in a review Run.** Source: Drift row 6; REVIEW-0159 finding 1. Proposed: **defer to P9**: T-0168 names `review-task` beside TICKET-0166 in P9's phase file and adds it to the ticket's question. Reason: the sentence leads to no wrong step, no real Agent runs before P9, and that ticket decides the wording for all three Prompts.
    Decision: defer to P9, decided by the Agent (C13). Named in its phase file and in the question of TICKET-0166.
14. **Every report of an Agent leaves a lasting `stale-pin` warning.** Source: `at-doc lint`, above; T-0156 C5. All 11 warnings are on the linked reports of the ten Tasks Agents reviewed in P7; the P6b review had none. Proposed: **defer to P9** with [TICKET-0207](../../../roadmap/ticket/TICKET-0207-stale-pin-warnings-on-linked-review-repo.md), opened here; T-0168 names it in P9's phase file. Reason: it fails nothing, and the answer touches the rules of Pins, which are not P7's.
    Decision: defer to P9, decided by the Agent (C14). Named in its phase file.
15. **Two edge cases of the inputs recorded at `start`.** Source: REVIEW-0156 findings 1 and 2. `at-migrate preflight-pins` refuses an open legacy Task whose own Run created a matching ticket; an input that vanished before `refine` removes it costs one more Preflight. Proposed: **accept**. Reason: both fail safely, no legacy Task is left in this Workspace, and `at-migrate` goes once no Workspace needs it.
    Decision: accept, decided by the Agent (C15).
16. **Two records are hard to read or to run again.** Source: REVIEW-0157 findings 1 and 2, REVIEW-0160 finding 1. A Loop's filter command is recorded as defined and on one line; `run-ended` and `stopped` print their data as one line of JSON in `md` and `text`. Proposed: **accept**. Reason: the Loop's definition has the command, the Stop Summary is the readable form, and the output of events belongs to every streaming Tool.
    Decision: accept, decided by the Agent (C16).
17. **Three slips in how the Tasks were worked.** Source: the Histories. In T-0162 the decisions were logged before the Preflight Run started, in T-0166 after it had finished; in T-0160 `refine` wrote the description of T-0158 from a leftover scratch file, found and put back in a second Preflight. Proposed: **accept**. Reason: every decision was recorded before the Execute Run it concerns, and no result depends on the order.
    Decision: accept, decided by the Agent (C17).
18. **The build takes longer than `tools/CLAUDE.md` says.** Source: 348 s here, beside other work on the machine, against 220 s in "Build times". Proposed: **accept**. Reason: the table names its date and its 2300 tests; the 261 new ones include 98 in `assembly`, which start processes. Measure again when the build is next tuned.
    Decision: accept, decided by the Agent (C18).

## After the review

Written by the closing Task, T-0168.

- **T-0169** fixed findings 4 to 8. REVIEW-0167 and REVIEW-0168 asked for changes, first in tests that could not pass on Windows and one that passed without its fix, then in the `stub` adapter, which could not start a command given as a path on Windows. REVIEW-0169 approved it. It also wrapped the overlong lines in the contract of `at-prompt-runner` (REVIEW-0166 finding 3).
- **The human's build on Windows** (finding 2): the full `mvn verify` at `7eebc8f`, the commit of T-0169, on 2026-12-31, with all modules tested. One error, `NioTextFilesTest#aSearchLeavesOutWhatIsDeletedMeanwhile` with an `AccessDeniedException`; everything else was green.
- **T-0170** fixed that error in the product: on Windows a directory whose delete is still pending refuses access, and the file search failed there. It now looks again and fails only when the refusal lasts. REVIEW-0170 approved it. What this changes for a user of the Tools (its finding 1) is in the [phase file](../phase-7-orchestration-tools.md), under "For the user of the Tools".
- **The human's second check on Windows**: `NioTextFilesTest` five times at `6f99eef`, the commit of T-0170, on 2026-12-31, all five green. No full build ran on Windows at `6f99eef`; between the two commits the code changed only in the file search, a sentence in the javadoc of its port and its tests.
- **On Linux** the full `mvn verify` of T-0170 was green: 2604 tests, none failing, one skipped (for Windows only).
- **Done when 9 and 15**, "partly" above: what was missing is done, the first in T-0169 (findings 4 and 5), the second in T-0168 (finding 9).
- **Finding 14** goes on growing until P9: `at-doc lint` shows 16 `stale-pin` warnings before the review of T-0168, all on reports of Agents.
