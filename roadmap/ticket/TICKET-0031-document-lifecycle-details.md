---
id: TICKET-01M8EGSPY7G0FAD8163KKQ4Q5Z
handle: TICKET-0031
type: ticket
title: Document lifecycle details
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
  - id: TICKET-01M8EGSPY4ACMP9QQVJ64GYKDZ
    rel: depends-on
    handle: TICKET-0016
  - id: TICKET-01M8EGSPY6C5RK4WT7VBPG1XJY
    rel: depends-on
    handle: TICKET-0023
  - id: TICKET-01M8EGSPY7249KFFQG432YJ9MK
    rel: depends-on
    handle: TICKET-0029
  - id: TICKET-01M8EGSPY7DDFZ27ATSZQRN9QW
    rel: depends-on
    handle: TICKET-0030
  - id: TICKET-01M8EGSPY11F5JTGK7WBHRKN66
    rel: amends
    handle: TICKET-0006
  - id: TICKET-01M8EGSPY6C5RK4WT7VBPG1XJY
    rel: amends
    handle: TICKET-0023
kind: grilling
gist: the index records each Document's written state (hash, Tool fields); `revise`
  without hand edits changes nothing; non-drafts and predecessors are frozen; `approve`
  from `draft` or `review`, `submit`/`approve` blocked by lint errors; `supersede`
  on any non-superseded status with one open successor; transition fields `{by, at,
  revision}`; `author` stays the creator.
resolved: 2026-11-27T12:48:31.607972500Z
---
# Document lifecycle details

## Question

[Spec/ADR tool and document store](TICKET-0023-spec-adr-tool-and-document-store.md) gives the write and lifecycle commands of `at-doc` and `at-spec` (`revise`, `submit`, `approve`, `rework`, `supersede`; P2 Task T-0005), but leaves open:

- How the Tool recognises pending hand edits, and which fields a hand edit must not change. REVIEW-0007 and REVIEW-0008 had their `status` set by hand because `approve` did not exist yet; nothing noticed.
- What happens to Documents that are no longer `draft`, and to a hand edit of one.
- Which lint findings block `submit`.
- Which transitions `approve` allows; [Document identity and types](TICKET-0006-document-identity-and-types.md) calls Findings "auto-approved", and `at-task finish` approves them from `draft`.
- Which Documents can be superseded, how many successors may be open, and what the new draft copies.
- Whether `author` changes, and whether a Document records who made a transition.

## Resolution

> Amended by [Pinning what a ref was read at](TICKET-0083-pinning-what-a-ref-was-read-at.md): beside `revision`, a Document has the revision of its last content write, which transitions do not raise; a pin on it is stale only below that (item 7).

> Amended by [Detailing pins in common](TICKET-0085-detailing-pins-in-common.md): that revision is the Tool field `content-revision` of the lifecycle types, set by `create`, `revise` and folded hand edits, copied by transitions; a Document without it answers its `revision` until its next write (item 7).

> Amended by [Supersede chains and the written state](TICKET-0034-supersede-chains-and-the-written-state.md): approving a successor flips its whole `supersedes` chain and folds the predecessors' hand edits in (a Tool-field edit refuses it); `DocumentStore` records the written state for every store, only the doc Tool checks it; the commands take `<document>` and `--revision`.

Grilled with the human before T-0005 started. Amends [Document identity and types](TICKET-0006-document-identity-and-types.md) (lifecycle: `approve` from `draft`, superseding a `draft` or `review`) and [Spec/ADR tool and document store](TICKET-0023-spec-adr-tool-and-document-store.md) (items 5 and 7). No new term, no ADR.

1. **Written state**: every Tool write records in the Document's index entry a hash of the file and its Tool fields (`id`, `handle`, `type`, `revision`, `created`, `author`, `status` and the transition fields of 6). The index stays a cache: after `reindex` the record is gone and the checks of 2 and 3 are skipped until the next Tool write.
2. **Hand edits**: a file matching its recorded hash has none, and `revise` then changes nothing (revision unchanged, `changed: false`). A hand edit of a Tool field refuses every write to the Document (exit 5, naming the field and its recorded value). Every other Tool write folds pending hand edits in as `revise` does.
3. **Frozen Documents**: `revise` and `reanchor` work only on a `draft` without an open successor; anything else is refused (exit 5). A hand edit of a `review`, `approved` or `superseded` Document, or of one with an open successor, is a `lint` error; the remedy is `rework` (from `review`) or `supersede`.
4. **Transitions**: `submit` (draft → review), `approve` (draft or review → approved), `rework` (review → draft). `submit` and `approve` are refused (exit 5) on the errors `lint <Handle>` reports for the Document (schema, unresolved refs, `stale-evidence`, undeclared link names, Finding Kind), with the issues in the problem details; warnings do not block. `approve` from `draft` serves Findings and any other Document that needs no separate review step.
5. **Supersede**: `supersede <Handle>` works on a `draft`, `review` or `approved` Document, so an abandoned approach stays documented as it was. It creates a new draft with a new Handle, copying title, refs, evidence, the type's own fields and the body, plus a `supersedes` ref; its `author` is the caller. One open successor (`draft` or `review`) at a time: a second `supersede` is refused (exit 5, naming it). From then on the predecessor is frozen (3). When the successor is approved, the predecessor becomes `superseded`, from whatever status it had.
6. **Transition fields**: `submitted`, `reworked`, `approved`, `superseded`, each `{by, at, revision}` (`by` as `author`, `revision` the one the transition wrote); `superseded` also names its `successor` (Document ID). A repeated transition overwrites its field. Defined for every type in `document.schema.json`; Tool fields like `status`.
7. **`author`** stays the Document's creator and is a Tool field. Every write sets `updated` and raises `revision`.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/031-document-lifecycle-details.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.607972500Z r1 agent:author — imported
