---
id: 037
title: Refreshing every index
labels: [wayfinder:grilling]
status: closed
assignee: Thomas Brunko
blocked_by: [6, 17]
---

## Question

[Document identity and types](006-document-identity-and-types.md) makes each Tool's index a rebuildable cache, with the files as the source of truth. [Document queries](017-document-queries.md) has `at-doc` re-read changed files on every call (`DocumentStore.refresh()`), but `at-task` never refreshes `tasks.json`: it trusts the index and updates it only on its own writes. After a `git switch`, a pull, a merge or a hand edit, `at-task list`, `show`, `next`, `ready` and readiness show the old state until `reindex`; `create` can hand out a Handle that a file pulled in already carries; a removed file gives "file … is gone; run reindex". Writes are safe, since `update` reads the file and checks its revision. Where does refreshing belong?

## Resolution

Proposed by the agent after a stale `at-task list` was seen while switching planning branches, decided by the human. Amends [Document identity and types](006-document-identity-and-types.md) (item 3). No new term, no ADR.

1. **Every index is refreshed before it is read**: `DocumentStore` refreshes its index on the first access of each instance, i.e. once per Tool invocation: it re-reads files that are new or whose size or modification time changed and drops entries whose file is gone, as `at-doc` does today. This holds for every store and every Tool, so no caller has to remember it; `at-doc`'s explicit `refresh()` calls become redundant.
2. **Handles** are allocated from the refreshed index, so a Task file brought in from outside is known before `create` picks the next Handle.
3. **Cost**: one file stat per Document and invocation, as `at-doc` already pays.
4. **Order**: built as its own Task in Group `p2` before T-0006.
