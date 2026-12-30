# P6b review

Review of [P6b](../phase-6b-interaction-modes.md) by `agent:reviewer` in T-0148, as [Reviewing a phase](../../../roadmap/ticket/TICKET-0070-reviewing-a-phase.md) decides, with its amendment by [Closing P2](../../../roadmap/ticket/TICKET-0073-closing-p2.md). `mvn verify` was green: exit 0 on 2026-12-30 at `cf4c8b5` (main, merge of PR #276), 2300 tests, none failing, one skipped (`ProcessShellTest#cmdAndPowershellReadTheScriptAsItIsWritten`, for Windows only), in 200 s, in a fresh clone on the machine of the "Build times" in `tools/CLAUDE.md`. CI is green on the same commit ([run 52740884715](https://github.com/com-gft-tsbo-source/agent-tools/actions/runs/52740884715), on the push to `main`). End-to-end runs used fresh scratch Workspaces outside the repo and the launchers of that build. On the repo Workspace only read-only checks ran, besides the Agent Commands of this Task:
- `at-task lint`: 165 entries, 0 errors, 0 warnings.
- `at-roadmap lint`: 196 Documents, 0 issues.
- `at-doc lint`: 167 Documents, 0 issues.
- `at-template lint --dir prompts`: clean.
- `scripts/skills/check.sh`: "6 skills consistent with upstream v1.3.2".
- `grep TICKET-` over the contracts and `types/`: no hit.

The review covers every Task of Group `p6b`, T-0138 to T-0154. T-0138 to T-0149 are from [Detailing P6b](../../../roadmap/ticket/TICKET-0185-detailing-p6b.md); T-0150 to T-0154 were added during the phase. Ten tickets were resolved after the Detailing (0186 to 0195) and one was opened and left open (0196). Test names are `Class$Nested#method` under `tools/*/src/test/java/com/gft/tsbo/agenttools/` and, for `assembly/…`, `assembly/src/test/java/com/gft/tsbo/agenttools/assembly/`.

## Done when

| # | Item | Verdict | Evidence |
|---|------|---------|----------|
| 1 | `at-task workmode` sets and clears the mode on a Task and a Group; the views give the mode that applies and its source | met | `task/InteractionModeCliTest$Setting` (9), among them `#theTaskComesBeforeItsGroupAndTheGroupBeforeTheConfig`, `#exactlyOneModeOrClearAndTheCurrentRevision`; `$Views` (3): `#filtersFieldsAndTheMarkdownListReadTheModeThatApplies`, `#theGroupViewsShowTheModeOfTheGroup`. Scratch: `co-work` from `config` without any setting, then `supported` from `group`, then `co-work` from `task`, and back to the Group's after `--clear`. |
| 2 | A mode change triggers no Preflight and does not affect the Run in progress; an Agent without `--reason` is refused | met | `InteractionModeCliTest$Setting#itCausesNoNewPreflight`, `#anAgentGivesAReasonWhichTheHistoryKeeps`; `InteractionModeStepsCliTest$AModeThatChanges#duringARunReachesTheNextStepOnly`, `$TheModeOfARun` (5). Scratch: `run-mode` stayed `supported` after a change to `co-work` during the Run; the Agent without `--reason` got exit 5. |
| 3 | Without the human an Agent takes a Task from draft to `done`, with `approve` and a second Agent's report; in `co-work` both are refused; `review: none` stays `none` | met | `InteractionModeStepsCliTest$WithoutTheHuman` (7): `#anAgentTakesATaskFromDraftToDone`, `#agentPlusHumanNeedsTheAgentOnly`, `#reviewNoneStaysNone`, …; `$WithTheHuman#coWorkRefusesTheAgent`. Scratch: the whole way under `supported`, with a Review Report of `agent:reviewer`; the stored `review` stayed `human`. That the second Agent has a fresh context is a rule of the Prompts and `CLAUDE.md`, which `at-task` cannot check (0184 item 7). |
| 4 | `task-type` marks the special Tasks; `supported` keeps the human for three of them, a `roadmap` Task is always `co-work`, a Group's mode skips a Task that details another Group | met | `InteractionModeCliTest$SpecialTasks` (6), among them `#supportedKeepsTheHumanForTheTasksThatDetailReviewAndCloseAGroup`, `#aRoadmapTaskIsAlwaysCoWork`, `#theModeOfAGroupSkipsATaskThatDetailsAnotherGroup`; `InteractionModeStepsCliTest$WithTheHuman#supportedRefusesTheAgentOnTheSpecialTasksOfAGroup`, `#aRoadmapTaskRefusesTheAgentInEveryMode`. |
| 5 | Changes requested above the rework limit raise a Blocker in every mode | met | Without the human `InteractionModeStepsCliTest$WithoutTheHuman#changesAboveTheReworkLimitRaiseABlocker`; no test covers a human's review above the limit. Scratch, with `rework-limit: 0`: a report with `changes-requested` gave the Task `blocked` with a Blocker "Changes were requested 1 times; decide how to go on." and `next` exit 10, under `co-work` (the human's report), `supported` and `automatic` (the Agent's). |
| 6 | Every recorded decision shows its marks, on Tasks and Detail tickets; `at-roadmap show` marks the Agent's decision tickets | met | `task/DecisionMarkCliTest` (`#showListsThemOldestFirstAlsoAfterARedo`, `#progressCountsThemPerMark`, …), `roadmap/DecisionMarkCliTest$Session`, `$MarkRules`, `$DecidedBy#marksTheTicketInTheMapInShowAndInTheList`. Scratch: a Resolution with an unmarked item was refused, naming item 2; the Agent's ticket showed "(decided by the Agent)". `--session` is optional (0189 item 3), so a Detail ticket resolved without it shows no marks: finding 10. |
| 7 | `at-task next --group` stays within its Group with exits 0, 10, 11 and 14, and hands out approvals and reviews | met | `task/NextForAGroupCliTest$OneGroup` (13), `$AgentSteps` (10); `assembly/NextTest#anApprovalAndAReviewAnAgentDoesComeBeforeAReadyTaskWithTheirAction`. Scratch: exit 14 while its Task ran, then the same Task with `action: review`, then the next Ready Task. |
| 8 | `at-prompt-runner next` shows the next Group of the approved Plan before the frontier; the successor of ADR 0012 is approved | met | `assembly/NextTest#theNextGroupOfTheApprovedPlanComesAfterTheTasksAndBeforeTheFrontier`, `#aPlanThatCannotBeReadStopsUntilItIsSuperseded`, `#twoApprovedPlansStopWithAnEntryEachUntilOneSupersedesBoth`; `PlannedGroupsTest`, `NextUpTest`. ADR-0013 was approved by the human on 2026-12-29 and supersedes ADR-0012. Scratch, below: a draft Plan is ignored, the approved one gives the Group `a`, then `b`. |
| 9 | The Preflight and Task Prompts render for each mode and `task-type`, `review-task` for an `in-review` Task an Agent reviews; the skill `detailing` refuses a ticket or a Map | met | `template/InteractionPromptCliTest$ThePreflight` (5), `$TheExecuteRun` (5), `#noPromptOffersTheChoiceOfTheMode`, `$TheDecisions` (10); `ReviewPromptCliTest` (18 methods), whose `$TheCommandsItNames` follows the Prompt's commands to `done` and through rework. The refusal is text in `plugins/core/skills/detailing/SKILL.md` ("The subject"); read here, never tried with an Agent: finding 3. |
| 10 | `CLAUDE.md` has the five keywords, how a Group is run and the branch rule | met | `CLAUDE.md`: the table of the keywords, "Running a Group", "Creating a Group", "Git workflow". The commands it names were run in the scratch Workspaces; creating a Group as it says gave a Detail Task that `next` hands out. The keywords themselves have not been used yet: finding 3. |
| 11 | `mvn verify` is green; README, `CONTEXT.md` and the contracts match the commands and terms | met | Exit 0, above. README's rows `task`, `template`, `roadmap`, `prompt-runner` and `workspace` have P6b's commands, and `CONTEXT.md` has Interaction Mode, Decision Mark, Clarification, Special Task and Detailing. README's directory tree lags behind: finding 6. |
| 12 | Every decision a Preflight settles, and every one of an Execute Run without the human, is in `## Clarifications`; `refine` and `update` keep the section | met | `task/DecisionMarkCliTest#theEntryAndItsPointerAreWrittenInOneWrite`, `#theFlagsGoTogetherAndMustFit`, `$TheSection` (7), among them `#updateAndRefineKeepItAndADecisionLeavesThePreflightValid`; the Prompts: `InteractionPromptCliTest$TheDecisions`. Scratch: a decision under `detailing` without `--reason` got exit 2; the entry survived `refine`. In use since T-0150: entries in T-0146, T-0147, T-0151, T-0153 and T-0148. That every decision is recorded is a rule of the Prompts. |
| 13 | CI runs the full `mvn verify` on every PR and on `main`; `tools/CLAUDE.md` says when a Task needs the full build | met | `.github/workflows/verify.yml`; every PR and every merge since #269 has a green run, a red one was shown on the throwaway PR #270. `tools/CLAUDE.md`, "Build and run". The check is not required for a merge: finding 4. |
| 14 | The full build is measurably faster with as many tests as before; the times are in `tools/CLAUDE.md` | met | 622 s before T-0152, 539 s after it, 237 s after T-0153, 220 s now (median); 200 s in this review. No test was dropped: "Test results", below. |
| 15 | A Tool call and a test JVM load each contract once; an invalid one is still reported on every call | met | `common/…/ContractsTest#theSameTextIsLoadedOnceAndGivesTheSameContract`, `#anInvalidContractIsCheckedAndReportedOnEveryCall`, `#noPartOfALoadedContractCanBeModified`, `#severalThreadsLoadAtOnce`; `LocalCallsTest#contractsAreThoseOfAllToolsLoadedOnce`. `at-task lint` on this Workspace took 3.4 s, against 5.4 s before (0195). |
| 16 | `tools/CLAUDE.md` has the times of the settings measured again after 15 | met | "Build times": the first table, from T-0154. |

### Scratch Workspaces

The way of an ordinary Task without the human, in the Group `g` under `supported`, shortened:

```
$ at-task workmode g supported (agent, no --reason)  → exit 5: … an Agent sets it only on their keyword …
$ at-task workmode g supported --reason "Work on group g"
                                             → mode supported, source group
$ at-task start T-0002 (Preflight)           → run-mode supported
$ at-task log --decided-by agent --session detailing …  (no --reason) → exit 2; with it → C1
$ at-task refine T-0002 …                    → decisions 1
$ at-task finish T-0002                      → awaiting-approval
$ at-task approve T-0002 (agent; the Task set to co-work meanwhile)
                                             → exit 5: Only a human approves T-0002 …
$ at-task workmode T-0002 --clear; approve (agent)      → open
$ at-task start T-0002; next --group g       → exit 14, running T-0002
$ at-task finish T-0002; next --group g      → exit 0, T-0002, action review
$ at-template render --task T-0002           → "# Review of T-0002: One"
$ at-doc create, submit; at-task review submit (agent:reviewer)  → done
```

The next Group, in a second Workspace with a Plan of the Groups `a` and `b`:

```
$ at-prompt-runner next     (Plan in draft)  → exit 10: TICKET-0001 on the frontier
$ at-prompt-runner next     (Plan approved)  → exit 0: kind group, a, "the first Group of PLAN-0001 not yet in the Task List"
$ at-task group create; create --task-type group-detail … (as CLAUDE.md says)
$ at-prompt-runner next                      → exit 0: the Detail Task, stage preflight
$ at-task cancel T-0001; at-prompt-runner next           → exit 0: kind group, b
```

### Test results

From `target/surefire-reports/TEST-*.xml`, before (`0ec8eae`, from the [P6 review](phase-6-review.md)) and now (`cf4c8b5`):

| Module | Before | Now | Difference |
|--------|-------:|----:|-----------:|
| common | 649 | 682 | +33 |
| doc | 225 | 225 | 0 |
| facts | 55 | 55 | 0 |
| hello | 9 | 9 | 0 |
| migrate | 25 | 25 | 0 |
| prompt-runner | 128 | 139 | +11 |
| roadmap | 191 | 207 | +16 |
| task | 553 | 654 | +101 |
| template | 76 | 153 | +77 |
| wayfinder | 60 | 60 | 0 |
| workspace | 37 | 38 | +1 |
| assembly | 49 | 53 | +4 |
| **total** | **2057** | **2300** | **+243** |

A comparison of the names of the test methods of both commits shows none removed.

## Drift

| File | What it says | What the code or ticket says |
|------|--------------|------------------------------|
| `architecture/roadmap/phase-6b-interaction-modes.md` | Links 0183 to 0185, 0192, 0194 and 0195 | Not named: [TICKET-0186](../../../roadmap/ticket/TICKET-0186-detailing-what-interaction-shows.md), [TICKET-0187](../../../roadmap/ticket/TICKET-0187-consult-levels-without-the-human.md) (amends 0184 and 0080), [TICKET-0188](../../../roadmap/ticket/TICKET-0188-detailing-the-mode-of-a-run.md), [TICKET-0189](../../../roadmap/ticket/TICKET-0189-marks-checked-when-a-detail-ticket-is-re.md) (amends 0184), [TICKET-0190](../../../roadmap/ticket/TICKET-0190-detailing-which-reviews-an-agent-does.md), [TICKET-0191](../../../roadmap/ticket/TICKET-0191-a-transformation-plan-next-cannot-read.md) (amends 0184 and 0069), [TICKET-0193](../../../roadmap/ticket/TICKET-0193-clarifications-in-a-grilling-session.md) (amends 0106). |
| `docs/transformation-plan/PLAN-0004-…` | Groups up to `p13` without `p6b`; `p7` depends on `p6` | P6b lies between P6 and P7 (0183 item 13). |
| `architecture/roadmap/phase-7-orchestration-tools.md` | Nothing of a review Run; "The loop may take over working through a Group" | 0184 item 16: the loop needs a review Run for a Task without the human. T-0143's finish summary: `at-task ready` lists an Agent's approvals and reviews as waiting for the human, and what Parallel Mode does with them is open. |
| `architecture/roadmap/phase-9-prompts-and-running-agents.md:7`, `phase-10-coding-and-review.md:7` | `reviewer/review-document`, `reviewer/review-code`; `meta/detail-group` "derives one Group's Tasks with the human" | The built-in `review-task` exists, and the two may replace it (0184 item 14). A `group-detail` Task may run without the human, with rules in `prompts/_partials/group-task.md` that `meta/detail-group` has to keep. |
| `architecture/VISION.md:7`, `:38` | "with humans in the loop at every decisive step"; "a Detail Task has the Meta-Agent derive the Tasks with the human" | True under `co-work` and `supported`. Under `automatic` the Agent derives them; the principles do not mention the Interaction Modes. |
| `architecture/VISION.md:39` | "Each iteration asks `at-task next`" | `at-prompt-runner next` over both stores ([P7](../phase-7-orchestration-tools.md)). Older than P6b. |
| `architecture/README.md` (directory tree) | `core/`: "skills/<name>/ adapted from upstream"; no `.github/`, no `.mvn/` | `detailing` has no upstream (0185 item 5); `.github/workflows/verify.yml` (T-0151), `.mvn/maven.config` (T-0152). |
| `plugins/core/skills/setup-matt-pocock-skills/issue-tracker-agent-tools.md` | `ticket update` "changes the title and the question"; nothing on a hand-edited ticket with an expired Lease, nor on `reindex` after switching branches | `docs/agents/issue-tracker.md`, its installed copy, has all three (since T-0086 and T-0088, older than P6b). The skill's `ADAPTATIONS.md` says the two must agree. |

`CLAUDE.md` matches the Tools and the tickets; its State line, and VISION's P6b row ("detailed"), wait for T-0149 as for every phase. `tools/CLAUDE.md`, `architecture/CLAUDE.md`, `CONTEXT.md` and README's Tools table match. ADR-0013 matches the code and leaves the order to the tickets.

### The open tickets on the Map

Seventeen of the eighteen have a phase:
- P7: [TICKET-0157](../../../roadmap/ticket/TICKET-0157-non-ascii-arguments-through-launcher-cmd.md), [TICKET-0158](../../../roadmap/ticket/TICKET-0158-a-launcher-without-a-writable-tmpdir.md), [TICKET-0161](../../../roadmap/ticket/TICKET-0161-a-new-glob-match-created-by-a-task-s-own.md), [TICKET-0162](../../../roadmap/ticket/TICKET-0162-launcherargumentstest-under-a-non-utf-8.md), [TICKET-0175](../../../roadmap/ticket/TICKET-0175-do-research-and-errand-tickets-become-ta.md), [TICKET-0176](../../../roadmap/ticket/TICKET-0176-an-input-that-changes-during-its-task-s.md), [TICKET-0181](../../../roadmap/ticket/TICKET-0181-run-records-for-the-commands-of-sets-and.md).
- P8: [TICKET-0055](../../../roadmap/ticket/TICKET-0055-a-finding-executable.md), [TICKET-0159](../../../roadmap/ticket/TICKET-0159-instance-tasks-and-their-group-s-other-d.md).
- P8b: [TICKET-0177](../../../roadmap/ticket/TICKET-0177-the-relationship-graph-across-the-stores.md), [TICKET-0178](../../../roadmap/ticket/TICKET-0178-recording-what-a-change-changed.md), [TICKET-0179](../../../roadmap/ticket/TICKET-0179-calculating-what-a-change-may-reach.md), [TICKET-0180](../../../roadmap/ticket/TICKET-0180-the-impact-document.md).
- P9: [TICKET-0163](../../../roadmap/ticket/TICKET-0163-domain-terms-settled-in-a-preflight-or-d.md), [TICKET-0166](../../../roadmap/ticket/TICKET-0166-the-task-prompts-in-a-headless-run.md).
- P10: [TICKET-0056](../../../roadmap/ticket/TICKET-0056-specialised-executables-for-agents.md).
- P12: [TICKET-0105](../../../roadmap/ticket/TICKET-0105-contexts-in-the-doc-store.md).

No phase file names the last one (finding 5):

| Ticket | Proposed phase | Why |
|--------|----------------|-----|
| [0196](../../../roadmap/ticket/TICKET-0196-the-human-s-report-after-an-agent-s-appr.md) The human's report after an Agent's approval | P7 | It occurs under `review: agent+human` once an Agent has reviewed, which the review Run of P7's loop makes the normal case. |

### The Tasks of Group p6b

| Task | Title | Deliverable | Review |
|------|-------|-------------|--------|
| T-0138 | Detail P6b | planning | REVIEW-0135 |
| T-0139 | The Interaction Mode in `at-task` | 1 (0186) | REVIEW-0136 |
| T-0140 | Approval and review by Interaction Mode | 2 (0187, 0188) | REVIEW-0137 |
| T-0141 | Who decided: marks on Tasks | 3 | REVIEW-0138 |
| T-0142 | Who decided: marks on tickets | 4 (0189) | REVIEW-0139 |
| T-0143 | `at-task next` for one Group, and the Agent steps | 5 (0190) | REVIEW-0140 |
| T-0144 | The next Group in `at-prompt-runner next` | 6 (0191, ADR-0013) | REVIEW-0141 |
| T-0145 | The skill `detailing` and the Prompts by mode | 7 | REVIEW-0142 |
| T-0146 | The Prompt of the reviewing Agent | 8 | REVIEW-0147 |
| T-0147 | The keywords and the branch rule in `CLAUDE.md` | 9 | REVIEW-0148 |
| T-0150 | Clarifications in the Task file | 10 (0192, 0193) | REVIEW-0143 |
| T-0151 | The full build in CI | 11 (0194) | REVIEW-0144 |
| T-0152 | Speed up the Maven build | 12 (0194) | REVIEW-0145 |
| T-0153 | Load each contract once per JVM | 13 (0195) | REVIEW-0146 |
| T-0154 | Measure the build settings again | 14 (0195) | REVIEW-0149 |
| T-0148 | P6b review | review | |
| T-0149 | Close P6b | closing | |

## Findings

T-0149 promises only the phase file, this file, P7's phase file, VISION and `CLAUDE.md` as outputs. Its Preflight has to add the files of findings 6, 8 and 9 that the human assigns to it.

1. **The Transformation Plan has no Group `p6b`.** Source: Drift row 2; known for the closing. Proposed: **fix in P6b**, in T-0149: supersede PLAN-0004 with `p6b` between `p6` and `p7`, `p7` depending on it. Reason: 0183 item 13 decides it. The superseding and the approval are the human's.
   Decision: fix in P6b, done in T-0149 (PLAN-0004 superseded by PLAN-0005 with the Group `p6b`).
2. **P7's phase file lacks the review Run, and what Parallel Mode does with an Agent's steps.** Source: Drift row 3; the review Run is known for the closing. Proposed: **fix in P6b**, in T-0149: both as points under P7's "To add detail". Reason: 0184 item 16 decides the first. The second is stated only in T-0143's finish summary, which Detail P7 does not read.
   Decision: fix in P6b, done in T-0149 (P7's phase file).
3. **No Agent has worked without the human yet.** Source: Done when 9 and 10. The Tools and Prompts are tested, but `detailing`, its refusal of a ticket or a Map, the keywords and the loop over a Group were never used: the Group's rules exclude it for P6b. Proposed: **defer** to P7: its phase file says that the first ordinary Task of `p7` is worked with "Complete T-NNNN" before a Group keyword is used, and that the human then reads its Clarifications and its Review Report. Reason: P6b was placed before P7 for this use, and one Task shows a weak Prompt at little cost.
   Decision: defer to P7 (its phase file).
4. **CI is not required for a merge.** Source: Done when 13. T-0151 left it to the human; `main` has no branch protection and no ruleset. Proposed: **fix in P6b**: the human makes the check `verify` required in the repository settings, or accepts it as it is. Reason: the rules in `tools/CLAUDE.md` rely on a green `main`; they check the run on the commit, so a red `main` is noticed, but only afterwards.
   Decision: fix in P6b, done: the human made `verify` a required status check of the ruleset `to-main` on 2026-12-30.
5. **TICKET-0196 has no phase.** Source: the open tickets, above. Proposed: **fix in P6b**, in T-0149: name it in P7's phase file. Reason: [Closing P2](../../../roadmap/ticket/TICKET-0073-closing-p2.md) has every open ticket named by a later phase.
   Decision: fix in P6b, done in T-0149 (P7's phase file).
6. **README's directory tree lacks `detailing`, `.github/` and `.mvn/`.** Source: Drift row 7. Proposed: **fix in P6b**, in T-0149. Reason: three short lines, and the tree is README's map of the repository.
   Decision: fix in P6b, done in T-0149.
7. **The phase file does not name seven of the tickets resolved while building.** Source: Drift row 1. Proposed: **fix in P6b**, in T-0149. Reason: three of them amend 0184, so a reader of the phase file misses changed rules; the P6 review had the same finding.
   Decision: fix in P6b, done in T-0149.
8. **VISION, P9 and P10 do not know the Interaction Modes and `review-task`.** Source: Drift rows 4 to 6. Proposed: **fix in P6b**, in T-0149: VISION's steps 4 and 5 and one sentence on the modes; in P9 that `meta/detail-group` keeps the rules without the human, in P9 and P10 that the review templates may replace `review-task`. Reason: decided already, only the files are behind.
   Decision: fix in P6b, done in T-0149.
9. **The tracker doc of the setup skill is behind its installed copy.** Source: Drift row 8. Proposed: **fix in P6b**, in T-0149: bring the three points over, the link to this repository's ticket left out, record it in `ADAPTATIONS.md` and run `scripts/skills/refresh.sh`. Reason: another Workspace that runs the setup gets the old text. It is older than P6b, but T-0142 wrote down that both must agree.
   Decision: fix in P6b, done in T-0149.
10. **The Detail tickets of P6b carry no marks.** Source: Done when 6. [TICKET-0186](../../../roadmap/ticket/TICKET-0186-detailing-what-interaction-shows.md), [TICKET-0188](../../../roadmap/ticket/TICKET-0188-detailing-the-mode-of-a-run.md) and [TICKET-0190](../../../roadmap/ticket/TICKET-0190-detailing-which-reviews-an-agent-does.md) were resolved without `--session`. Proposed: **accept**. Reason: a resolved ticket is frozen, `--session` is optional (0189 item 3), and the Preflight Prompt has named it since T-0145.
    Decision: accept.
11. **Nothing P6b built has run on Windows.** Source: Done when 11 and 14. CI runs on Linux only (0194 item 4: "Windows may follow"), and T-0152 names Windows as not checked. New there are the parallel modules and test JVMs and the contracts shared in a JVM. Proposed: **fix in P6b**: the human runs `mvn verify` once on Windows before T-0149 writes the Status line; a failure becomes a fix Task. Reason: Windows is a supported platform, and the same run after P6 found 10 failures from three causes (T-0137).
    Decision: fix in P6b, done in T-0155: the human's `mvn verify` failed at `8971a7e` in one test of `prompt-runner`, which expected the Linux form of a command; after the fix (`ae73669`) it is green.
12. **Five Tasks were added during the phase, three of them for the build and not for the Interaction Modes.** Source: the Tasks, above (T-0151, T-0152 and T-0154; T-0153 speeds up the Tools too). Proposed: **accept**. Reason: each was settled with the human in a ticket and has its line in the phase file, and the build takes about a third of the time it took.
    Decision: accept.
