# P5b baseline

The implementation baseline of [P5b](../phase-5b-reference-native-preflight-pins.md), before its first change, by `agent:reviewer` in T-0113, as [Detailing P5b](../../../roadmap/ticket/TICKET-0151-detailing-p5b.md) item 2 decides. The [P5b review](phase-5b-review.md) cites it for 'Done when' item 8. It rechecks the baseline of the proposal [I0](../../impact-handling/I0-reference-and-preflight-pinning.md) (its sections "Baseline to verify" and "Recheck against `70cad40`"), records a pre-change test run and lists the Workspace the migration starts from.

**Commit**: `6d76d7a10db06414ad9c7352e12fc94fac0f381f` (`main`, merge of PR #222, T-0112 Detail P5b, 2026-12-09). Paths below are relative to the repo root; `tools/task/…/X.java` stands for `tools/task/src/main/java/com/gft/tsbo/agenttools/task/…`.

## I0's baseline against `6d76d7a`

Between `70cad40` and `6d76d7a` (PRs #220 to #222: the I0 proposal, charting P5b, detailing P5b) no file under `types/`, `tools/common`, `tools/task`, `tools/doc`, `tools/roadmap` or `tools/review` changed (`git diff --stat 70cad40 6d76d7a`). Only `CONTEXT.md` changed (row 13). Each point was checked in the code at `6d76d7a`, not just by the diff.

| # | Point | Holds? | At `6d76d7a` |
|---|-------|--------|--------------|
| 1 | `types/document.schema.json`: `refs` items `{id, rel, handle?, name?, revision?}` | holds | Unchanged since `2b0aab6` (2026-11-24). `revision` is "the Pin". There is no `pins` and no `via`. The ref item is an open object. `TypeRegistry.build` closes only a type's top level with `additionalProperties: false`, so an extra key on a ref passes validation today. |
| 2 | `Pins.java` stamps and checks the Pins of refs to a draft and of `reviews` refs; a target without `content-revision` takes a Pin only on `reviews` | holds | `tools/common/…/common/domain/document/Pins.java`, unchanged since `2a4de41` (2026-11-26). `FIELD = "revision"` is the only Pin field. `stamps(rel, status, contentRevision)`: a `reviews` ref to a target without a content revision, or any ref to a draft. `invalid(…)` refuses a Pin on a non-`reviews` ref to a target without a content revision (a Task, a ticket), so the Preflight's ticket and Task observations cannot sit on a ref today without relaxing it. |
| 3 | `DocumentStore`'s ref handling | holds (not in I0's list) | `tools/common/…/common/usecase/DocumentStore.java`. `normalisedRefs` (l. 874) splits `<Handle>@<n>`, resolves through `References`, checks Pins (`pinProblem`), stamps only a ref new to the Document (`previousRefs` as `<rel> <id>`) and writes `{id, rel, handle, …}` through `withHandle`, which keeps every other key of the ref (`putIfAbsent`). So a `pins` key on a ref survives a store write today, but no test covers that. `stalePins` (l. 933) and `lint` (l. 1107) compare only `revision`. Nothing checks for one ref per `(rel, id)`. `Written.refs` records the refs as a set of `<rel> <id>`. |
| 4 | `types/task.schema.json`: Tool field `preflight-pin: {revision, refs, matches}` | holds | Unchanged since `0c29f14` (2026-12-07, before `70cad40`). `refs` maps a Handle to an integer, `matches` is a list of Handles, all three are required, and `additionalProperties: false`. `x-rels` declares only `awaits` (targets `ticket`). There is no `input`, `detailed-by` or `preflight-validation`. The `preflight` block is separate. |
| 5 | `PreflightPins.java` pins the `id` inputs, the Documents and tickets the globs match, the awaited tickets and the Detail tickets naming the Task; plain files and Task matches are ignored | holds | `tools/task/…/usecase/PreflightPins.java`, unchanged since `0bf10c5` (2026-12-04). `pin` keeps an `id` input only when `at-doc` owns it, and a glob match only when `at-doc` or `at-roadmap` owns it. Then it adds awaited and Detail tickets with `putIfAbsent`. That gives one value per Handle: a target selected twice, e.g. awaited and matched, is stored once, with no record of which selection chose it. `matches` is the union of all globs, in glob order. |
| 6 | Comparison: `content-revision` for Documents, revision plus a `content` History line for tickets; stored values are revision watermarks | holds | `pin` stores the target's `revision`, not its content revision. `changed` compares a Document's `contentRevision` with it, and a ticket's `revision` plus a `content` line since the Pin written by none of the Task's own Runs (an unmarked line counts). A target with neither, outside `at-roadmap`, counts as changed when its revision passed the Pin. `stale` also reports a precondition line of the Task's own History (`taskChange`), new and vanished matches, a Detail ticket that is neither pinned nor matched, a vanished target, and `no Pin`. |
| 7 | `Preflight.java` | holds | `tools/task/…/domain/Preflight.java`, unchanged since `1e105fb` (2026-12-06). `PIN = "preflight-pin"`. `PRECONDITIONS` are `description, inputs, outputs, depends-on, awaits, vars`. `changesPrecondition` is true for a `content` line naming one of them or no field, and for every `refine` and `group update` line. `reopens` covers `open` without a pending Quality check, and `awaiting-approval`. |
| 8 | `ReadModel` | holds | `tools/task/…/usecase/ReadModel.java`, last changed in `ffae0a1` (T-0111, before `70cad40`). It reads the Pin in three places, which I0 leaves unnamed: `show` prints `preflight-pin` as stored (l. 194); `list` runs one `stale` check per open Task with a Preflight for `open/ready · preflight` (`shownState`, l. 353); `promptData` chooses the Preflight Prompt for an open Task whose Pin is stale (l. 690), read without writing. |
| 9 | `Transitions`: `next` and `start` send a stale or Pin-less open Task to `draft`, a pending Quality check is exempt; `finish` of a Preflight writes the Pin; own-Run ticket writes advance it | holds, one addition | `tools/task/…/usecase/Transitions.java`, unchanged since `bf18d15` (2026-12-08). `next` (l. 85) checks only the Task it hands out. `start` (l. 295) refuses with exit 4 and `stale`. Both skip a pending Quality check and move the Task with the operation `stale` (`backToPreflight`). `finishPreflight` (l. 619) computes the Pin before the write, at `t.revision() + 1`, and writes it with the status in one `change`. `PreflightPins.advanced` runs at the Execute `finish` (l. 378), **and also at both ends of `finishQualityCheck`** (l. 565, 575, 587). I0 names only the first. |
| 10 | `TaskModule`'s `StorePolicy` lists `preflight-pin` as a Tool field | holds (not in I0's list) | `tools/task/…/adapter/cli/TaskModule.java` l. 51. So `update` and `refine` refuse it (exit 2, contract l. 138), and a write that changes only it is no content write. The new `preflight-validation` and the Materialized References need the same treatment. |
| 11 | The task contract | holds | `tools/task/src/main/resources/openapi.yaml`, last changed in `ffae0a1`. Five passages name `preflight-pin`: `list`'s state column (l. 76–81), `update` (l. 135–140, "preflight-pin is at-task's (exit 2)"), `start` (l. 203–209), `finish` (l. 326–338, the shape `{revision, refs, matches}` and the own-Run advance) and `next` (l. 661–667, the change lines). |
| 12 | `PreflightPinCliTest`, `TicketWaitsCliTest` | holds | Unchanged since `920b9dd` (2026-12-06) and `4959ab8` (2026-12-04). Their methods are listed below. `aContentChangeOfAPinnedDetailTicketMakesItStaleAWithdrawnOneStaysPinned` fixes the behaviour that T-0091's record notes: a withdrawal writes its reason as a `content` line, makes the Pin stale once (`r2→r3`), and the withdrawn ticket stays pinned afterwards. That is the tested behaviour to keep. |
| 13 | `CONTEXT.md` | changed | Since `70cad40`, `a6b926c` (charting P5b) gave **Pin** its Pin Context, added **Pin Context**, **Materialized Reference** and **Preflight Validation Record**, and rewrote **Preflight Pin** to say that the Pin is written "as Pins of the Pin Context `preflight` on the Task's refs". The glossary describes the target model already. Until T-0115 it and the code differ on where the Preflight Pin is stored. That is expected, and no defect. |
| 14 | The tickets I0 names | holds, successors confirmed | [TICKET-0149](../../../roadmap/ticket/TICKET-0149-reference-native-preflight-pins.md) amends TICKET-0120, -0129, -0134 and -0137 (each one's "Amended by"). [TICKET-0150](../../../roadmap/ticket/TICKET-0150-the-legacy-preflight-pin-while-p5b-is-bu.md) amends 0149. TICKET-0134 and -0137 are also detailed by TICKET-0139. [TICKET-0141](../../../roadmap/ticket/TICKET-0141-a-run-on-at-doc-writes.md) (stays in P6) and [TICKET-0148](../../../roadmap/ticket/TICKET-0148-replacement-characters-from-another-clon.md) are still open. |

Other files that name `preflight-pin` and that 'Done when' item 8 may touch: `tools/CLAUDE.md` (T-0115 rewrites its lines), `architecture/README.md`, `architecture/VISION.md`, `architecture/roadmap/phase-3-preflight-and-waits.md`, `architecture/roadmap/phase-6-the-new-tools.md`, `MAP-0001` and, frozen, `reviews/phase-3-review.md` and the resolved tickets. This scan, like the others here, leaves out the untracked `.claude/` directory.

## Pre-change test run

- **Commit**: `6d76d7a`. The working tree differed from it only in `tasks/T-0113-p5b-baseline.md`, from this Task's own `at-task` writes, and in this file. No code had changed.
- **Command**, in the Bash tool as `CLAUDE.md` says: `mvn -q -f C:/Users/tsbo/Projects/agent-tools/pom.xml verify`.
- **JDK**: OpenJDK 21.0.13.1 2026-11-17 LTS (Microsoft build 21.0.13.1+2-LTS).
- **Maven**: Apache Maven 3.10.0 (`c43a36b8`). Windows 11, locale de_DE, platform encoding UTF-8.
- **Result**: exit 0, run from 2026-12-09T11:15:10+01:00 to 11:20:04. All 9 launchers were assembled into `dist/`. The Bash tool's trailing "claude-…-cwd: No such file or directory" is the known harmless message.
- **Tests**, summed from `tools/<module>/target/surefire-reports/TEST-*.xml`:

| Module | Suites | Tests | Failures | Errors | Skipped |
|--------|-------:|------:|---------:|-------:|--------:|
| common | 93 | 631 | 0 | 0 | 0 |
| doc | 53 | 218 | 0 | 0 | 0 |
| hello | 2 | 9 | 0 | 0 | 0 |
| prompt-runner | 1 | 3 | 0 | 0 | 0 |
| roadmap | 45 | 187 | 0 | 0 | 0 |
| task | 112 | 521 | 0 | 0 | 0 |
| template | 15 | 69 | 0 | 0 | 0 |
| wayfinder | 9 | 60 | 0 | 0 | 0 |
| **total** | **330** | **1698** | **0** | **0** | **0** |

For comparison, the [P5 review](phase-5-review.md) counted 1693 tests on 2026-12-08, before T-0109 and T-0111 were merged.

## The test methods to port

T-0115 ports these one by one ([Detailing P5b](../../../roadmap/ticket/TICKET-0151-detailing-p5b.md) item 4). File: `tools/task/src/test/java/com/gft/tsbo/agenttools/task/`.

**`PreflightPinCliTest`** (25):

- `$Writing` (4): `#finishWritesThePinWithTheDocumentsAndTicketsTheGlobsMatchButNoPlainFileOrTask`, `#anIdInputIsPinnedByItsHandle`, `#aRefinedTaskAwaitingApprovalHasItsPinAtTheRevisionOfFinish`, `#updateAndRefineRefuseThePin`
- `$Stale` (10): `#aPreconditionChangeOfTheTaskWhileItRanMakesItStaleOnNext`, `#aTitleOrLabelChangeAndALogDoNotMakeItStale`, `#submittingAndApprovingAnInputDocumentDoNotMakeItStaleANewMatchDoes`, `#aRevisedInputDocumentMakesItStale`, `#aLifecycleLineOfAPinnedTicketIsNoChangeAContentLineIs`, `#anUnmarkedHistoryLineOfATicketSinceThePinCountsAsContent`, `#aNewAndAVanishedGlobMatchMakeItStale`, `#anOpenTaskWithoutABlockOrAPinGoesToDraftOnNext`, `#startOnAStaleTaskSendsItToDraftAndIsRefusedWithExit4`, `#nextInMarkdownListsTheChanges`
- `$DetailTickets` (3): `#finishPinsTheDetailTicketsNamingTheTask`, `#aNewDetailTicketSendsAnOpenTaskToDraftOnNext`, `#aContentChangeOfAPinnedDetailTicketMakesItStaleAWithdrawnOneStaysPinned`
- `$OwnRuns` (4): `#aChangeByTheTasksRunDoesNotMakeItsPinStale`, `#theSameChangeWithoutTheRunDoes`, `#finishTakesTheRevisionTheRunWroteIntoThePin`, `#finishKeepsThePinnedRevisionOverAChangeOfAnotherRun`
- `$Updates` (4): `#anUpdateOfAPreconditionSendsAnOpenTaskToDraftAtOnce`, `#anUpdateOfAPreconditionSendsATaskAwaitingApprovalToDraft`, `#anUpdateLeavesADraftARunningTaskAndATaskWithoutAPreflightAsTheyAre`, `#aGroupUpdateSendsItsReRenderedOpenMembersWithAPreflightToDraft`

**`TicketWaitsCliTest`** (15). `$WithAPreflight` exercises the Pin; the rest exercise the waits, which P5b leaves unchanged:

- `$Concerning` (6): `#anAwaitedTicketHoldsBackItsTaskAndTheRestGoesOn`, `#aTicketAnInputGlobMatchesHoldsBackItsTaskWhileUnresolved`, `#aClaimedTicketStillHoldsItBack`, `#aWithdrawnOrRuledOutTicketHoldsItBackNoLonger`, `#aTicketAnOpenBlockerNamesIsAReasonOfStartAndShow`, `#awaitsMustNameATicket`
- `$TwoPhaseStop` (4): `#anOpenBlockerStopsTheLineAsKindBlockedNamingItsTicket`, `#aBlockerWithoutATicketHasNone`, `#phaseTwoLetsOnlyTheAffectedTaskAndItsDependantsWait`, `#aGlobWaitIsNamedByItsInputAndAnAwaitedTicketAsAwaited`
- `$WithAPreflight` (3): `#aPreflightSetsAwaitsThePinHoldsItAndItsResolutionRunsThePreflightAgain`, `#aRefineOfAwaitsAloneIsAChangeAndOneWithTheSameTicketsIsNone`, `#anUpdateOfAwaitsSendsAnOpenTaskToDraftWhichWaitsForTheTicketBeforeItsPreflight`
- `$Show` (2): `#showMarksAnAwaitedTicketAsDecidedOnceResolvedAndKeepsIt`, `#aTaskWhosePredecessorIsNotDoneIsNotListed`

Other tests touch the Pin through their scenarios without naming the field, e.g. `QualityCheckStageCliTest$ThePreflight#aPendingQualityCheckChecksNoPinWhileTheNextExecuteDoes`. They run in the same `mvn verify` and are not ported one by one.

## Workspace inventory

Taken at `6d76d7a` plus this Task's own writes on its branch. I read the frontmatter of every file in `tasks/` and checked the results with `at-task list --all --filter …`.

**Tasks**: 119 Task files. `at-task lint` gives 127 entries, 0 errors and 5 warnings, the leftover `stage` below. `at-roadmap lint` gives 151 Documents and 0 issues.

**Tasks that carry `preflight-pin`**: 38. That is 37 `done` and 1 `in-progress`:

- `done`: T-0073, T-0074, T-0075, T-0076, T-0077, T-0078, T-0082, T-0083, T-0084, T-0085, T-0086 (`p3`); T-0079 (`p3b`); T-0087 to T-0099 (`p4`, 13); T-0100 to T-0109 and T-0111 (`p5`, 11); T-0112 (`p5b`).
- `in-progress`: T-0113 (`p5b`), this Task. Its Preflight wrote the Pin in this session, and its Execute `finish` may advance it.
- No `draft`, `open`, `awaiting-approval` or `awaiting-human` Task carries one. The open part of the Task List is T-0114 to T-0119 and T-0110, all `draft`, none pinned. Each Preflight that ends before T-0115's code is in place writes a legacy `preflight-pin`, which at least T-0114's will. So T-0117 has to take this list again at the time of the migration and compare the report against that.

**Tasks with a pending Quality check**: none. No Task has a `quality-check` block or a stored `stage: quality-check`, and `at-task list --all --filter 'stage = quality-check'` is empty.

**A leftover `stage` on done Tasks**: T-0073, T-0074, T-0075, T-0076 and T-0083 store `stage: execute` although their status is `done`. These are `at-task lint`'s 5 warnings ("the next write removes it") and [P3 review](phase-3-review.md) finding 19. All five carry `preflight-pin`. A migration that writes them through `at-task`'s code (`TaskListContext.edited` → `TaskStatus.settle`) would remove that `stage`, a field `at-migrate` does not own. The phase file wants every such field left byte-identical. After this baseline, [Migrating Tasks with a leftover stage](../../../roadmap/ticket/TICKET-0152-migrating-tasks-with-a-leftover-stage.md) settled it: the normalisation is the one exception, reported per Task, and a guard refuses any other change.

**Files that contain U+FFFD** (scan of `tasks/**/*.md` and `roadmap/**/*.md`): 6 files, all in the body, none in the frontmatter:

| File | Status | Lines | `preflight-pin` |
|------|--------|-------|-----------------|
| `tasks/T-0099-detail-p5.md` | done | 100, 101, 102 (History: grilling rounds, `[detail] ��� …`) | yes |
| `tasks/T-0101-run-the-quality-check-stage.md` | done | 83, 84, 85 (History, `open �� quality-check`) | yes |
| `tasks/T-0102-add-the-human-command-at-task-quality-ch.md` | done | 84 (History, `in-review/done/in-progress �� quality-check`) | yes |
| `roadmap/ticket/TICKET-0102-sources-after-create.md` | resolved | 53, 54 (History, `[decision] ��� …`) | n/a |
| `roadmap/ticket/TICKET-0142-stages-and-dialogues-in-the-one-value.md` | resolved | 47 (Resolution, `in-progress �� quality-check`) | n/a |
| `roadmap/ticket/TICKET-0145-detailing-the-quality-check-stage.md` | resolved | 45 (Resolution, `open �� quality-check`, `�� preflight`) | n/a |

The migration rewrites the three Tasks, so their bodies must come out byte-identical ([TICKET-0148](../../../roadmap/ticket/TICKET-0148-replacement-characters-from-another-clon.md), still open). It does not touch the three tickets.
