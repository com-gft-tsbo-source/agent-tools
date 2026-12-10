# P5b review

Review of [P5b](../phase-5b-reference-native-preflight-pins.md) by `agent:reviewer` in T-0118, as [Reviewing a phase](../../../roadmap/ticket/TICKET-0070-reviewing-a-phase.md) decides, with its amendment by [Closing P2](../../../roadmap/ticket/TICKET-0073-closing-p2.md). `mvn verify` was green at the start: exit 0 on 2026-12-09 at `174740e` (main, merge of PR #227), 1763 tests, none failing. End-to-end runs used a fresh scratch Workspace outside the repo. On the repo Workspace only read-only commands ran:
- `at-task lint`: 127 entries, 0 errors, 0 warnings. The 5 warnings of the baseline, the leftover `stage` of T-0073 to T-0076 and T-0083, are gone, since the migration normalised them.
- `at-roadmap lint`: 153 Documents, 0 issues.
- `at-doc lint`: 128 Documents, 0 issues.
- `at-template lint --dir prompts`: clean.
- `scripts/skills/check.sh`: "6 skills consistent with upstream v1.3.2", exit 0. With `TMPDIR` inside the repo it reports all six as different; that comes from the temp directory, not from the skills.
- `grep TICKET-` over the contracts: no hit (also `ContractsCiteNoTicketsTest`).

The review covers every Task of Group `p5b`: T-0112 (Detail P5b), T-0113 to T-0117, this Task, T-0119 and T-0110. All came from [Detailing P5b](../../../roadmap/ticket/TICKET-0151-detailing-p5b.md), and no Task was added later. Two decision tickets came out of the phase: [Migrating Tasks with a leftover stage](../../../roadmap/ticket/TICKET-0152-migrating-tasks-with-a-leftover-stage.md) (after T-0113) and [No ordinary Pin on a Materialized Reference](../../../roadmap/ticket/TICKET-0153-no-ordinary-pin-on-a-materialized-refere.md) (T-0115's Preflight). Test names are `Class$Nested#method` under `tools/*/src/test/java/com/gft/tsbo/agenttools/`.

## Done when

| # | Item | Verdict | Evidence |
|---|------|---------|----------|
| 1 | `refs` is the only persistent store of Preflight target observations: no migrated Task keeps `preflight-pin`, a target map or a list of glob matches; the Validation Record stays separate | met | No Task in `tasks/` has `preflight-pin`, `matches` or a target map in its frontmatter. The one text hit is a design note in the body of T-0071. 43 Tasks carry `preflight-validation`: the 40 the migration converted plus T-0116, T-0117 and this Task, written natively. `PreflightPins.stale` (`tools/task/…/usecase/PreflightPins.java:161-206`) reads only the Validation Record and the Pins on the refs, and takes the union of matches from the `input` refs with `glob` in `via`. `PreflightPinCliTest$Writing` (4) asserts the new form. `types/task.schema.json` keeps `preflight-pin` as the legacy field 0150 allows (Drift row 6). |
| 2 | Every Preflight Pin test passes or is ported; on the same fixture the old and new implementation agree on stale or valid and on the state transitions, except the conservative cases | met | All 40 methods the [baseline](phase-5b-baseline.md) lists still exist under the same name, none disabled. `PreflightPinCliTest`: `$Writing` 4, `$Stale` 10, `$DetailTickets` 3, `$OwnRuns` 4 rewritten to the new form, `$Updates` 4 unchanged. `TicketWaitsCliTest`: 15, of which only `$WithAPreflight#aPreflightSetsAwaitsThePinHoldsItAndItsResolutionRunsThePreflightAgain` changed (the Pin on the `awaits` ref). `$Writing#updateAndRefineRefuseThePin` no longer asserts that `refine` refuses `preflight-pin`. In the scratch Workspace it still does, exit 2 (finding 5). The agreement test is `migrate/PreflightPinsCliTest$Agreement` (3). `#theOldAndTheNewCheckAgreeOnALegacyFixtureAndSoDoTheTransitions` builds 5 Tasks (valid, a revised `id` input, new glob matches, `detailed-by` plus `awaits`, done), each folded back into a legacy `preflight-pin`, and asserts that the report's old and new verdicts agree and that `start` afterwards exits 0 for the valid ones and 4 for the stale ones. `#aTaskStaleByItsOwnChangeStaysStaleThoughTheMigrationRaisesItsRevision`, `#aTaskWhoseVerdictsDifferOutsideAConservativeCaseIsRefused` (exit 5, no file changed). `$Conservative` (3). The old check lives on as `LegacyStaleCheck` in `tools/migrate`, line by line the old `PreflightPins.stale`. Limits: finding 5. |
| 3 | Tests cover explicit `id` inputs, overlapping globs, new and vanished matches, awaited tickets, new, changed and withdrawn Detail tickets, missing refs, a missing Validation Record, lifecycle or label changes; plain files and Task matches stay outside | met | `id` input: `PreflightPinCliTest$Writing#anIdInputIsPinnedByItsHandle`, `$InRefs#anIdInputAGlobAlsoMatchesHasOneRefWithBothSelections`. Overlapping globs: `$InRefs#twoOverlappingGlobsShareOneRefAndItsTargetVanishesFromTheUnion`. New and vanished matches: `$Stale#aNewAndAVanishedGlobMatchMakeItStale`. Awaited tickets: `$InRefs#anAwaitedTicketAGlobMatchesHasTwoRefsEachWithItsPin`, `#aNewPreflightReplacesTheMaterializedReferencesAndAnAwaitsRefThatStaysKeepsItsPin`, `TicketWaitsCliTest$WithAPreflight` (3). Detail tickets: `$DetailTickets` (3: new, changed, withdrawn). Missing refs: `$InRefs#aPinnedRefWhoseTargetVanishedIsStale`, `DocumentStoreTest$PinsInRefs#aHandEditOfAToolOwnedRefRefusesTheNextWriteAndLintReportsIt` (a ref changed, then removed by hand). In the scratch Workspace an `input` ref removed by hand gave a `lint` error "refs of tool-owned rels were changed by hand", and `next` and `start` refused with exit 5. After `at-task reindex`, `next` sent the Task to `draft`: "new match ANALYSIS-0001". Missing Validation Record: `$Stale#anOpenTaskWithoutABlockOrAPinGoesToDraftOnNext`, `migrate/…$Conservative`. Lifecycle and labels: `$Stale#aTitleOrLabelChangeAndALogDoNotMakeItStale`, `#aLifecycleLineOfAPinnedTicketIsNoChangeAContentLineIs`. Plain files and Tasks: `$Writing#finishWritesThePinWithTheDocumentsAndTicketsTheGlobsMatchButNoPlainFileOrTask`, `PinsInRefsCliTest$ToolOwnedRels#aRefToATaskByInputOrADocumentByDetailedByBreaksTheSchema`. Thinner spots: finding 5. |
| 4 | A Task's own Run writes and mixed own and foreign changes behave as today; ordinary and `reviews` Pins stay correct; a Preflight Pin and an ordinary Pin on one target do not overwrite each other | met | `PreflightPinCliTest$OwnRuns` (4: `#aChangeByTheTasksRunDoesNotMakeItsPinStale`, `#theSameChangeWithoutTheRunDoes`, `#finishTakesTheRevisionTheRunWroteIntoThePin`, `#finishKeepsThePinnedRevisionOverAChangeOfAnotherRun`). Ordinary Pins: `DocumentStoreTest$Pinning` (17), `PinsCliTest` (11). `reviews` Pins: `ReviewCliTest$Create#stampsTheTasksCurrentRevisionOnItsReviewsRef`, `ReviewExecutableCliTest#createPinsTheTasksCurrentRevision`. Both Pins on one target: `PreflightPinCliTest$InRefs#aPreflightPinAndAnOrdinaryPinOnOneTargetDoNotOverwriteEachOther` and, for TICKET-0153 item 1, `DocumentStoreTest$PinsInRefs#aNewToolOwnedRefToADraftIsNotStampedAManualRefToTheSameTargetIs`. The manual ref in the first test comes from a hand edit and `reindex`, since `at-task` writes no manual ref of another rel. |
| 5 | Materialized References and manual refs are told apart and refused where decided; rendering, named links, `depends-on`, Reviews and the Quality check, `preflight: none`, the Group invalidation and the owner contracts stay compatible; every Tool preserves `pins` | partly | Refusals: `PinsCliTest$PinsInRefs#theToolOwnedRelsOfATaskAreRefused` (`at-doc`, exit 5), `PinsInRefsCliTest$ToolOwnedRels#updateAndRefineTakeNoRefsAndNoValidationRecord` (exit 2), `#aHandEditedInputRefRefusesTheNextWriteAndLintReportsIt`, `$OneRefPerRelAndTarget` (2), `DocumentStoreTest$PinsInRefs` (12). `create` refuses `refs` and `preflight-validation` with exit 2 ("A task has no [refs]"), shown in the scratch Workspace only. `pins` kept: `DocumentStoreTest$PinsInRefs#viaAndPinsAreKeptOnAToolOwnedRefByEveryWrite`, `PinsCliTest$PinsInRefs#everyWriteKeepsPinsAndViaAndNeverReportsThem` (doc), `ReviewCliTest$PinsInRefs#submitKeepsPinsAndViaOnTheRefs` (review), `TicketCliTest$PinsInRefs#updateAndLogKeepPinsAndVia` (roadmap), `PinsInRefsCliTest$Keeping#updateAndLogKeepPinsAndViaOnInputAndAwaitsRefs` (task). `wayfinder` and `template` rewrite no refs. But `ticket update --ref` replaces a ref whole: finding 8. Compatibility: `PreflightPinCliTest$Updates#aGroupUpdateSendsItsReRenderedOpenMembersWithAPreflightToDraft`, `QualityCheckStageCliTest$ThePreflight#aPendingQualityCheckChecksNoPinWhileTheNextExecuteDoes`, the unchanged `PreflightCliTest`. Scheduling reads only `depends-on` (`ReadModel.java:376-378`), the graph only `derives-from` (`TaskGraph.java:153`), and a Materialized Reference carries no `name`, so rendering and named links are unaffected by construction; no test renders a Task with them. The doc row of README, the doc contract's `--ref` and the schema's legacy text lag behind: Drift rows 3 to 6. |
| 6 | `at-migrate preflight-pins` keeps stale observations, ids, frozen approvals and Histories, fabricates and renews nothing; its dry run changes nothing; its report lists the verdicts, the conservative cases, the pending Quality checks and the U+FFFD files; an interrupted run completes, a repeated one changes nothing; this Workspace is migrated; the legacy field is a `lint` error that `next` and `start` refuse | met | `migrate/PreflightPinsCliTest$Runs` (6: `#aDryRunChangesNothingAndMayOverwriteItsReport`, `#applyNeedsANewReportFile`, `#theReportIsWrittenAndPrintedWithTheWorkspaceLists`, `#theGuardRefusesATaskAndASecondRunCompletesTheMigration`, `#aRepeatedRunChangesNothing`, `#anAgentIsRefused`), `$Identity` (3: `#theBodyAndEveryOtherFieldStayByteIdenticalWithAReplacementCharacter`, `#aLeftoverStageOnADoneTaskIsNormalisedAndReported`, `#aPendingQualityCheckStaysAndIsNotChecked`), `$Agreement` (3), `$Conservative` (3), `GuardTest` (5), `VerdictTest` (2), `FileTextTest` (3). The report is written first, as the backup, and rewritten at the end (`MigratePreflightPins.java:85`, `:120`). The legacy field: `tools/task` contract `start` (l. 214), `next` (l. 654-655), `lint` (l. 916), with tests in `PreflightPinCliTest`. This Workspace: [the migration report](phase-5b-migration-report.md), 40 Tasks migrated, 0 refused, 0 conservative, no pending Quality check, the U+FFFD files T-0099, T-0101 and T-0102 left as they are, `stage: execute` removed on T-0073 to T-0076 and T-0083 as [TICKET-0152](../../../roadmap/ticket/TICKET-0152-migrating-tasks-with-a-leftover-stage.md) item 1 and [TICKET-0132](../../../roadmap/ticket/TICKET-0132-task-status-and-stage-as-one-value.md) item 3 decide. T-0117's History: the diff of `tasks/` removed only the `preflight-pin` blocks and those five `stage` lines and added 257 refs (221 `input`, 36 `detailed-by`), and a second dry run found 0 Tasks. Every migrated Task was `done`, so the report's verdicts are "not checked (done)" on both sides: finding 9. A true interruption is not tested: finding 11. |
| 7 | The Materialized References and the Validation Record are one write under the revision check; no Relationship Graph, Work Item model or Impact Tool | met | `Transitions.finishPreflight` (`tools/task/…/usecase/Transitions.java:635-657`) computes the Pins, then makes one `change(t, t.revision(), FINISH, …)` that sets `refs`, `preflight-validation` and the status. `PreflightPinCliTest$InRefs#aConcurrentWriteOfTheTaskAtFinishFailsAndWritesNoPin`: a foreign write while `finish` reads gives exit 4 and a file with neither the record nor an `input` ref. `#aRunOfThePreflightIsNamedInTheValidationRecord`. No graph, Work Item or Impact code was added. |
| 8 | `mvn verify` is green; README's Tools table, `CONTEXT.md` and the contracts match the commands and terms; the review records the baseline, the test results, the compatibility limits and the remaining gaps | partly | `mvn verify` exit 0. The baseline, the test results, the limits and the gaps follow below. README's `task` and `migrate` rows cover P5b, but the `doc` row has nothing of it, and `CONTEXT.md`'s Pin and the schema's `preflight-pin` text lag behind: Drift rows 2 to 6. |

### Item 8: baseline, test results, limits and gaps

**The baseline** is [reviews/phase-5b-baseline.md](phase-5b-baseline.md) at `6d76d7a`. I0's points all held there, and its Workspace inventory listed 38 Tasks with `preflight-pin`. T-0117 took the inventory again before the dry run, as TICKET-0152 item 4 decides, and found 40: the Preflights of T-0113, T-0114 and T-0115 ran before T-0115's code and still wrote the legacy field. That fits the report.

**The test results before and after**, from `tools/<module>/target/surefire-reports/TEST-*.xml`, same JDK (OpenJDK 21.0.13.1) and Maven (3.10.0), same command:

| Module | Before (`6d76d7a`) | After (`174740e`) | Difference |
|--------|-------------------:|------------------:|-----------:|
| common | 631 | 650 | +19 |
| doc | 218 | 223 | +5 |
| hello | 9 | 9 | 0 |
| migrate | — | 25 | +25 |
| prompt-runner | 3 | 3 | 0 |
| roadmap | 187 | 188 | +1 |
| task | 521 | 536 | +15 |
| template | 69 | 69 | 0 |
| wayfinder | 60 | 60 | 0 |
| **total** | **1698** (330 suites) | **1763** (349 suites) | **+65** |

No failures, errors or skips on either side. The run after took 5:36 min, finished 2026-12-09T16:05:16+01:00.

**The migration report** ([phase-5b-migration-report.md](phase-5b-migration-report.md)) matches T-0117's fresh inventory: the same 40 Tasks, 0 refused, 0 conservative, no pending Quality check, the three Task files with U+FFFD listed and left as they are, and the normalisation listed for exactly the five Tasks with a leftover `stage`. The three tickets with U+FFFD were not touched.

**Compatibility limits**:
- `preflight-pin` stays in the task schema as the legacy field `at-migrate` reads. A Task that keeps it is a `lint` error, and `next` and `start` refuse it with exit 5 ([TICKET-0150](../../../roadmap/ticket/TICKET-0150-the-legacy-preflight-pin-while-p5b-is-bu.md)). A Workspace that was not migrated cannot hand out its open Tasks with a Pin until a human runs `at-migrate`.
- `at-migrate` is a human command. `--apply` needs a new `--report` file (exit 2 without one, exit 5 if it exists). A dry run or an `--apply` that the guard refuses for a Task exits 5. The Tool is dropped in a later phase.
- The old and new checks agree by test on the fixture of `$Agreement` and by construction elsewhere (`LegacyStaleCheck`). This Workspace's migration shows no verdict, since all its pinned Tasks were done (finding 9).
- `at-task reindex` takes the files as they are, a hand edit of a tool-owned ref included (finding 7).

**Remaining gaps**, unchanged by P5b as [Reference-native Preflight Pins](../../../roadmap/ticket/TICKET-0149-reference-native-preflight-pins.md) item 2 decides (finding 13):
- **The finish-time observation race.** The Preflight's `finish` pins each target at the revision it finds at that moment. A foreign change made while the Run worked, after the Agent had read the target, is pinned as checked and goes unseen. Only a foreign write of the Task itself fails (Done when 7).
- **The Run provenance of `at-doc` writes.** The own-Run exception for tickets has no counterpart for Documents. [A Run on at-doc writes](../../../roadmap/ticket/TICKET-0141-a-run-on-at-doc-writes.md) is open and stays in P6.
- **U+FFFD.** The migration lists the files with U+FFFD but does not repair them. [Replacement characters from another clone](../../../roadmap/ticket/TICKET-0148-replacement-characters-from-another-clon.md) is open and in P6.

### Where the review departs from I0

[I0](../../impact-handling/I0-reference-and-preflight-pinning.md) is input, not truth. Its acceptance criteria were checked as the phase file words them, with three differences:
- I0 item 4, "independent pin contexts do not overwrite each other". P5b has only two Pin Contexts, the ordinary one and `preflight`, so the check covers that pair. TICKET-0153 decides how the pair works: no ordinary Pin on a Materialized Reference, and the ordinary Pin on a manual ref of another rel.
- I0 item 6 says nothing about the normalisation that writing through `at-task`'s code brings. TICKET-0152 makes it the one exception to the byte-identical rule, and the review checked it against that ticket.
- I0 item 8, "human accepts I0 before I1 starts". That is the human's decision on this review and the closing T-0119, as the phase file says. I1 to I7 stay fog on the Map until then.

## Drift

| File | What it says | What the code or ticket says |
|------|--------------|------------------------------|
| `architecture/roadmap/phase-5b-reference-native-preflight-pins.md` | Names 0149 to 0152, deliverable 3 lists `at-task`'s work only, and the Group is "T-0113 … T-0119 and T-0110". | It never names [TICKET-0153](../../../roadmap/ticket/TICKET-0153-no-ordinary-pin-on-a-materialized-refere.md), resolved in T-0115's Preflight, which amends 0149 item 11 and which T-0115 built in `common` (`DocumentStore.java:951-956`). T-0112, Detail P5b, is also in Group `p5b` and in 0151's `tasks`. |
| `CONTEXT.md:123` (Pin) | "carried by `reviews` refs and refs to a draft Document" | TICKET-0153 item 1: a ref of a tool-owned rel (`input`, `detailed-by`) carries no ordinary Pin, not even to a draft. |
| `architecture/README.md:75` (`doc` row) | Nothing of P5b. | `at-doc` checks `pins.<context>` and `via` syntactically, keeps them on every write, refuses the tool-owned rels of a Task and refuses the next write after a hand edit of them (`tools/doc` contract l. 183-189). |
| `architecture/README.md:73`, `:80` (`task`, `migrate` rows) | `task`: `next` and `start` refuse a Task not yet migrated. `migrate`: dry run, `--apply`, `--report <file>`, idempotent. | The `lint` error for the legacy field is not named. `--apply` without `--report` is exit 2, an existing report exit 5, a Task the guard refuses exit 5, in a dry run too (`tools/migrate` contract l. 13-83). |
| `tools/doc/…/openapi.yaml:877` (`--ref`) | The option takes `rel=target[@n]`. | It does not say that `input` and `detailed-by` are refused for a Task. |
| `types/task.schema.json:53` (`preflight-pin`) | "Legacy Tool field … Written by the finish of a Preflight Run before that … next and start send an open Task back to draft for a new Preflight when it is stale …" | Since T-0115 and T-0116 only `at-migrate` reads it; `lint` reports it as an error, and `next` and `start` refuse the Task with exit 5 (TICKET-0150; `Transitions.java:100-108`, `ReadModel.java:560`). The sentence reads as today's behaviour. |
| `docs/transformation-plan/PLAN-0002-agent-tools-framework.md:41-138` | Groups p2, p2b, p3, p4, p5, p6, …. "This Plan is superseded only when the Group list changes: a Group added …" | Group `p5b` (G-0007) was added on 2026-12-09, and the approved Plan (r4) was not superseded. |
| `tools/migrate/…/domain/FileText.java:80` | `text.indexOf('�')`, a raw U+FFFD in the source. | A scan for U+FFFD, as for TICKET-0148, finds it in the code. `'\uFFFD'` says the same unambiguously. |

`tools/CLAUDE.md` (l. 55, 60, 66) matches the code: `PreflightPins`, the legacy `lint` error and refusal, and `tools/migrate`'s classes and its dependency on `task`. `CLAUDE.md`'s State line and `architecture/VISION.md:85` (P5b "outline") wait for T-0119, as for every phase. `prompts/` and `docs/agents/` mention no `preflight-pin`.

The open tickets on the Map all have a phase:
- [A Finding Executable](../../../roadmap/ticket/TICKET-0055-a-finding-executable.md) is in P8.
- [Specialised Executables for Agents](../../../roadmap/ticket/TICKET-0056-specialised-executables-for-agents.md) is in P10.
- [Contexts in the doc store](../../../roadmap/ticket/TICKET-0105-contexts-in-the-doc-store.md) is in P12.
- [A Run on at-doc writes](../../../roadmap/ticket/TICKET-0141-a-run-on-at-doc-writes.md), [Answered Blockers and Dialogue Decisions in the Task Prompts](../../../roadmap/ticket/TICKET-0146-answered-blockers-in-the-task-prompts.md), [A Loop and its Group's defaults](../../../roadmap/ticket/TICKET-0147-a-loop-and-its-group-s-defaults.md) and [Replacement characters from another clone](../../../roadmap/ticket/TICKET-0148-replacement-characters-from-another-clon.md) are in P6.

The tickets resolved during P5b are TICKET-0149 to TICKET-0153. 0149 to 0152 are named by the phase file, 0153 only by `tools/CLAUDE.md`, T-0115 and this Task (Drift row 1). No earlier review deferred a finding to P5b.

### The Tasks of Group p5b

| Task | Title | Deliverable | Review |
|------|-------|-------------|--------|
| T-0112 | Detail P5b | planning (TICKET-0151) | REVIEW-0109 |
| T-0113 | P5b baseline | 1 (0151 item 2) | REVIEW-0110 |
| T-0114 | Pins in refs: schema and common | 2 (0149 items 6–9, 11) | REVIEW-0111 |
| T-0115 | Keep the Preflight Pin in refs | 3 (0149 items 7–10, 12, TICKET-0153) | REVIEW-0112 |
| T-0116 | Add at-migrate preflight-pins | 4 (0149 items 13–16, TICKET-0152) | REVIEW-0113 |
| T-0117 | Migrate this Workspace | 5 (0151 item 5, TICKET-0152 item 4) | REVIEW-0114 |
| T-0118 | P5b review | review | |
| T-0119 | Close P5b | closing | |
| T-0110 | Detail P6 | planning | |

## Findings

The human decided every finding as proposed, in REVIEW-0115 on 2026-12-10.

1. **The phase file does not name TICKET-0153 or T-0112.** Source: Drift row 1. Proposed: **fix in P5b**, in the closing T-0119, which writes the phase file's Status line anyway: name 0153 under "Pins in refs" and deliverable 3, and T-0112 in the Group. Reason: the phase file is where a later reader looks for the decisions of P5b, and 0153 changes what the store stamps.
   Decision: fix in P5b, done in T-0119: TICKET-0153 named under "Pins in refs" and in deliverable 3, T-0112 in the Group.
2. **`CONTEXT.md`'s Pin still says every ref to a draft carries one.** Source: Drift row 2. Proposed: **fix in P5b**, in T-0119: "carried by `reviews` refs and refs to a draft Document, except the refs of a tool-owned rel". Reason: TICKET-0153 item 1; a term that contradicts a decision misleads Agents.
   Decision: fix in P5b, done in T-0119: the Pin in `CONTEXT.md` reads "except the refs of a tool-owned rel".
3. **README's `doc`, `task` and `migrate` rows lag behind the code.** Source: Done when 8, Drift rows 3 and 4. Proposed: **fix in P5b**, in T-0119: give the `doc` row the Pin Contexts, `via` and the refusal of tool-owned refs, the `task` row the `lint` error for the legacy field, and the `migrate` row its exits. Reason: Done when 8 names the Tools table; P5 fixed its table drift the same way.
   Decision: fix in P5b, done in T-0119: README's `doc` row has the Pins of other Pin Contexts, `via` and the refusal of a Task's tool-owned refs, the `task` row the `lint` error for the legacy field, the `migrate` row its exits.
4. **Two contract texts lag behind.** The schema's `preflight-pin` description reads as today's behaviour, and the doc contract's `--ref` does not name the refused rels. Source: Drift rows 5 and 6. Proposed: **fix in P5b**, in the fix Task of finding 5. Reason: the contracts are the CLI's help; Done when 8 names them.
   Decision: fix in P5b, done in T-0120 (REVIEW-0116): the schema's `preflight-pin` text and `at-doc`'s `--ref` text.
5. **Thin spots in the tests.**
   - `refine`'s refusal of `preflight-pin` lost its assertion in `$Writing#updateAndRefineRefuseThePin`, though the behaviour holds.
   - `create`'s refusal of `refs` and `preflight-validation` has no test.
   - No test removes an `input` ref by hand from a Task and runs `next` or `start`. Only the `common` test does it, plus the scratch Workspace.
   - No test makes an awaited ticket vanish.
   - The `$Agreement` fixture has no vanished match, own-Run change or vanished target. It compares the transitions only against the exits the old verdict implies.

   Source: Done when 2, 3 and 5. Proposed: **fix in P5b**, in one fix Task for `agent:coder` that adds these tests and the two texts of finding 4, plus finding 6. Reason: each is a few lines in existing test classes. The behaviour is right today, and the tests keep it right until `tools/migrate` is dropped.
   Decision: fix in P5b, done in T-0120 (REVIEW-0116): the five tests added, all green against the code as it was.
6. **A raw U+FFFD in `FileText.java:80`.** Source: Drift row 8. Proposed: **fix in P5b**, in the fix Task of finding 5: write `'\uFFFD'`. Reason: TICKET-0148's scans for damaged files would otherwise find the source of the Tool that detects them.
   Decision: fix in P5b, done in T-0120 (REVIEW-0116): `FileText` writes the escape of U+FFFD.
7. **`at-task reindex` takes a hand edit of a tool-owned ref as the Tool's own.** After `reindex` the hand-edit guard no longer refuses it, and an explicit `revision` on an `input` ref is kept (`DocumentStore.java:953`). In the scratch Workspace a removed `input` ref then made the Task stale ("new match") and sent it to `draft`. Source: Done when 4 and 5. Proposed: **accept**. Reason: `reindex` is the human's repair of the index and trusts the files by design. A removed ref ends in a new Preflight; only a deliberate hand edit plus `reindex` can raise a Pin.
   Decision: accept.
8. **`at-roadmap ticket update --ref rel=X@n` replaces a ref whole, so a `pins.<context>` on it is lost** (`tools/roadmap/…/usecase/Writes.java:217`). Source: Done when 5. Proposed: **accept**. Reason: no Tool writes a Pin Context on a ticket's refs, and replacing a ref by naming it again is an explicit choice of the writer. When a second Pin Context appears (I1 to I7), its decision covers it.
   Decision: accept.
9. **This Workspace's migration shows no verdict.** All 40 pinned Tasks were `done`, so before and after read "not checked (done)" for every one. The agreement on real data rests on the `$Agreement` test and on `LegacyStaleCheck` being the old check verbatim. Source: Done when 2 and 6. Proposed: **accept**. Reason: no open Task had a legacy Pin at the time of the migration (T-0117's inventory), so there was nothing to compare. Finding 5 strengthens the test instead.
   Decision: accept.
10. **`--apply` refuses an existing report.** T-0117's instruction to give the dry run and `--apply` the same `--report` failed with exit 5, and the dry run's report was moved aside. A dry run that the guard would refuse also exits 5, which goes beyond TICKET-0152 item 3. Source: Done when 6, T-0117's History. Proposed: **accept** the behaviour as the contract states it; README names it (finding 3). Reason: the report is the backup, so `--apply` must never overwrite one. The Tool is dropped in a later phase, and no other Workspace is to be migrated before then.
    Decision: accept.
11. **No test interrupts an `--apply` midway.** The second-run case is tested only after a guard refusal. Source: Done when 6. Proposed: **accept**. Reason: the report is written before the first Task (`MigratePreflightPins.java:85`), so the backup exists. Each Task is one write, and a second run picks up the Tasks that still have `preflight-pin`, as `#theGuardRefusesATaskAndASecondRunCompletesTheMigration` shows.
    Decision: accept.
12. **PLAN-0002 has no Group `p5b`.** Its "Rolling wave" says it is superseded when a Group is added. Source: Drift row 7. Proposed: **fix in P5b**, in T-0119: supersede PLAN-0002 with a Group `p5b` between `p5` and `p6`, for the human to approve. Reason: the Plan states its own rule, and P6's Detailing (T-0110) reads the Plan.
    Decision: fix in P5b, done in T-0119: PLAN-0002 superseded by PLAN-0003 with the Group `p5b` between `p5` and `p6`, for the human to approve.
13. **The remaining gaps stay open.** The finish-time observation race, the Run provenance of `at-doc` writes and the U+FFFD files are unchanged, as TICKET-0149 item 2 decides. Source: Done when 8. Proposed: **accept** for P5b. TICKET-0141 and TICKET-0148 are already in P6; the race is for I1 to I7 when they are charted. Reason: P5b changed where the Pins live, not what makes them stale.
    Decision: accept.
