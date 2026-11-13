---
id: 034
title: Supersede chains and the written state
labels: [wayfinder:grilling]
status: closed
assignee: Thomas Brunko
blocked_by: [31]
---

## Question

Detailing T-0005 against the code left open what [Document lifecycle details](031-document-lifecycle-details.md) does not settle:

- 031 allows superseding a `draft`, so an open successor can itself be superseded. What does approving the last Document of such a chain do to the earlier ones?
- Approving a successor writes its predecessor (`superseded`). What happens to pending hand edits in the predecessor?
- `DocumentStore` in `tools/common` also writes Tasks for `at-task`, and `at-task finish` still approves Findings through it until T-0006. Where are the written state recorded and checked?
- Which arguments do the new commands take, and what do they return?

## Resolution

Proposed by the agent, decided by the human before T-0005 started. Amends [Document lifecycle details](031-document-lifecycle-details.md) (items 1, 2 and 5). No new term, no ADR.

1. **Chains**: an open successor can be superseded, and is then frozen like any predecessor. Approving a Document flips every Document behind it in its `supersedes` chain that is not `superseded` yet. Each one's `superseded.successor` names its direct successor: with A ← B ← C, approving C writes `successor: B` into A and `successor: C` into B. While any Document of the chain after A is open (`draft` or `review`), A has an open successor, so a second `supersede A` is refused.
2. **Flipping a predecessor with hand edits**: the flip is a Tool write and folds pending hand edits in, as every write does. A hand edit of a Tool field in any predecessor refuses the approve (exit 5, naming the predecessor, the field and its recorded value), and nothing is written, neither the successor nor any predecessor.
3. **Where the written state lives**: `DocumentStore` records the hash and Tool fields on every write, for every store (Tasks too), and keeps the record when `refresh` re-reads a changed file. It offers the comparison with the file. Only the doc Tool's use cases and `lint` call it. `at-task` keeps its behaviour, and T-0006 moves the approval of Findings to `at-doc approve`.
4. **Interface**: `revise`, `submit`, `approve`, `rework` and `supersede` each take `<document>` and `--revision`, like `reanchor`. They return `{handle, id, type, status, revision, path}`. `revise` adds `changed`, and `supersede` returns the new draft with `supersedes` (the predecessor's Handle). `approve` adds `superseded`, the Handles of the predecessors it flipped. A title changed by hand keeps the file name.
