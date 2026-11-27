---
id: TICKET-01M8EGSPY9PJQAW2DS1FQMYS6P
handle: TICKET-0037
type: ticket
title: Refreshing every index
status: resolved
revision: 1
created: 2026-11-27T12:48:31.689113000Z
updated: 2026-11-27T12:48:31.689113000Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY11F5JTGK7WBHRKN66
    rel: depends-on
    handle: TICKET-0006
  - id: TICKET-01M8EGSPY49VVH9Q5KEFKVMPXJ
    rel: depends-on
    handle: TICKET-0017
  - id: TICKET-01M8EGSPY11F5JTGK7WBHRKN66
    rel: amends
    handle: TICKET-0006
kind: grilling
gist: '`DocumentStore` refreshes every index (size and mtime) on its first access
  per invocation, so `at-task` sees files changed from outside (git, hand edits) and
  allocates Handles from the refreshed index.'
resolved: 2026-11-27T12:48:31.607972500Z
---
# Refreshing every index

## Question

[Document identity and types](TICKET-0006-document-identity-and-types.md) makes each Tool's index a rebuildable cache, with the files as the source of truth. [Document queries](TICKET-0017-document-queries.md) has `at-doc` re-read changed files on every call (`DocumentStore.refresh()`), but `at-task` never refreshes `tasks.json`: it trusts the index and updates it only on its own writes. After a `git switch`, a pull, a merge or a hand edit, `at-task list`, `show`, `next`, `ready` and readiness show the old state until `reindex`; `create` can hand out a Handle that a file pulled in already carries; a removed file gives "file … is gone; run reindex". Writes are safe, since `update` reads the file and checks its revision. Where does refreshing belong?

## Resolution

Proposed by the agent after a stale `at-task list` was seen while switching planning branches, decided by the human. Amends [Document identity and types](TICKET-0006-document-identity-and-types.md) (item 3). No new term, no ADR.

1. **Every index is refreshed before it is read**: `DocumentStore` refreshes its index on the first access of each instance, i.e. once per Tool invocation: it re-reads files that are new or whose size or modification time changed and drops entries whose file is gone, as `at-doc` does today. This holds for every store and every Tool, so no caller has to remember it; `at-doc`'s explicit `refresh()` calls become redundant.
2. **Handles** are allocated from the refreshed index, so a Task file brought in from outside is known before `create` picks the next Handle.
3. **Cost**: one file stat per Document and invocation, as `at-doc` already pays.
4. **Order**: built as its own Task in Group `p2` before T-0006.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/037-refreshing-every-index.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.609978200Z r1 agent:author — imported
