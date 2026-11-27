---
id: TICKET-01M8EGSPYGVGQT4F46VZQ31W3N
handle: TICKET-0085
type: ticket
title: Detailing pins in common
status: resolved
revision: 1
created: 2026-11-27T12:48:31.696523900Z
updated: 2026-11-27T12:48:31.696523900Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYGBQKFQ089X810NDTJ
    rel: depends-on
    handle: TICKET-0082
  - id: TICKET-01M8EGSPYGB2AAEFW77YY3FN0F
    rel: depends-on
    handle: TICKET-0083
  - id: TICKET-01M8EGSPY7G0FAD8163KKQ4Q5Z
    rel: amends
    handle: TICKET-0031
  - id: TICKET-01M8EGSPYGB2AAEFW77YY3FN0F
    rel: amends
    handle: TICKET-0083
kind: grilling
gist: 'T-0051: `content-revision` is a Tool field of the lifecycle types, copied by
  transitions, answered as `revision` until a Document''s next write; a ref is stamped
  when new and a `reviews` ref or to a draft; explicit `@n` on any ref to a Document
  (`--ref rel=X@n[:name]`, `id: X@n` by hand), refused on Runs, on Tasks by other
  rels and into an import batch; `stale-pins: [{ref, pinned, current}]` on every doc
  write with refs; `supersede` keeps pins; all of it in `common`.'
resolved: 2026-11-27T12:48:31.622344600Z
---
# Detailing pins in common

## Question

Detailing T-0051, which builds items 1–7 of [Pinning what a ref was read at](TICKET-0083-pinning-what-a-ref-was-read-at.md) in `common`. Today a ref is an untyped `{id, rel, handle[, name]}`, normalised by `DocumentStore.normalisedRefs` on every write; `--ref` exists only on `at-doc create` (`rel=X[:name]`) and knows no `@`; every write raises `revision`, transitions included; `revise` checks no refs; no write response carries warnings. 083 leaves open whether the content revision is a Tool field or derived, and does not say: when a ref counts as one "to a draft", what an explicit pin on another ref means, the syntax with a name, which writes report `stale-pins` and in what shape, pins on Stub Owner refs and on refs into an import batch, what `supersede` does with pins, where the code lives, what else `lint` checks, Documents without a content revision, which types get one, the tests and the outputs.

## Resolution

> Amended by [Detailing the review submit Pin check](TICKET-0086-detailing-the-review-submit-pin-check.md): `at-task log` raises no revision, so a Task Pin by another rel would not turn stale on a log entry; the decision of item 5 stands, since every other write raises it.

Grilled with the human on 2026-11-24. Amends [Pinning what a ref was read at](TICKET-0083-pinning-what-a-ref-was-read-at.md) (item 4: the content revision is a Tool field) and [Document lifecycle details](TICKET-0031-document-lifecycle-details.md) (the field `content-revision` beside `revision`). New term in `CONTEXT.md`: Content revision, written by T-0051. No ADR.

1. **`content-revision` is a Tool field** of the lifecycle types (status `draft|review|approved|superseded`), declared in `document.schema.json`: `create`, `revise` and every write that folds hand edits in set it to the revision they write; a transition (`submit`, `approve`, `rework`, the `supersede` flip) copies it unchanged. A hand edit of it is refused (exit 5) like one of `revision`. Deriving it from the transition fields was rejected: a repeated transition overwrites its field, so after submit, rework and submit again the derivation is wrong.
2. **Documents without it**: for a Document written before this change `resolve` answers `content-revision` equal to `revision`, which may report a pin as stale but never hides a change. The next write fills it in: a content write with the revision it writes, a transition with the revision before the transition. `reindex` does not fill it, and no file is rewritten for it.
3. **Types**: only the lifecycle types get `content-revision`. For a Task `resolve` answers `revision` only, the Stub Owner neither. `References.Resolution` gets `revision` and `contentRevision`; the `resolve` contracts of `at-doc` and `at-task` name the new fields.
4. **Stamped refs**: a ref is stamped when it is new to the Document, by `(rel, id)` not among the stored version's refs, and is either a `reviews` ref to a Task or a ref to a Document that is `draft` at the moment of the write. A ref to a Document in `review` or later stays unpinned. Existing refs are never stamped later.
5. **Explicit pins**: a writer may pin any ref to a Document, whatever its status (the writer may have read it as a draft before it was approved). A pin on a Task target is valid only on a `reviews` ref: any change of a Task counts, so a pin by another rel would turn stale on every log entry.
6. **Syntax**: `--ref <rel>=<Handle|ID>@<n>[:<name>]`, the pin before the name. In a hand-written ref the pin is `revision: n`, or `id: <Handle>@<n>`, which the next write normalises into `{id, rel, handle, revision}`. `revise` takes no `--ref`: a pin is renewed by editing the file and `revise`; 083 item 3's "`--ref …@n`" means `create`.
7. **Invalid pins** (exit 5, naming the ref), besides 083 item 5 (above the target's current revision, a missing target): a pin on a Stub Owner ref (a Run has no revision), a pin on a Task target by a rel other than `reviews`, and in `import` a pin on a ref that the batch renumbers into itself (its target is written at revision 1 by the import, nobody read it).
8. **`stale-pins`**: every doc write that writes refs reports it: `create`, `revise`, `submit`, `approve`, `rework`, `supersede` and `import`. Shape `stale-pins: [{ref: "<rel>=<Handle>", pinned, current}]`, `current` being the target's `content-revision`, or its `revision` for a Task; left out when empty; `--format md` shows one line per stale pin.
9. **`supersede`** copies the refs with their pins unchanged; stamping them anew would be the silent renewal 083 item 3 rules out.
10. **In `common`**: stamping, the checks of writes, `stale-pins` and the `lint` rules live in `DocumentStore` (`normalisedRefs`) and `References`, so every store gets them, `at-task` and the coming `at-roadmap` too. The doc Tool adds only the parsing of `--ref …@n` and its responses.
11. **`lint`** besides 083 item 6 (a stale pin of an open Document warns, of a frozen one is silent): a pin above the target's current revision and a pin on a ref that may not carry one (items 5 and 7) are errors, the rules of writes, so `submit` refuses them through its clean check.
12. **Tests**: in `common`, `DocumentStoreTest` (stamping a new ref to a draft, none to an approved Document, an explicit pin kept, `revise` keeping an old pin, each invalid pin refused, `stale-pins` reported, `id: X@n` normalised, `content-revision` raised by `revise` and not by transitions, the fallback of item 2), `OwnerReferencesTest` (`revision` and `contentRevision` passed through) and the store's `lint` (a stale pin warns in a draft and is silent in an approved Document; a pin above the current revision is an error). Through `CliHarness`: `at-doc create --ref derives-from=SPEC-0001@1:spec` (and `--format md`); `at-doc revise` reporting `stale-pins` after its target's `revise`; `at-doc import` with and without `@n`, and `@n` on a ref into the batch refused; `at-doc resolve` and `at-task resolve` with the new fields; `at-doc lint` with a stale pin; `supersede` copying the pin.
13. **Outputs of T-0051**: `types/document.schema.json` (`revision` in the ref items, `content-revision`); `References.java`; the contracts `tools/doc/src/main/resources/openapi.yaml` (`--ref …@n`, `stale-pins`, the `resolve` answer) and `tools/task/src/main/resources/openapi.yaml` (the `resolve` answer); `CONTEXT.md` (Content revision, beside Pin). T-0052 and T-0038 build on them.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/085-detailing-pins-in-common.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.622344600Z r1 agent:author — imported
