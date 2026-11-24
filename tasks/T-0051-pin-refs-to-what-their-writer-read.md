---
id: T-01M86XG030EQDD2S0Q2RF35TQT
handle: T-0051
type: task
title: Pin refs to what their writer read
status: done
revision: 6
created: 2026-11-24T13:56:29.430288000Z
updated: 2026-11-24T15:48:37.091774900Z
author: agent:meta
refs:
  - id: T-01M841PEEBKY3TWK0J8TB8SQZK
    rel: depends-on
    handle: T-0037
group: p2b
role: coder
template: work-on-task
review: human
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/083-pinning-what-a-ref-was-read-at.md
  - name: detail
    glob: architecture/roadmap/tickets/085-detailing-pins-in-common.md
  - name: refs
    glob: architecture/roadmap/tickets/082-detailing-references-across-stores.md
  - name: lifecycle
    glob: architecture/roadmap/tickets/031-document-lifecycle-details.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
rework: 0
attempts: 0
blockers: []
order: 37.5
outputs:
  - path: types/document.schema.json
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/port/References.java
  - path: tools/doc/src/main/resources/openapi.yaml
  - path: tools/task/src/main/resources/openapi.yaml
  - path: CONTEXT.md
---
Build the Pins of [Pinning what a ref was read at](architecture/roadmap/tickets/083-pinning-what-a-ref-was-read-at.md) items 1-7 (input `decision`), as [Detailing pins in common](architecture/roadmap/tickets/085-detailing-pins-in-common.md) details them (input `detail`; its items are the rules where they amend 083). Refs and `resolve` are those of [Detailing references across stores](architecture/roadmap/tickets/082-detailing-references-across-stores.md) (input `refs`), the revision and transition fields those of [Document lifecycle details](architecture/roadmap/tickets/031-document-lifecycle-details.md) (input `lifecycle`). Items 8-14 of 083 are T-0052 to T-0054 and T-0038; do not build them here.

What to build on: a ref is an untyped map `{id, rel, handle[, name]}` (`types/document.schema.json`, `DocumentCodec.REF_KEYS`), normalised on every write by `DocumentStore.normalisedRefs` through `References`/`OwnerReferences`; `DocumentStore.update` raises `revision` on every write, transitions included (`doc`'s `Lifecycle`); `--ref` is parsed by `doc`'s `RefArgument` (`rel=X[:name]`) for `create` only; `import` checks refs in `doc`'s `Imports`; `lint` is `DocumentStore.lint` with `DocumentIssue.Severity`.

What to build (085's items):

1. `content-revision`, a Tool field of the lifecycle types in `document.schema.json`: set by `create`, `revise` and every write that folds hand edits in; copied by transitions; a hand edit of it refused (exit 5). A Document without it answers its `revision` until its next write, which fills it (a transition with the revision before it); `reindex` does not (085 items 1-3).
2. `References.Resolution` and the `resolve` answers of `at-doc` and `at-task` get `revision` and, for lifecycle types, `content-revision`; the Stub Owner answers neither.
3. A ref may carry `revision`. In `common`'s `DocumentStore`: stamp a ref new to the Document (by `(rel, id)`) that is a `reviews` ref to a Task or a ref to a Document that is `draft` at the write; keep explicit pins; never renew a pin; normalise a hand-written `id: X@n` (085 items 4-6, 10).
4. `--ref <rel>=<Handle|ID>@<n>[:<name>]` in `RefArgument`; `revise` takes no `--ref`. `import` stamps nothing and keeps only explicit `@n`.
5. Writes refuse an invalid pin with exit 5, naming the ref: above the target's revision, a missing target, a Stub Owner ref, a Task target by a rel other than `reviews`, in `import` a ref into its own batch (085 item 7).
6. `create`, `revise`, `submit`, `approve`, `rework`, `supersede` and `import` report `stale-pins: [{ref: "<rel>=<Handle>", pinned, current}]`, left out when empty, one line each in `--format md`. A Document pin is stale below the target's `content-revision`, a Task pin on any other revision (085 item 8).
7. `supersede` copies pins unchanged (085 item 9).
8. `lint`: a stale pin of an open Document (`draft`, `review`) is a warning, of a frozen one nothing; a pin above the current revision and a pin on a ref that may not carry one are errors (085 item 11). Old refs without a pin are no issue, and nothing backfills one.
9. `CONTEXT.md`: the term Content revision, beside Pin.

Tests (085 item 12): in `common`, `DocumentStoreTest` (stamping a new ref to a draft, none to an approved Document, an explicit pin kept, `revise` keeping an old pin, each invalid pin refused, `stale-pins` reported, `id: X@n` normalised, `content-revision` raised by `revise` and not by transitions, the fallback for Documents without it), `OwnerReferencesTest` (`revision` and `contentRevision` passed through) and the store's `lint` (a stale pin warns in a draft and is silent in an approved Document; a pin above the current revision is an error). Through `CliHarness`: `at-doc create --ref derives-from=SPEC-0001@1:spec` and its `--format md`; `at-doc revise` reporting `stale-pins` after its target's `revise`; `at-doc import` with and without `@n`, and `@n` on a ref into the batch refused; `at-doc resolve` and `at-task resolve` with the new fields; `at-doc lint` with a stale pin; `supersede` copying the pin. Existing tests change only where 083 and 085 change behaviour; name each in the finish summary.

Outputs: the schema, `References.java` and the two contracts are what T-0052 and T-0038 build on; `CONTEXT.md` carries the new term. No ADR.

## History

- 2026-11-24T13:56:29.408166300Z agent:meta — created
- 2026-11-24T13:57:01.215872200Z agent:meta — moved before T-0038
- 2026-11-24T15:16:19.546317500Z agent:meta — updated inputs, outputs, description
- 2026-11-24T15:20:20.060911000Z agent:coder [open → in-progress] — started
- 2026-11-24T15:29:08.389157700Z agent:coder — common: Pins, content-revision, stamping and checks in DocumentStore, Resolution revision/contentRevision, Written refs, lint rules; DocumentStoreTest Pinning (13) and OwnerReferencesTest green
- 2026-11-24T15:36:12.075457700Z agent:coder — doc: --ref rel=X@n[:name], stale-pins in create/revise/submit/approve/rework/supersede/import, supersede keeps pins, content-revision a Tool field; contracts and CONTEXT.md; PinsCliTest (11); mvn verify green; md output checked
- 2026-11-24T15:36:14.209738300Z agent:coder [in-progress → in-review] — finished: Pins built in common as 083 items 1-7 and 085 decide; for review beyond the outputs: Pins (common) names the lifecycle statuses and reviews; a write without a known written state (after reindex) counts as a content write, so a transition then raises content-revision (conservative, 085 item 2 assumes a known state); Written.refs in the index decides which refs are new, so refs written before or hand-added after a reindex are never stamped; at-review create now stamps the reviews Pin (part of T-0052 item 9); the schema validator has no minimum, a pin below 1 is checked in Pins; existing tests changed: DocumentStoreTest key order and stamped ref, OwnerReferencesTest, doc ReferencesCliTest and task ReferencesCliTest resolve fields, ReviewCliTest two reviews refs, FakeTaskModule answers a revision; tools/CLAUDE.md updated.; waiting for review
- 2026-11-24T15:48:37.090029900Z human:tsbo [in-review → done] — approved in REVIEW-0042
