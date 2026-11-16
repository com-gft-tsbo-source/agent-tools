---
id: T-01M7ABKVAF4MPZYYX2DGZVF34V
handle: T-0017
type: task
title: Refresh every index before reading it
status: done
revision: 5
created: 2026-11-13T11:45:17.164026600Z
updated: 2026-11-13T12:15:20.335072900Z
author: agent:meta
refs: []
group: p2
role: coder
template: work-on-task
review: human
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/037-refreshing-every-index.md
  - name: identity
    glob: architecture/roadmap/tickets/006-document-identity-and-types.md
  - name: queries
    glob: architecture/roadmap/tickets/017-document-queries.md
  - name: tools-guide
    glob: tools/CLAUDE.md
outputs:
  - glob: tools/common/**
  - glob: tools/task/**
  - glob: tools/doc/**
rework: 0
attempts: 0
blockers: []
order: 5.5
---
at-task never refreshes tasks.json: after a git switch, a pull, a merge or a hand edit it shows stale Tasks until reindex, and create can allocate a Handle a pulled-in file already carries. DocumentStore refreshes every index on the first access of each instance. The rules are in 'Refreshing every index' (input decision).

## Scope

1. DocumentStore (tools/common): the first index() access of an instance with an index runs the incremental refresh (re-read new files and files whose size or modification time changed, drop entries whose file is gone, save the index only if it changed). Later accesses in the same instance use the refreshed index; the store's own writes keep it current as today.
2. nextHandle and every other read (find, read, entries) go through the refreshed index.
3. at-doc: its explicit refresh() calls (e.g. in Documents.matches) become redundant; remove them where the first index() access already refreshes, without changing at-doc's behaviour.
4. The index stays a cache; reindex still rebuilds it fully.

## Tests

Test-first. DocumentStoreTest: a file changed on disk after the index was saved is seen by a new store instance (status and revision), a new file is indexed, a removed file's entry is dropped, and nextHandle skips a Handle that only a file added from outside carries. at-task CLI tests through CliHarness in a scratch Workspace: edit a Task file on disk (e.g. change its title and revision as a branch switch would), then list and show return the file's state without reindex; drop a Task file into tasks/ from outside, then create allocates the next free Handle; delete a Task file, then list no longer shows it. Check the --format md output of at-task list after such a change. at-doc's existing tests stay green.

## History

- 2026-11-13T11:45:17.131543900Z agent:meta — created
- 2026-11-13T11:45:24.395099Z agent:meta — moved before T-0006
- 2026-11-13T11:53:56.142831800Z agent:coder — started
- 2026-11-13T11:56:29.459509400Z agent:coder — Tests first: DocumentStoreTest (first access refreshes; Handle from an outside file not reused) and TaskCliTest.Index (changed, added and deleted Task files seen without reindex); DocumentStore refreshes on the first index access; at-doc's redundant refresh calls replaced by index().
- 2026-11-13T11:59:18.961854600Z agent:coder — mvn verify green; the new at-task tests fail without the fix and pass with it; checked by hand in the repo: a hand edit and a git restore of a Task file show in at-task list --format md without reindex.
- 2026-11-13T11:59:20.463257100Z agent:coder — finished: DocumentStore refreshes its index on the first access of each instance, so at-task sees Task files changed, added or deleted from outside and allocates Handles from the refreshed index; at-doc's redundant refresh calls replaced by index(); outside the outputs, tools/CLAUDE.md now describes the refresh; mvn verify green.; waiting for review
- 2026-11-13T12:15:20.335072900Z human:tsbo — approved in REVIEW-0010
