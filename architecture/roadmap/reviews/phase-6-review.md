# P6 review

Review of [P6](../phase-6-the-new-tools.md) by `agent:reviewer` in T-0134, as [Reviewing a phase](../../../roadmap/ticket/TICKET-0070-reviewing-a-phase.md) decides, with its amendment by [Closing P2](../../../roadmap/ticket/TICKET-0073-closing-p2.md). `mvn verify` was green: exit 0 on 2026-12-29 at `0ec8eae` (main, merge of PR #252), 2057 tests, none failing, none skipped, on Linux with OpenJDK 21.0.13.1 and Maven 3.9.16, modules built in parallel (`-T 3`), 9:28 min. End-to-end runs used fresh scratch Workspaces outside the repo and a copy of `dist/` built from `main`. On the repo Workspace only read-only checks ran, besides the Agent Commands of this Task:
- `at-task lint`: 145 entries, 0 errors, 0 warnings.
- `at-roadmap lint`: 180 Documents, 0 issues.
- `at-doc lint`: 146 Documents, 0 issues.
- `at-template lint --dir prompts`: clean.
- `scripts/skills/check.sh`: "6 skills consistent with upstream v1.3.2".
- `grep TICKET-` over the contracts and `types/`: no hit.

The review covers every Task of Group `p6`, T-0121 to T-0136, all from [Detailing P6](../../../roadmap/ticket/TICKET-0156-detailing-p6.md); no Task was added later. Eleven tickets were resolved while P6 was built (0160, 0164, 0165, 0167 to 0174) and thirteen opened and left open (0157 to 0159, 0161 to 0163, 0166, 0175 to 0180). Three pull requests changed the repository without a Task; they have a table of their own below. Test names are `Class$Nested#method` under `tools/*/src/test/java/com/gft/tsbo/agenttools/` and, for `assembly/…`, `assembly/src/test/java/com/gft/tsbo/agenttools/assembly/`.

## Done when

| # | Item | Verdict | Evidence |
|---|------|---------|----------|
| 1 | A non-ASCII argument reaches the Tools intact on Windows through the `dist/bin` launchers, shown by an end-to-end test through `at-task log` | partly | The test: `assembly/LauncherArgumentsTest#anArrowACheckMarkAndCjkTextComeBackIntactThroughAtTaskLog`, `#theExitCodeOfTheToolComesBackThroughTheLauncher`; the reading side: `common/…/LauncherTest#theArgumentsHandedOverInAFileAreReadAsUtf8EachEndedByANul`, `#bytesThatAreNotUtf8BecomeReplacementCharactersTheGuardRefuses`, `#aMissingArgumentsFileCannotBeRead`. **Windows**: this review ran on Linux. The evidence is what T-0121 recorded on 2026-12-14 in its History: the test green through Git Bash, `mvn verify` green. **Linux**: the test is green in this build; in the scratch Workspace `→ ✓ 漢字` came back intact through `at-task log`, also under `LC_ALL=C` and from inside a Command Task. Partly, because the `.cmd` launchers in `dist/bin` still turn these characters into `?` (T-0121's own test by hand, [TICKET-0157](../../../roadmap/ticket/TICKET-0157-non-ascii-arguments-through-launcher-cmd.md)): finding 1. No Windows run since: finding 2. |
| 2 | `work-on-task`, `preflight-task` and `dialogue/consult` render a Task's answered Blockers and the Decisions of its Dialogues in every later Prompt | met | `prompts/_partials/human-answers.md`, included by all three. `template/HumanAnswersPromptCliTest` (7): `#theAnsweredBlockersAreInEveryLaterPrompt`, `#theDecisionsOfADialogueComeAfterTheGroupBeforeTheInputs`, `#aDialogueResumedWithoutDecisionsIsNotShown`, `#aPreflightPromptShowsThemOnceBeforeItsFirstStep`, `#aConsultSessionShowsThemOnceAfterItsFirstStep`, `#aConsultedPreflightEmbedsTwoPromptsAndShowsThemOnce`, `#withoutAnswersThereIsNoSection`. |
| 3 | A Loop and its Instance Tasks take the Group's defaults, the Loop's own block merged over them field by field | met | `task/LoopDefaultsCliTest` (5): `#theInstanceTasksOfALoopTakeItsGroupsPreflightAndQualityCheck`, `#theLoopsOwnFieldsWinOverItsGroupsFieldByField`, `#aLoopTakesTheGroupsOtherDefaultsItAllows`, `#aLoopCreatedBeforeKeepsTheBlockItStores`, `#theHelpSaysSo`. Instance Tasks take the three blocks only, as TICKET-0147 item 2 says; whether they take the Group's other defaults (role, template, review, …) is open in [TICKET-0159](../../../roadmap/ticket/TICKET-0159-instance-tasks-and-their-group-s-other-d.md) (finding 11). |
| 4 | A Task's own Run writing an input Document through `at-doc --run` leaves its Preflight Pin valid; a mixed change makes it stale | met | `task/PreflightPinCliTest$OwnDocumentRuns` (7): `#aChangeByTheTasksRunDoesNotMakeItsPinStaleAndFinishMovesThePin`, `#aMixedChangeMakesItStale`, `#finishKeepsThePinOverAMixedChange`, `#aChangeWithoutARunMakesItStale`, `#aRevisionWithoutAHistoryLineMakesItStale`, `#aLifecycleChangeByAnotherRunIsNone`, `#aV1RecordStillComparesTheContentRevision`. The History lines of `at-doc`: `doc/HistoryCliTest`. The Run reaching the write without the Agent naming it: `assembly/RunTaskTest$Stages#aWriteOfTheAgentNamesItsRunWithoutBeingTold`. |
| 5 | `run --task` runs every Stage as its own Run with the `stub` adapter, writes a Run record as the extended schema says, enforces the timeout, releases on abnormal ends and records `consult`; the `claude` adapter builds the documented argv and parses its JSON, tested against recorded output | met | Through real launchers in `assembly/RunTaskTest`: `$Stages` (3: `#eachStageIsARunOfItsOwn` over Preflight, Execute and Quality check, `#aPreflightWhoseTaskChangedSinceIsHeldAgain`, `#aWriteOfTheAgentNamesItsRunWithoutBeingTold`), `$Outcomes` (`#aBlockerIsBlocked`, `#aConsultWaitsForTheHuman`, `#aMissingOutputFailsTheRunWhichAtTaskHasReleased`, `#anAgentThatJustStopsFails`, `#theTimeoutOfTheTaskEndsItAsFailed`, `#theUsageLimitAbortsWithItsOwnExitCode`, `#anAiCliThatCannotStartAbortsAndCostsNoAttempt`), `#aSignalToTheRunnerAbortsTheRunAndReleasesTheTask` (not on Windows). Units: `promptrunner/…/RunTaskTest`, `ExecuteRunTest$TheRecord`, `$TheHandle`, `$TheCostOfAResumedSession`, `RunEndingTest`, `RunnerConfigTest`, `JdkProcessLauncherTest` (killing the process tree). `ClaudeAdapterTest$CommandLine` and `$Output` read `success.json` and `invalid-model.json`, recorded by the human (T-0125's History, 2026-12-25). What was never recorded or run: finding 12. |
| 6 | Top-level Command Tasks run through the exec adapter with a Run record; Sets and Loops still run their commands through `at-task` | met | `assembly/RunCommandTest` (10), e.g. `#aCommandThatSucceedsFinishesItsTask`, `#aFailingCommandCostsAnAttempt`, `#anUnknownCommandFailsButAShellThatCannotStartAborts`, `#theTimeoutEndsTheCommandAndAllItStarted`, `#callableAndUpdateTasksAreRefusedWithoutARun`; `ExecAdapterTest`. In the scratch Workspace `at-prompt-runner run --task T-0006` gave outcome `finished`, the Task `done`, and `runs/RUN-0001-t-0006-execute.md` with `adapter: exec`, `stage: execute`, the command and `exit-code: 0`. A Set's command ran inside `at-task next` and left no Run record: finding 10. |
| 7 | `run --ticket` runs an agent-driven ticket headless and a human-driven one only with `--interactive`, each with a Run record | met | `assembly/RunTicketTest$Headless` (7: `#aResearchTicketIsResolvedByItsAgent`, `#anErrandOfAnAgentMayRuleItsTicketOut`, `#aReleaseOfTheAgentIsTheOutcomeItGave`, `#aTicketLeftClaimedFailsAndItsLeaseCoversTheRun`, `#theTimeoutFails`, `#theUsageLimitAbortsWithItsOwnExitCode`, `#readsAsATableInMarkdown`), `$Refused` (5, `#aHumanDrivenTicketWithoutInteractive` among them), `$Interactive` (2: `#aGrillingIsResolvedInItsSession`, `#aPrototypeLeftOpenGoesBackWithoutAnAttempt`). The schema's "exactly one of `task` and `ticket`": `ExecuteRunTest$TheRecord#takesExactlyOneOfTaskAndTicket`. Scratch: a `grilling` ticket without `--interactive` is refused, exit 5. The default templates `ticket/<kind>` come with P9, so until then only a ticket whose template exists runs (exit 3 otherwise): finding 13. |
| 8 | `at-prompt-runner next` follows One next across Tasks and tickets, with exits 0, 10, 14 and 11 | met | As [TICKET-0169](../../../roadmap/ticket/TICKET-0169-the-order-and-the-stops-of-at-prompt-run.md) amends 0117: only a ticket an open Blocker names comes before a ready Task. `assembly/NextTest` (8) against the real Tools: `#aBlockersResearchComesBeforeAReadyTaskAndWithoutOneTheBlockerStops`, `#aReadyTaskComesBeforeTheFrontierAndIsNotStarted`, `#anAwaitedTicketComesAfterTheReadyTasksItsOwnBlockersFirst`, `#aTicketAnInputMatchesGoesOutThoughItsTaskStillWaitsForAnother`, `#withTheTaskListEmptyTheFrontierThenTheMapThenDone`, `#aRunningTaskIsBusy`, `#withoutTasksAndMapsItIsDone`; the order case by case in `NextUpTest`. The phase file and ADR 0011 still give the old order: findings 3 and 7. |
| 9 | `at-workspace init` and `status` behave as Detailing P6 items 5 and 6 say, on a scratch directory | met | As [TICKET-0170](../../../roadmap/ticket/TICKET-0170-what-at-workspace-init-seeds.md) amends them (no Group for `creation`, no `target-adr` ticket for `documentation`). `workspace/InitCliTest$Seeds` (9), `$TheDirectory` (2), `$Refused` (8), `StatusCliTest` (11), `NioUndoTest`. Scratch, below: `init --kind migration` created BRIEF-0001, MAP-0001, TICKET-0001, TICKET-0002, G-0001 and T-0001; a second `init` exit 5, without `--kind` exit 2; `status` showed the counts, `next`, the Map, the draft Brief and the drift. |
| 10 | `at-source-inventory` offers only its tagged operations; all seven work on a fixture with Maven and npm units, an external Extractor's JSONL is validated against its declaration, and a Set is generated from `find --format jsonl` | met | `facts/ScanCliTest#allCommandsAreAtSourceInventorysAndAtFactsIsStillToCome`, `BuildUnitsCliTest` (`#mavenModulesParentsAndDependencies`, `#npmWorkspacesAndDependencies`, …), `IngestCliTest` (`#everyBrokenLineIsNamed`, `#theRulesOfTheKindsHoldWithTheLineOfTheInput`, …), `ScansCliTest` (status, summary, prune), `FindCliTest` (`#aSetGeneratedFromFindFeedsALoop`, `#kindsNeedsNoScanAndFindDoes`, …), `KindRegistryTest`, `JsonlScanStoreTest`. Scratch, below, with 3 Maven and 2 npm units through the real launchers; `dist/bin` has no `at-facts`. |
| 11 | `mvn verify` is green; README's Tools table, `CONTEXT.md` and the contracts match the commands and terms | partly | `mvn verify` exit 0. The contracts' help matches what the commands did. README's rows for `prompt-runner`, `task`, `template`, `doc` and `roadmap`, the term Run in `CONTEXT.md` and two fields of `types/run.schema.json` lag behind: Drift, findings 4, 5 and 10. |
| 12 | Impact handling (I1 to I7) is charted on MAP-0001 and placed among the phases | met | [P8b](../phase-8b-impact-tools.md) with TICKET-0177 to 0180 (I2, I4, I5), TICKET-0175 (I3) and TICKET-0176 (the Preflight race) in [P7](../phase-7-orchestration-tools.md), I6 as fog in [P9](../phase-9-prompts-and-running-agents.md), I7 as fog in P8b and [P11](../phase-11-orchestration-and-planning.md), its deferred optimizations out of scope; I1's nine decisions are spread over these tickets (the Map's History, 2026-12-29, Round 2 Q4). [VISION](../../VISION.md)'s phase table has P8b. The Transformation Plan does not yet: finding 9. |

### Scratch Workspace

A `migration` with a Maven reactor (root, `app`, `lib`) and an npm workspace (`web`, `ui`) under `legacy/`, shortened:

```
$ at-workspace init                          → exit 2: missing required flag '--kind'
$ at-workspace init --kind migration         → BRIEF-0001, MAP-0001, TICKET-0001, TICKET-0002, G-0001, T-0001
$ at-workspace init --kind migration         → exit 5: … is a Workspace already
$ at-source-inventory scan                   → files 6, directories 7, build-units 5, relations 25
$ at-source-inventory ingest --extractor sym --file bad.jsonl
                                             → exit 5: line 1: '1-9' is no line range in legacy/app/src/Main.java.
$ at-source-inventory ingest --extractor sym --file ok.jsonl
                                             → a new Scan with based-on, entities 1
$ at-source-inventory summary                → app depends on legacy/lib/pom.xml, legacy/pom.xml; web on …/ui/package.json
  (a line appended to Main.java)
$ at-source-inventory status                 → drift true, changed legacy/app/src/Main.java
$ at-workspace status                        → draft 1; next stopped waiting-for-human (empty); MAP-0001 open 2, frontier 1;
                                               BRIEF-0001 draft; facts drift true, changed 1
$ at-source-inventory prune --keep 1         → kept 1, removed 1
$ at-prompt-runner run --ticket TICKET-0001  → exit 5: a grilling ticket driven by a human; --interactive runs it …
$ at-prompt-runner run --ticket TICKET-0001 --interactive
                                             → exit 3: No template 'author/target-adr'
```

In a second Workspace a Set with the command `at-source-inventory find --kind build-unit --format jsonl` and a Loop over it gave five Instance Tasks after one `at-task next`.

### Test results

From `target/surefire-reports/TEST-*.xml`, before (`174740e`, the commit the [P5b review](phase-5b-review.md) took) and now (`0ec8eae`):

| Module | Before | Now | Difference |
|--------|-------:|----:|-----------:|
| common | 632 | 649 | +17 |
| doc | 204 | 225 | +21 |
| facts | — | 55 | +55 |
| hello | 9 | 9 | 0 |
| migrate | 25 | 25 | 0 |
| prompt-runner | 3 | 128 | +125 |
| roadmap | 188 | 191 | +3 |
| task | 536 | 553 | +17 |
| template | 69 | 76 | +7 |
| wayfinder | 60 | 60 | 0 |
| workspace | — | 37 | +37 |
| assembly | — | 49 | +49 |
| **total** | **1726** | **2057** | **+331** |

`common`, `doc`, `prompt-runner` and `roadmap` were run again at `174740e` on this machine; the other numbers before are the P5b review's, from Windows. For `common` and `doc` that review has 650 and 223, 18 and 19 more than the same commit gives here. No test method was removed since, and the cause was not found; test files on that machine that never reached the repository, or old reports in `target/`, are possible (finding 2).

## Drift

| File | What it says | What the code or ticket says |
|------|--------------|------------------------------|
| `architecture/roadmap/phase-6-the-new-tools.md:11` (One next) | "tickets that concern a not-done Task, then a ready Task, then the Map's frontier, then the Map" | TICKET-0169 item 2: a Blocker's ticket, a ready Task, the awaited or input tickets, the frontier, the Map. |
| `architecture/roadmap/phase-6-the-new-tools.md:13` (workspace), Done when 9 | An architecture Map "with its `target-adr` and `transformation-plan` tickets" and a Group `analysis`, without a condition; behaviour as 0156 items 5 and 6 | TICKET-0170: no Group for `creation`, no `target-adr` ticket for `documentation`, `--target-architecture`; TICKET-0171: the Brief's skeleton, the drift from T-0132. |
| `architecture/roadmap/phase-6-the-new-tools.md` | Names 0172 to 0174 of the tickets resolved while building | Not named: [0160](../../../roadmap/ticket/TICKET-0160-a-history-for-at-doc-s-documents.md), [0164](../../../roadmap/ticket/TICKET-0164-the-run-in-the-agent-s-environment.md), [0165](../../../roadmap/ticket/TICKET-0165-detailing-the-runs-of-at-prompt-runner.md), [0167](../../../roadmap/ticket/TICKET-0167-the-command-of-a-task-as-a-template.md), [0168](../../../roadmap/ticket/TICKET-0168-the-lease-of-a-ticket-run.md), [0169](../../../roadmap/ticket/TICKET-0169-the-order-and-the-stops-of-at-prompt-run.md), [0170](../../../roadmap/ticket/TICKET-0170-what-at-workspace-init-seeds.md), [0171](../../../roadmap/ticket/TICKET-0171-detailing-at-workspace.md). |
| `architecture/README.md:82` (`prompt-runner` row) | "Runs one Agent on a Task or a roadmap ticket, or a Command Task (or the Orchestrator loop) … Stub Owner of `run` in P2b, built in P6, the loop in P7" | No command is named: `run --task`, `run --ticket [--interactive]`, `next` with its exits, `resolve`; nor the adapters, the section `prompt-runner` of the configuration or `run-timeout`. |
| `architecture/README.md:74-79` (`task`, `template`, `doc`, `roadmap` rows) | Nothing of P6 | `task`: a Loop takes its Group's defaults (0147), `command` as a template (0167), `start --lease-minutes` (0165), Documents' own-Run changes and policy `v2` (0160), `waits-on` in `show`. `template`: the partial `human-answers` (0146). `doc`: a History on every write, `--run` (0141, 0160). `roadmap`: `claim --lease-minutes` (0168). All of them: `--run` falling back to `common.run` (0164). |
| `CONTEXT.md:313` (Run) | "One recorded execution of an Agent by the prompt-runner Tool." | A Command Task's Run has no Agent (0155 item 6, `types/run.schema.json`: "one recorded execution"). |
| `tools/CLAUDE.md:55` (`tools/task`) | `finish` writes the Preflight Validation Record "`{revision, policy: v1, run?}`"; further down the same paragraph says `PreflightPins.POLICY` is what it writes, with the rules of `v2` | `PreflightPins.POLICY` is `v2` (`PreflightPins.java:43`; TICKET-0160 item 5). |
| `docs/adr/ADR-0011-…` (The Decision, l. 47) | "the tickets that concern a not-done Task first …, then a ready Task …. Until it exists, the human walks that order by hand." | The order of TICKET-0169 item 2; `next` exists since T-0129. |
| `architecture/roadmap/phase-9-prompts-and-running-agents.md` | Lists "body skeletons for the `brief` and `transformation-plan` Document Types" | `types/brief.body.md` ships since T-0130 (TICKET-0171 item 1). Missing: that `at-workspace init` switches its Detail Task to `meta/detail-group` (TICKET-0170 item 4). |
| `docs/transformation-plan/PLAN-0003-…` | Groups up to `p13` without `p8b`; `p9` depends on `p8`, "on the Tools of P4 to P8" | P8b lies between P8 and P9 since T-0133. The Plan is superseded when a Group is added (its l. 145). |
| `types/run.schema.json` | `generator`, `output-hash` ("For a Set production"), `changed-files`, and "undeclared writes" as the example of `warnings` | Nothing writes them. [Outputs as a contract](../../../roadmap/ticket/TICKET-0041-outputs-as-a-contract.md) item 6 dropped the changed files and that warning. |
| `architecture/VISION.md` (Large inputs in small Tasks), [Sets and iteration](../../../roadmap/ticket/TICKET-0012-sets-and-iteration.md) items 5 and 6 | Every shell command is "made traceable through Run records"; a Set production has a Run record | A Set generator's command, exit code and output hash are in the Set's History, a Loop filter's command only in the Loop's definition; neither has a Run record. 0155 item 6 leaves both to `at-task` and does not mention the record. |

`CLAUDE.md` describes `at-prompt-runner next` with its exits as built. Its State line, and VISION's P6 row ("detailed"), wait for T-0135 as for every phase. `architecture/CLAUDE.md` and VISION's list of executables match.

### The open tickets on the Map

Nine of the sixteen have a phase:
- P7: [TICKET-0175](../../../roadmap/ticket/TICKET-0175-do-research-and-errand-tickets-become-ta.md), [TICKET-0176](../../../roadmap/ticket/TICKET-0176-an-input-that-changes-during-its-task-s.md).
- P8: [TICKET-0055](../../../roadmap/ticket/TICKET-0055-a-finding-executable.md).
- P8b: [TICKET-0177](../../../roadmap/ticket/TICKET-0177-the-relationship-graph-across-the-stores.md), [TICKET-0178](../../../roadmap/ticket/TICKET-0178-recording-what-a-change-changed.md), [TICKET-0179](../../../roadmap/ticket/TICKET-0179-calculating-what-a-change-may-reach.md), [TICKET-0180](../../../roadmap/ticket/TICKET-0180-the-impact-document.md).
- P10: [TICKET-0056](../../../roadmap/ticket/TICKET-0056-specialised-executables-for-agents.md).
- P12: [TICKET-0105](../../../roadmap/ticket/TICKET-0105-contexts-in-the-doc-store.md).

No phase file names the other seven (finding 11):

| Ticket | Proposed phase | Why |
|--------|----------------|-----|
| [0157](../../../roadmap/ticket/TICKET-0157-non-ascii-arguments-through-launcher-cmd.md) Non-ASCII arguments through launcher.cmd | P7 | The loop passes text to the Tools headless; the open half of Done when 1. |
| [0158](../../../roadmap/ticket/TICKET-0158-a-launcher-without-a-writable-tmpdir.md) A launcher without a writable TMPDIR | P7 | The same script as 0157; it breaks the human's hand-offs on Windows today. |
| [0161](../../../roadmap/ticket/TICKET-0161-a-new-glob-match-created-by-a-task-s-own.md) A new glob match created by a Task's own Run | P7 | Belongs with 0176, which refers to it: a needless Preflight costs a loop a Run. |
| [0162](../../../roadmap/ticket/TICKET-0162-launcherargumentstest-under-a-non-utf-8.md) LauncherArgumentsTest under a non-UTF-8 locale | P7 | With 0157 and 0158, one Task on the launchers. |
| [0159](../../../roadmap/ticket/TICKET-0159-instance-tasks-and-their-group-s-other-d.md) Instance Tasks and their Group's other defaults | P8 | P8 reworks the Task model of Loops. |
| [0163](../../../roadmap/ticket/TICKET-0163-domain-terms-settled-in-a-preflight-or-d.md) Domain terms settled in a Preflight or Dialogue | P9 | It changes the Preflight and Dialogue Prompts, which P9 reworks. |
| [0166](../../../roadmap/ticket/TICKET-0166-the-task-prompts-in-a-headless-run.md) The Task Prompts in a headless Run | P9 | Its question says so: before the first real Agent Runs. |

Earlier reviews gave P6 the tickets 0141, 0146, 0147, 0148 and 0154. All five are resolved, 0148 before the Detailing.

### The Tasks of Group p6

| Task | Title | Deliverable | Review |
|------|-------|-------------|--------|
| T-0121 | Non-ASCII arguments through the launcher | 1 (0154) | REVIEW-0119 |
| T-0122 | Answers of the human in the Task Prompts | 2 (0146) | REVIEW-0120 |
| T-0123 | A Loop and its Group's defaults | 3 (0147) | REVIEW-0121 |
| T-0124 | A Run on `at-doc` writes | 4 (0141, 0160) | REVIEW-0122 |
| T-0125 | prompt-runner core: adapters, config and the Run record | 5 (0155 items 1, 4, 5, 7) | REVIEW-0123 |
| T-0126 | `at-prompt-runner run --task` | 6 (0155 items 1 to 4, 0164, 0165) | REVIEW-0124 |
| T-0127 | The exec adapter for Command Tasks | 7 (0155 item 6, 0165, 0167) | REVIEW-0125 |
| T-0128 | `at-prompt-runner run --ticket` | 8 (0155 item 7, 0165, 0168) | REVIEW-0126 |
| T-0129 | `at-prompt-runner next` | 9 (0117, 0169) | REVIEW-0127 |
| T-0130 | `at-workspace init` and `status` | 10 (0170, 0171) | REVIEW-0128 |
| T-0131 | facts I: format, kind registry and `scan` | 11 (0018, 0155 items 8 and 9, 0172, 0173) | REVIEW-0129 |
| T-0132 | facts II: `ingest`, `status`, `summary`, `prune`, `find`, `kinds` | 12 (0171 item 2, 0172 item 7, 0174) | REVIEW-0130 |
| T-0133 | Chart Impact handling | 13 | REVIEW-0131 |
| T-0134 | P6 review | review | |
| T-0135 | Close P6 | closing | |
| T-0136 | Detail P7 | planning | |

### Changes merged without a Task

| PR | Change | Covered by |
|----|--------|------------|
| #243 | `doc/ItemCliTest` (155 lines) added: a global git exclude had kept it out of the repository | It is a test itself, green in this build. |
| #244 | `.gitignore` keeps `test/` although a global exclude ignores it | No test; without the line `git status` hides new test files. |
| #251 | `at-task` reads the History of a changed input Map through `at-roadmap show`; before, `next`, `start` and `finish` failed (exit 2) for a Task with a Map among its inputs. Changes `AtRoadmapTickets`, `port.Tickets` and `tools/CLAUDE.md` | `task/PreflightPinCliTest#aChangedInputMapMakesItStaleOnNextAndStart`, `#finishKeepsThePinOfAnInputMapChangedDuringTheRun`. |

## Findings

T-0135 promises only the phase file, this file, `CLAUDE.md` and VISION as outputs. Its Preflight has to add the files of findings 3 to 9, 11 and 12 that the human assigns to it.

1. **The `.cmd` launchers still lose non-ASCII arguments.** Source: Done when 1. The phase file asked to check `bin/launcher.cmd`; T-0121 did and opened TICKET-0157. Proposed: **defer** to P7, through TICKET-0157. Reason: `cmd.exe` cannot write the hand-over file, so this needs a decision, and the `sh` launchers are the way around it.
   Decision: defer to P7, through [TICKET-0157](../../../roadmap/ticket/TICKET-0157-non-ascii-arguments-through-launcher-cmd.md) (its phase file, "To add detail").
2. **Nothing P6 built after T-0121 has run on Windows.** Source: Done when 1. The Histories of T-0126 to T-0128 say "tested on Linux only", of the signal or of the whole Task. Platform-dependent parts: killing the process tree and the shutdown hook, the exec adapter's shells, the interactive session, file names and links in a Scan. `RunTaskTest#aSignalToTheRunnerAbortsTheRunAndReleasesTheTask` is disabled there, and on Windows the stub Agent calls the `.cmd` launchers, which finding 1 concerns. Proposed: **fix in P6**: the human runs `mvn verify` once on Windows before T-0135 writes the Status line; a failure becomes a fix Task. The run also shows whether that clone holds test files the repository lacks: compare the numbers of `common` and `doc` with the table above, and look at `git status --ignored`. Reason: Windows is a supported platform, and P7's loop builds on the runner.
   Decision: fix in P6, done in T-0137 (REVIEW-0133): the human's run on Windows at `47b9177` was red, 10 failures in 2057 tests from three causes, fixed there ([Which bash the Tools run on Windows](../../../roadmap/ticket/TICKET-0182-which-bash-the-tools-run-on-windows.md)); at `5c0a1da` it is green. `common` had 649 and `doc` 225 tests, as on Linux.
3. **The phase file lags behind the tickets resolved while building.** Source: Drift rows 1 to 3. Proposed: **fix in P6**, in T-0135: the order of `next`, the conditions of `init`, and the eight tickets it does not name. Reason: it is where a later reader looks for the decisions of P6.
   Decision: fix in P6, done in T-0135: the order of `next`, the conditions of `init` and the eight tickets are in the phase file.
4. **README's Tools table has little of P6 outside the two new Tools.** Source: Done when 11, Drift rows 4 and 5. Proposed: **fix in P6**, in T-0135: the commands, adapters and configuration of `prompt-runner`, and what `task`, `template`, `doc` and `roadmap` gained. Reason: Done when 11 names the table; `workspace` and `facts` show the form.
   Decision: fix in P6, done in T-0135: the rows `prompt-runner`, `task`, `template`, `doc` and `roadmap`, and a table of the section `prompt-runner` of the configuration.
5. **The term Run excludes a Command Task.** Source: Drift row 6. Proposed: **fix in P6**, in T-0135: "One recorded execution of an Agent, or of a Command Task's command, by the prompt-runner Tool." Reason: the schema, the contract and 0155 item 6 call it a Run.
   Decision: fix in P6, done in T-0135: the Run in `CONTEXT.md` reads as proposed.
6. **`tools/CLAUDE.md` names the policy `v1` as what `finish` writes.** Source: Drift row 7. Proposed: **fix in P6**, in T-0135. Reason: one word, and the paragraph contradicts itself.
   Decision: fix in P6, done in T-0135: `tools/CLAUDE.md` names `v2`.
7. **ADR 0011 gives the old order of `next`.** Source: Drift row 8. TICKET-0169 item 2 left it to the closing. Proposed: **fix in P6**, in T-0135: supersede ADR-0011 with the order of 0169, without "Until it exists". Reason: an approved ADR is changed only by superseding, which is a human command, so T-0135 asks for it by a Blocker. TICKET-0175 may supersede it again in P7; an ADR that contradicts the code should not wait for that.
   Decision: fix in P6, done in T-0135: ADR-0011 superseded by ADR-0012 with the order of TICKET-0169, for the human to approve.
8. **The P9 phase file still lists the Brief's skeleton and not the switch to `meta/detail-group`.** Source: Drift row 9; TICKET-0171 item 1 left it to T-0135. Proposed: **fix in P6**, in T-0135. Reason: decided already, only the file is behind.
   Decision: fix in P6, done in T-0135: the P9 phase file has the `brief` skeleton as shipped and the switch of `init`.
9. **PLAN-0003 has no Group `p8b`.** Source: Done when 12, Drift row 10. Proposed: **fix in P6**, in T-0135: supersede PLAN-0003 with `p8b` between `p8` and `p9`, `p9` depending on it, for the human to approve. Reason: the Plan's own rule, and Detail P7 (T-0136) follows T-0135.
   Decision: fix in P6, done in T-0135: PLAN-0003 superseded by PLAN-0004 with the Group `p8b` between `p8` and `p9`, for the human to approve.
10. **The commands of Sets and Loops have no Run record, and `types/run.schema.json` keeps fields nothing writes.** Source: Done when 6, Drift rows 11 and 12. Proposed: **defer** to P7: T-0135 opens a decision ticket asking whether a Set production and a Loop filter get a Run record, or whether the History is enough and 0012, VISION and the schema (`generator`, `output-hash`, `changed-files`, the example of `warnings`) are changed to say so. Reason: 0012 item 6 accepts the risk of unreviewed commands because each one is recorded in full. For a Set the History does that; for a Loop's filter nothing does. The loop of P7 runs these commands unattended.
    Decision: defer to P7, through [TICKET-0181](../../../roadmap/ticket/TICKET-0181-run-records-for-the-commands-of-sets-and.md), opened in T-0135 (P7's phase file, "To add detail").
11. **Seven open tickets have no phase.** Source: the table above. Proposed: **fix in P6**, in T-0135: name 0157, 0158, 0161 and 0162 in P7's phase file, 0159 in P8's, 0163 and 0166 in P9's. Reason: [Closing P2](../../../roadmap/ticket/TICKET-0073-closing-p2.md) has every open ticket named by a later phase, and Detail P7 follows next.
    Decision: fix in P6, done in T-0135: 0157, 0158, 0161 and 0162 named in P7's phase file, 0159 in P8's, 0163 and 0166 in P9's.
12. **What of the `claude` adapter only a real Run can show.** Source: Done when 5 and 7. The command line of an interactive session was never run against the CLI. The usage and credit limits are assumed to be the statuses 429 and 402; only a 404 is recorded (TICKET-0165 item 3). A headless `research` Agent is allowed only the `at-*` commands beyond its access level, so web access needs `adapters.claude.args`. Proposed: **defer** to P9, as a line under its "To add detail". Reason: P6 excludes real Agent Runs, and P9 allows the Tool changes they show to be needed.
    Decision: defer to P9 (its phase file, "To add detail").
13. **A new Workspace gives the human little to go on in `next`.** Source: Done when 7 and 9, the scratch Workspace. After `init`, `at-prompt-runner next` stops with exit 10 and an empty `waiting-for-human`, although the Brief waits for the human's approval. The seeded tickets name templates that come with P9, so `run --ticket` ends with exit 3. Proposed: **accept**. Reason: settled in T-0130's Preflight (Q5: `next` stays as it is, `at-workspace status` lists the unapproved Briefs), `init` prints the next steps, and 0156 item 6 says the templates come in P9.
    Decision: accept.
14. **Three pull requests were merged without a Task.** Source: the table above. Proposed: **accept**. Reason: two repair the repository only; #251 is a small fix found while finishing T-0133, with two tests, and without it `next` and `start` fail for T-0134 and T-0136 once the Map changes after their Preflight.
    Decision: accept.
