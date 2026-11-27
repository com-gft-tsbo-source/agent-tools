---
id: 110
title: Detailing the written-record fix
labels: [wayfinder:grilling]
status: closed
assignee: Thomas Brunko
blocked_by: [109]
---

## Question

[Detailing the test chart's follow-ups](109-detailing-the-test-chart-follow-ups.md) items 2 and 11 give T-0060 findings 17 and 13 of the [P2b test chart](../reviews/p2b-test-chart.md): find why the roadmap index's `written` record kept revision 1 for TICKET-0004 while the file and the index's frontmatter are at revision 2, fix it, and drop "Run" from `release --help`. Reading the code and the evidence left open: how the fix works, how it is reproduced when `CliHarness` can neither fail the index save nor run two processes, how an affected Workspace is repaired, what to do about `log` and `release` writing over a hand edit, and which text of `release` carries "Run".

## Resolution

Grilled with the human on 2026-11-27. This ticket details 109 items 2 and 11 for T-0060. No new term, no ADR.

**What the code shows.** `common`'s `DocumentStore` records a Tool write only in `persist`: it writes the file first, then the caller saves the whole index (`.agent-tools/index/<store>.json`) from its own memory, with no lock. A refresh that finds a changed file takes its new frontmatter but keeps the earlier `written` record, so that a hand edit stays recognisable. Two paths end in the observed state: (i) the call wrote the ticket file and the index save failed (`NioTextFiles` retries the atomic move only on `AccessDeniedException`, not on a Windows sharing violation, a `FileSystemException`), and the next command's refresh took over the file under the old record; (ii) a second at-roadmap process with an older copy of the index refreshed the file or saved its stale index over the newer one. The scratch Workspace's `logs/roadmap.log.1`, created at 08:42:37.596 UTC between the writes of 0003 and 0004, shows the log's lock was held or unreadable at that moment. The test chart's transcripts show no "Cannot write" message. `task` and `doc` share the same index and write path; `doc` also refuses and lints hand edits.

1. **Fix in `common`: lock the index, retry the move.** Each command's read-modify-write of a store's index runs under a JDK `FileChannel` lock on a lock file under `.agent-tools/index/`, held from loading the index to saving it. `NioTextFiles` retries a failed atomic move on `FileSystemException` as it does on `AccessDeniedException`. Hand-edit detection keeps its strictness: a refresh does not accept a file as a Tool write because its revision moved past `written` and its History has a matching line, since a hand edit could forge that. `task` and `doc` keep passing unchanged.
2. **Reproduction.** Test-first, the failing tests sit in `common` against `DocumentStore`: one with a `TextFiles` fake whose move fails after the Document's file was written, one with two store instances on the same Workspace, the second holding a stale index. Each ends with a `written` record behind the file before the fix. `CliHarness` tests the repair and the commands end to end in a scratch Workspace. If neither path reproduces, T-0060 raises a Blocker with what it tried.
3. **Repair: `at-roadmap reindex`.** It rebuilds the index from the files and drops every `written` record, so `lint` and the writes agree with the files again; hand-edit detection, and the Pins of new refs, resume with each Document's next write. No targeted repair command. The finish summary says what an affected Workspace runs and what it costs.
4. **`log` and `release` refuse hand edits.** Both write a fresh `written` record without checking it, so they silently accept a real hand edit. They refuse a hand-edited ticket as `ticket update`, `claim` and `resolve` do, each with a `CliHarness` test.
5. **`release` without a Run (finding 13).** In the roadmap Tool's openapi, the `release` summary becomes "Return a claimed ticket to open when its work stopped without resolving it." and the description of `outcome` (not `reason`, as T-0060 first said) becomes "Why the work stopped." `task`'s openapi keeps its wording: Tasks have Runs. No test pins either text.
6. **Outputs.** `tools/roadmap/src/main/resources/openapi.yaml` and `common`'s `DocumentStore.java`, on which T-0047's many writes rely. If the lock goes into a class of its own, the finish summary names it.
7. **The evidence** stays read-only, as 109 item 11 says: T-0060 neither copies nor changes the scratch Workspace.
