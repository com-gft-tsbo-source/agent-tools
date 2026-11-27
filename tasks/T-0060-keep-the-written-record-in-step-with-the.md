---
id: T-01M8EA63Z7HF0KPP71JB49EZ7P
handle: T-0060
type: task
title: Keep the written record in step with the file
status: done
revision: 4
created: 2026-11-27T10:52:58.235081500Z
updated: 2026-11-27T11:31:59.721691500Z
author: agent:meta
refs:
  - id: T-01M841Q0G48G586BTY092HY2CY
    rel: depends-on
    handle: T-0046
group: p2b
role: coder
template: work-on-task
inputs:
  - name: this
    glob: architecture/roadmap/tickets/110-detailing-the-written-record-fix.md
  - name: follow-ups
    glob: architecture/roadmap/tickets/109-detailing-the-test-chart-follow-ups.md
  - name: report
    glob: architecture/roadmap/reviews/p2b-test-chart.md
  - name: contract
    glob: architecture/roadmap/tickets/059-the-roadmap-contract.md
  - name: claiming
    glob: architecture/roadmap/tickets/097-detailing-the-roadmap-claiming-commands.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
outputs:
  - path: tools/roadmap/src/main/resources/openapi.yaml
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/usecase/DocumentStore.java
rework: 0
attempts: 0
blockers: []
---
Fix findings 17 and 13 of the [P2b test chart](architecture/roadmap/reviews/p2b-test-chart.md) (input `report`), as [Detailing the written-record fix](architecture/roadmap/tickets/110-detailing-the-written-record-fix.md) (input `this`) decides; it details [Detailing the test chart's follow-ups](architecture/roadmap/tickets/109-detailing-the-test-chart-follow-ups.md) items 2 and 11 (input `follow-ups`). The migration (T-0047) writes many Documents in a row and depends on this Task.

**The false hand edit (finding 17).** In the scratch Workspace `C:\Users\tsbo\Projects\p2b-test-chart`, `at-roadmap lint` reports TICKET-0004 as a hand edit of Tool fields (`revision (recorded '1')`), and every write to it is refused. The file and the index's frontmatter are at revision 2 (History: `r2 agent:wayfinder — updated blocked-by`, 08:42:37.78 UTC), but the index's `written` record still has revision 1. `logs/roadmap.log.1` was created at 08:42:37.596 UTC, between the writes of TICKET-0003 and TICKET-0004.

- Read the evidence: the scratch Workspace's `.agent-tools/index/roadmap.json`, `roadmap/ticket/TICKET-0004-*.md`, the History of TICKET-0001 and TICKET-0003 to 0005, and `.agent-tools/logs/`. Neither copy nor change anything there: the human deletes the Workspace once this Task is approved.
- The cause, as `this` lays out: `common`'s `DocumentStore.persist` writes the Document's file, then the caller saves the whole index from memory, with no lock; a refresh that finds a changed file takes its frontmatter but keeps the earlier `written` record (`put`). Two paths end in the observed state: (i) the index save fails after the file write (`NioTextFiles` retries the atomic move only on `AccessDeniedException`, not on a `FileSystemException` such as a Windows sharing violation), and the next command's refresh takes the file over under the old record; (ii) a second process with an older copy of the index refreshes the file or saves its stale index over the newer one.
- Reproduce both first, test-first in `common` against `DocumentStore`: one test with a `TextFiles` fake whose move of the index fails after the Document's file was written, one with two store instances on the same Workspace, the second holding a stale index. Each ends with a `written` record behind the file before the fix.
- Fix it in `common`: each command's read-modify-write of a store's index runs under a JDK `FileChannel` lock on a lock file under `.agent-tools/index/`, held from loading the index to saving it; `NioTextFiles` retries a failed atomic move on `FileSystemException` as it does on `AccessDeniedException`. Keep hand-edit detection strict: a refresh must not accept a changed file as a Tool write because its revision moved on or its History has a matching line. `task` and `doc` keep passing with their tests unchanged.
- `at-roadmap log` and `at-roadmap release` write a fresh `written` record without checking it, and so silently accept a real hand edit. Make both refuse a hand-edited ticket as `ticket update`, `claim` and `resolve` do (`Writes.refuseToolFieldEdits`), with a `CliHarness` test each.
- The repair is `at-roadmap reindex`: no new command. Show through `CliHarness` in a scratch Workspace that after a `written` record fell behind the file, `reindex` makes `lint` clean and the next `ticket update` succeed. Say in the finish summary that an affected Workspace runs `at-roadmap reindex`, and that it drops every `written` record, so hand-edit detection and the Pins of new refs resume only with each Document's next write.
- If neither path reproduces, raise a Blocker with what you tried rather than guessing a fix.

**`release --help` (finding 13).** In `tools/roadmap/src/main/resources/openapi.yaml`, the summary of `release` ("Return a claimed ticket to open after its Run ended without resolving it.") becomes "Return a claimed ticket to open when its work stopped without resolving it.", and the description of `outcome` ("Why the Run ended.") becomes "Why the work stopped.". `reason` keeps "Recorded in the History.". `task`'s openapi keeps its wording: Tasks have Runs. No test pins either text.

The outputs are the roadmap openapi and `common`'s `DocumentStore.java`. If the lock goes into a class of its own, name it in the finish summary. Run `mvn -q -f C:/Users/tsbo/Projects/agent-tools/pom.xml verify`; it must be green.

## History

- 2026-11-27T10:52:58.215080100Z r1 agent:meta — created
- 2026-11-27T11:16:47.559276500Z r2 agent:meta — updated inputs, outputs, description
- 2026-11-27T11:22:55.772111500Z r3 agent:coder [open → in-progress] — started
- 2026-11-27T11:26:10.295997100Z agent:coder — Read the evidence and the code. Reproduced in common's DocumentStoreTest: an index move refused once with a FileSystemException, a stale store's refresh, and a stale store's write each leave written at revision 1 behind a file at revision 2, as TICKET-0004 shows.
- 2026-11-27T11:31:56.783234800Z agent:coder — Fixed in common: DocumentStore holds the index lock (Workspace.indexLock via TextFiles.lock) and reads the index anew for open, refresh and every write; NioTextFiles retries a move refused with a FileSystemException. log and release refuse hand edits; release and outcome speak of stopped work. mvn verify green.
- 2026-11-27T11:31:59.719263700Z r4 agent:coder [in-progress → done] — finished: The index's written record stays in step with the file: common's DocumentStore locks each store's index (Workspace.indexLock through TextFiles.lock in NioTextFiles) and reads it anew for every open, refresh and write, NioTextFiles retries a move refused with a FileSystemException, at-roadmap log and release refuse hand edits, and release --help no longer speaks of a Run; an affected Workspace runs at-roadmap reindex, which drops every written record so hand-edit detection and new Pins resume with each Document's next write; reviewers should look at the reload on each write (one index read per write) and at the automatic expiry release in frontier/next/claim, which still writes over a hand edit.
