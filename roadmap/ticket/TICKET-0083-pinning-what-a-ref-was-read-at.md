---
id: TICKET-01M8EGSPYGB2AAEFW77YY3FN0F
handle: TICKET-0083
type: ticket
title: Pinning what a ref was read at
status: resolved
revision: 1
created: 2026-11-27T12:48:31.696523900Z
updated: 2026-11-27T12:48:31.696523900Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYCJZY0W9HH947GYKBW
    rel: depends-on
    handle: TICKET-0053
  - id: TICKET-01M8EGSPYGBQKFQ089X810NDTJ
    rel: depends-on
    handle: TICKET-0082
  - id: TICKET-01M8EGSPY16638QHX4D1S9DXSH
    rel: amends
    handle: TICKET-0011
  - id: TICKET-01M8EGSPY6XP6032AV7AVC3RTJ
    rel: amends
    handle: TICKET-0024
  - id: TICKET-01M8EGSPY7DDFZ27ATSZQRN9QW
    rel: amends
    handle: TICKET-0030
  - id: TICKET-01M8EGSPY7G0FAD8163KKQ4Q5Z
    rel: amends
    handle: TICKET-0031
  - id: TICKET-01M8EGSPYBCWJQSRCRRSXHQBSS
    rel: amends
    handle: TICKET-0041
  - id: TICKET-01M8EGSPYB80XZ3Q00V1P4MNA8
    rel: amends
    handle: TICKET-0042
  - id: TICKET-01M8EGSPYCJZY0W9HH947GYKBW
    rel: amends
    handle: TICKET-0053
  - id: TICKET-01M8EGSPYGBQKFQ089X810NDTJ
    rel: amends
    handle: TICKET-0082
kind: grilling
gist: '`reviews` refs and refs to a draft carry a Pin, `{id, rel, handle, revision}`,
  stamped on write or given as `Handle@n`, renewed only deliberately, never backfilled;
  stale for a Document when its content changed, for a Task on any revision; writes
  refuse invalid Pins and report stale ones, `lint` warns for open Documents; `review
  submit` takes the report''s `--revision` and refuses a stale or missing Pin; `group
  update` raises the members'' revisions; `finish` counts only this round''s draft
  Findings; `reanchor` unchanged; T-0051–T-0054.'
resolved: 2026-11-27T12:48:31.622344600Z
---
# Pinning what a ref was read at

## Question

`at-review submit <R> --revision n` checks the revision of the Review Report R it writes, but not of the Task T that R's `reviews` ref names. R may have been written against an earlier state of T, e.g. an earlier review round: `at-review create` and `submit` only check that T is `in-review`, and `redo` leaves an open draft R alive. R's verdict then decides a round nobody reviewed.

A survey of every operation in the contracts found the same pattern elsewhere: every operation pins at most the object it writes, and a ref is stored as `{id, rel, handle}` without a revision. `enriched` is the only pin on another object's revision.

1. `at-review create`/`submit`: a verdict of round 1 is applied to round 2.
2. `at-task review submit` takes no revision at all: a Review Report in `review` can be reworked, revised (its verdict flipped) and resubmitted between the actor reading it and linking it.
3. `at-task finish` approves, after the Task's first successful `finish`, **every** draft Finding that `derives-from` it (`Transitions.checkOutput`), including a human's successor written with `supersede` (which copies the refs) and another writer's draft.
4. `at-task group update` re-renders every member Task (`review`, outputs, description) without raising its revision, so a Task's revision does not capture what its reader saw.
5. `at-doc reanchor` stores the current hashes; a file changed after the reviewer read it is recorded as checked.
6. Inputs with `min-status: draft` or `review` can change during a Run.
7. A ref to a **draft** Document (`derives-from` a draft Spec) records nothing of the state it was based on.
8. `at-task review request` and `redo` take no pin on the outputs or the chain they act on.

Open: where a pin lives, which refs carry one, how it is set and renewed, what counts as a moved target, what writes, `lint` and `review submit` do with a stale pin, old refs and reports, `import`, the open report of an ended round, `group update`, which Findings `finish` counts, and how to build it.

## Resolution

> Amended by [Shared pieces for the roadmap store](TICKET-0093-shared-pieces-for-the-roadmap-store.md): item 6: which statuses count as open is set per store (`StorePolicy.openStatuses`, `draft` and `review` by default); the roadmap store gives `open`, `claimed` and `active`.

> Amended by [Detailing which Findings finish counts](TICKET-0091-detailing-which-findings-finish-counts.md): `finish` counts the draft Findings changed since the start of the current round, the first start after the last successful `finish` (item 12), so a draft written between rounds is not approved; drafts outside the window are not reported.

> Amended by [Detailing group update revisions](TICKET-0089-detailing-group-update-revisions.md): T-0053 compares the whole render of each member against the Group before and after (item 11); the Group's description raises no member; a member that would become unrenderable refuses `group update` (exit 2); members are written before the Group, so an abort leaves at most raises without a change; the response lists `re-rendered`.

> Amended by [Detailing the review submit Pin check](TICKET-0086-detailing-the-review-submit-pin-check.md): History lines record the revision they wrote, and the exit-4 message of `review submit` lists the lines after the Pin by that marker (item 8); `at-review submit` checks the Pin itself, pointing to `at-task show` for the History, and passes R's revision after its own submit (item 9); `create`'s stamp is T-0051's.

> Amended by [Detailing pins in common](TICKET-0085-detailing-pins-in-common.md): the content revision is the Tool field `content-revision` (item 4); a ref is stamped only when new to the Document; explicit pins on any ref to a Document; pins on Stub Owner refs, on Tasks by other rels than `reviews` and on refs into an import batch are refused; `stale-pins` shape and the writes reporting it; `supersede` keeps pins.
Grilled with the human on 2026-11-24. Amends [Detailing references across stores](TICKET-0082-detailing-references-across-stores.md) (item 6: `resolve` answers `revision` and `content-revision`; item 7: a ref may carry a pin; item 12: `lint` warns about stale pins), [Document lifecycle details](TICKET-0031-document-lifecycle-details.md) (item 7: the content revision beside `revision`), [Submitting a Review Report](TICKET-0030-submitting-a-review-report.md) and [Refusing an unsubmitted Review Report](TICKET-0042-refusing-an-unsubmitted-review-report.md) (`review submit` takes `--revision` and checks the pin), [The review Executable](TICKET-0053-the-review-executable.md) (items 4 and 5), [Templated Task definitions](TICKET-0011-templated-task-definitions.md) and [Managing Groups](TICKET-0024-managing-groups.md) (`group update` raises the members' revisions) and [Outputs as a contract](TICKET-0041-outputs-as-a-contract.md) (which Findings count). New term in `CONTEXT.md`: Pin. No ADR.

1. **A pin lives on the ref**: a ref may carry the revision of its target that its writer read, `{id, rel, handle, revision}`. Only `reviews` refs and refs to a `draft` Document carry one; refs to approved or superseded Documents (which never change) and to Tasks by other rels do not, and `supersedes` stays the store's. A field only on the Review Report was rejected: the problem is general (case 7).
2. **Setting a pin**: the store stamps the target's current revision when it writes a ref that carries one (`create`, a `revise` that adds the ref). The writer may pin what it actually read with `--ref <rel>=<Handle>@<n>`, and as `Handle@n` in a hand-written ref. `import` stamps nothing: only an explicit `@n` there becomes a pin, since nobody read the target's state at import time.
3. **Renewing a pin**: `revise` never renews a pin by itself; a pin renewed silently would hide the change it exists to show. The pin is an ordinary field: the writer renews it deliberately by editing the ref's `revision` (or `--ref …@n`) and `revise`.
4. **A moved target**: for a Document target, a pin is stale when it is below the revision of the target's last **content** write (`create`, `revise`, folded hand edits); transitions (`submit`, `approve`, `rework`, the `supersede` flip) raise `revision` but not the content revision. For a Task target (the `reviews` pin), any change of the Task's revision counts. `resolve` answers `revision` and, for Documents, `content-revision`; whether the content revision is a Tool field or an index field derived from the transition fields is left to the detailing.
5. **Writes check pins**: every write that stamps or carries pins (`create`, `revise`, `submit`, …) refuses an invalid pin (exit 5, naming the ref): above the target's current revision, or on a ref to a missing target. A stale pin does not stop the write; the response reports it as `stale-pins: [{ref, pinned, current}]`.
6. **`lint`** warns about a stale pin of an **open** Document (`draft`, `review`). A frozen Document's pin records what it was based on and is not reported. Not an error, which would refuse `submit` of every Finding whose source Spec is still edited.
7. **Old refs**: refs written before this change stay without a pin; neither `reindex` nor `lint` fills one in, and a missing pin is no issue. A pin records what someone read, which a backfill cannot know.
8. **`at-task review submit <task> --report <R> --revision <n>`**: `--revision` is the Review Report's and required; a stale one is exit 4. It is refused with exit 4 when R's `reviews` pin differs from the Task's revision; the message names both revisions and lists the History entries between them. A Review Report without a pin is refused with exit 5, hinting to add one with `revise`. Strict by design: a field list of what "counts" would need upkeep of its own, and the History in the message makes the renewal cheap.
9. **`at-review`**: `create` stamps the Task's revision on the `reviews` ref it writes. `submit` checks the pin as in item 8 before it moves R out of `draft`, so a stale report is not frozen first, and passes R's revision on to `at-task review submit`.
10. **An open report outlives its round**: after `redo`, `cancel` or a new round, an open Review Report stays the Task's one open report; the next round's reviewer keeps it and renews its pin once they have looked at the changes. `at-task` never writes it ([Submitting a Review Report](TICKET-0030-submitting-a-review-report.md), item 2).
11. **`group update` raises the members' revisions**: every member Task whose rendered definition changes gets its revision raised and a History entry "re-rendered by `group update` G-…". Refusing `group update` while a member is `in-progress` or `in-review` was rejected: it would block the human, while a running Run notices the change at its next revision-checked command.
12. **Which Findings `finish` approves**: the draft Findings that `derive-from` the Task and changed since the later of its first start and its last successful `finish`, plus the approved ones. A Finding recording its Run, or a check of its `author`, was rejected as more than the case needs; a human writing a draft Finding for the Task during its Run is an accepted gap.
13. **Left as they are**, accepted gaps: `reanchor` (case 5; reanchoring is the statement that the current content was checked, and `changed` shows what moved), inputs with `min-status: draft` or `review` (case 6, chosen explicitly), and `review request` and `redo` (case 8; human commands, `redo` with `--dry-run`).
14. **Built as four Tasks** in Group `p2b`, after T-0037 and before T-0038 (whose roadmap store builds on the pins): pins in `common` (ref shape, `resolve` with `revision` and `content-revision`, stamping, `@n`, the checks of writes, `lint`; items 1–7); the pin check and `--revision` of `review submit` in `at-task` and `at-review` (items 8–10), depending on the first; `group update` raising revisions (item 11); `finish` counting Findings (item 12). Each is detailed before it is worked on.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/083-pinning-what-a-ref-was-read-at.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.622344600Z r1 agent:author — imported
