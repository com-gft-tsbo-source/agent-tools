---
id: REVIEW-01MB65251DVQPATG4N0T2A2S92
handle: REVIEW-0170
type: review-report
title: Review of T-0170
status: review
revision: 3
content-revision: 2
created: 2026-12-31T13:36:35.385928281Z
updated: 2026-12-31T13:37:05.434307231Z
author: agent:reviewer
refs:
  - id: T-01MB645GKWM7XXJ33M7BGZHV72
    rel: reviews
    handle: T-0170
    revision: 7
verdict: approved
submitted:
  by: agent:reviewer
  at: 2026-12-31T13:37:05.433954823Z
  revision: 3
---
# Review of T-0170

## Summary

Checked the uncommitted change against the description, C1 to C3, REVIEW-0168 finding 3 and the callers of `TextFiles.glob`: `NioTextFiles.java`, one sentence in `TextFiles.java`, 12 new tests in `NioTextFilesTest`. Windows was followed only by reading; nothing was run there.

- Full `mvn verify` on Linux: green, exit 0, 2604 tests, 0 failures, 0 errors, 1 skipped (Windows only), 4:48 min. `at-task lint`: no issues.
- `NioTextFilesTest` against six deliberately broken copies of `NioTextFiles` (a single look, a list in place of the set, a refused attribute read as "not there", refused paths dropped, a pause inside the walk, the look at the file before the glob): each fails at least one new test; the unchanged copy passes all 19.
- The old and the new class side by side on real Linux permissions: see finding 1.
- `aSearchLeavesOutWhatIsDeletedMeanwhile` is unchanged.

Verdict: approved; the search does what the description and C1 to C3 ask, and no defect was found.

## Findings

1. **note: C2 changes the answer in two rare cases** (`NioTextFiles.java:187`, `:195`). Tried with real permissions: a root that cannot be reached and a matching symlink whose target is forbidden gave an empty result before; both now fail with the `AccessDeniedException` after about 4.5 s. An unreadable directory below the root failed before too, at once; it now takes 4.5 s.
   - Callers in the product: `TaskReadiness.unsatisfied` and `TaskListContext` (`inputData`, `handlesMatching`), all from the root of the Workspace with an input's glob; `InitWorkspace.refuseUsed` on `docs/`, `tasks/` and `roadmap/`; `PromptTemplates.lint`.
   - What worked before and breaks: a Task whose input glob matches a file behind a forbidden link. `at-task next`, which looks at the inputs of several Tasks, then fails as a whole, where that file was passed over before. Such an input could not have been read anyway, and an unreadable directory anywhere in the Workspace already had this effect. A dangling link, a missing root and a refused file the glob does not match behave as before.
   - The description names C2 and all four places, so this is within the Task. Level Task fits: no decision ticket found says what a refused path does in a search, no other Task was found to depend on it, and the port's javadoc now says it.
2. **note: the Windows semantics, by reading.**
   - A refused opening reaches `visitFileFailed`, an error of the iteration `postVisitDirectory` after the entries before it; both note the path, and the walk goes on with the siblings. The pause comes after `walkFileTree` has returned, with every directory closed.
   - A path that comes back and is refused again, or a child refused on a later look, is noted anew. The looks are counted for the whole walk, not per path, so the wait stays bounded. If the parent is gone by the next look, the path answers `NoSuchFileException` and is left out; if the parent refuses, it is noted again.
   - Only `AccessDeniedException` is looked at again. Another `FileSystemException`, such as a sharing violation, still fails the walk, as before and as described.
3. **note: twice or missed.** Found paths are a set and later walks start from the same path objects' names, so nothing is returned twice, also when a directory and its parent were both refused. Files listed before an error are kept and looked at again at the end, so those deleted meanwhile drop out. What a later look finds is added. A file created in a directory already listed may be missed, as in any walk beside a writer, and as before.
4. **note: `aSearchLeavesOutWhatIsDeletedMeanwhile` can in theory still fail**: when all 50 looks of one search meet a refusal somewhere below `target`. The looks are 10 to 100 ms apart and the deletes short, so this is very unlikely unless something else holds the directories. The 20 s are not at risk from the pauses: they start only after the 500 searches and cover the last round of the deleting thread. The searches themselves have no time limit; the test only gets slower with each refusal.
5. **note: what only the Windows run can show**:
   - that the refusal ends soon after the walk has closed its directories, also with a virus scanner or indexer running;
   - that a pending delete answers only with `AccessDeniedException` or `NoSuchFileException` at every place, and not with another `FileSystemException`;
   - how long the 500 searches take; a run of a minute or more would mean that many looks are refused;
   - whether JUnit can delete the `@TempDir` at the end.
   If it fails, the exception's class, its path and the duration tell which of these it is. One green run is good evidence, not proof, since the failure depends on timing; running the class a few times costs little.

## Requested changes

None.

## History

- 2026-12-31T13:36:35.305010983Z r1 agent:reviewer create content — created
- 2026-12-31T13:37:03.941242277Z r2 agent:reviewer revise content — revised
- 2026-12-31T13:37:05.434307231Z r3 agent:reviewer [draft → review] submit lifecycle — submitted
