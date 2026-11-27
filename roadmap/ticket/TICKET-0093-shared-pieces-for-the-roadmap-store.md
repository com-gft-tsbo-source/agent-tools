---
id: TICKET-01M8EGSPYGHDJZVDS35EZ039E8
handle: TICKET-0093
type: ticket
title: Shared pieces for the roadmap store
status: resolved
revision: 1
created: 2026-11-27T12:48:31.696523900Z
updated: 2026-11-27T12:48:31.696523900Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYGVX95VFV2PJJF58TP
    rel: depends-on
    handle: TICKET-0084
  - id: TICKET-01M8EGSPYGVGQT4F46VZQ31W3N
    rel: depends-on
    handle: TICKET-0085
  - id: TICKET-01M8EGSPYGR6NG1Q7G2J5FK5XP
    rel: depends-on
    handle: TICKET-0092
  - id: TICKET-01M8EGSPYGB2AAEFW77YY3FN0F
    rel: amends
    handle: TICKET-0083
  - id: TICKET-01M8EGSPYGVX95VFV2PJJF58TP
    rel: amends
    handle: TICKET-0084
kind: grilling
gist: 'T-0038 after T-0056 and T-0057 in `p2b`: History split into `common` and `TaskHistory`,
  `rN` in every store; `BodySkeletons` keyed by name; `RefArgument`, `LintReport`,
  `putStalePins` and `doc`''s document queries (`Documents`, `Scope`, `DocumentQuery`,
  `Coverage`) moved into `common`; open statuses per store for the stale-pin warning;
  `Readiness` unchanged; `--blocked-by ""` clears in `at-roadmap` only; `at-roadmap
  list` hides `withdrawn` without `--all`.'
resolved: 2026-11-27T12:48:31.622344600Z
---
# Shared pieces for the roadmap store

## Question

Detailing T-0038 again after [Pinning what a ref was read at](TICKET-0083-pinning-what-a-ref-was-read-at.md), [Detailing pins in common](TICKET-0085-detailing-pins-in-common.md), [Detailing which Findings finish counts](TICKET-0091-detailing-which-findings-finish-counts.md) and [Detailing reports in the requested format](TICKET-0092-detailing-reports-in-the-requested-forma.md) landed. [Detailing the roadmap store](TICKET-0084-detailing-the-roadmap-store.md) no longer matches the code:
- `task`'s `History` now holds Task semantics: `Change.isStart`, `isFinish` and `isFailedRun` over `TaskState`, `lastRunFailed`, `firstStart`, `roundStart`, `finishedOnce`. It also writes the `rN` marker and offers `since` and `revisionOf` for the review Pin check.
- `doc`'s skeleton lookup is a private `Drafts.skeleton(name)` keyed by skeleton name (`review-report.approved`); the caller fills the title, and `DocModule` builds the directory list.
- `Readiness` already takes `blockingRefs` as a constructor argument.
- `at-task update --depends-on ""` is refused, so it is no model for clearing `--blocked-by`.

Several pieces a second store needs live in `doc`, and `roadmap` may not import them:
- `RefArgument`, the `--ref <rel>=<Handle>[@n][:name]` parser
- `Writes.putStalePins`
- `Checks.report`, the `lint` report shape
- the `list` use case `Documents`, with `Scope`, `DocumentQuery` and `Coverage`

The stale-pin warning of `lint` checks `Pins.OPEN = {draft, review}`, so it never fires for an open ticket. Open: where these pieces go and when; `rN` in the roadmap History; how `--blocked-by` is cleared; `at-roadmap list`'s flags and default; T-0038's inputs, dependencies, tests and outputs.

## Resolution

> Amended by [Body skeletons read through the file port](TICKET-0095-body-skeletons-read-through-the-file-por.md): item 4: the constructor is `new BodySkeletons(TextFiles files, List<Path> dirs)`; `DocModule` builds it and passes it to `Drafts` in place of the directory list.

> Amended by [Detailing the document queries in common](TICKET-0096-detailing-the-document-queries-in-common.md): item 11: `Writes.owner` moves too, as `Scope.owner(TypeRegistry, String)`; `Scope` moves with `doc`'s Executables; the hidden statuses are a `Documents` constructor parameter and a `DocumentQuery` component, `doc` passing `DocModule.HIDDEN = {superseded}`; `QueryDomainTest` gains a case for another hidden set.

Grilled with the human on 2026-11-26. Amends [Detailing the roadmap store](TICKET-0084-detailing-the-roadmap-store.md) and [Pinning what a ref was read at](TICKET-0083-pinning-what-a-ref-was-read-at.md):
- 084 item 2: History is split, `BodySkeletons` is keyed by name.
- 084 item 4: `Readiness` stays as it is.
- 084 item 9: clearing `--blocked-by` is new in `at-roadmap`.
- 084 item 11: `list` flags and default.
- 084 item 12: `rN` in the roadmap History.
- 084 items 21 and 22: tests, outputs, the order of the Tasks.
- 083 item 6: which statuses count as open is set per store.

No new term, no ADR.

1. **Two Tasks before T-0038**, both in Group `p2b`, role `coder`, each a refactor with unchanged behaviour of `doc` and `task`:
   - T-0056, "Move History, body skeletons and the pin and lint helpers into common" (items 2–4 and 7–10)
   - T-0057, "Lift doc's document queries into common" (item 11)

   The order is T-0055 → T-0056 → T-0057 → T-0038. T-0038 depends on T-0057 alone. Deferring the second lift to a Group of open points at the end was weighed and dropped: the human wants it done before T-0038.
2. **History is split**:
   - `common.domain.document.History` keeps:
     - the line format and `append` with the `rN` marker
     - `entries`
     - `changes`, whose record `Change(instant, from, to, text)` has no Task predicates
     - `description` and `withDescription`
     - `revisionOf` and `since`
   - `task.domain.TaskHistory` keeps the Task semantics over `TaskState`: `isStart`, `isFinish` and `isFailedRun` of a `Change`, plus `lastRunFailed`, `firstStart`, `roundStart` and `finishedOnce`.

   Moving the whole class with string states, or only the line format, was rejected.
3. **`rN` in every store**: Map and ticket History lines are appended through the shared `append` and carry the `rN` marker as a Task's do ([Detailing the review submit Pin check](TICKET-0086-detailing-the-review-submit-pin-check.md) item 1).
4. **`common.usecase.BodySkeletons`**: `new BodySkeletons(List<Path> dirs)` with `render(String name, String title)`. It reads `<name>.body.md` from the first directory that has it (Workspace before built-in), fills `{{.title}}`, and returns `""` when no directory has one. The name is a skeleton name, not a type, so `review-report.approved` keeps working. Each module passes its own directory list; `DocModule` passes today's.
5. **`Readiness` stays as it is**: `roadmap` builds its own `Readiness` whose `blockingRefs` adds a Map's tickets to its `depends-on` refs, as `task`'s `TaskReadiness` builds its own. `closesCycle` is used as it is.
6. **Clearing `--blocked-by`**: `at-roadmap ticket update --blocked-by ""` reads the value `[""]` as the empty set. `""` beside a Handle is a usage error (exit 2). `at-task` is unchanged; doing the same in `common`'s argument parsing for every Tool was left out.
7. **`common.domain.document.RefArgument`**: moved from `doc` unchanged with its test. `at-roadmap`'s `--ref` takes its full form `<rel>=<Handle>[@<revision>][:<name>]`. `--map` and `--blocked-by` take bare Handles: tickets and Maps have no content revision, so a pin on them is invalid anyway ([Detailing pins in common](TICKET-0085-detailing-pins-in-common.md) item 7).
8. **`stale-pins` on writes**: `Writes.putStalePins` becomes the instance method `DocumentStore.putStalePins(Stored written, Map<String, Object> response)`, which `doc` uses. `at-roadmap`'s `create`, `update`, `ticket create` and `ticket update` add `stale-pins` to their response in `at-doc`'s shape.
9. **Open statuses per store**: `StorePolicy` gets the field `openStatuses`, `Pins.OPEN` by default. The stale-pin warning of `lint` fires for a writer whose status is in its store's `openStatuses`. `doc` and `task` keep the default; `roadmap` gives `open`, `claimed` and `active`, so a ticket still deciding learns that its source changed. Without this the warning would never reach a ticket.
10. **`common.domain.document.LintReport`**: `LintReport.of(int documents, List<DocumentIssue> issues)` builds `{documents, errors, warnings, infos, issues}` with rows `severity`, `document`, `message`, as `Checks.report` does today. `doc`'s `Checks` uses it. `at-roadmap lint` returns it through 092 item 2's helper: exit 5 with the report when there are errors.
11. **The document queries in `common`**:
    - `doc`'s `Documents` (find, list, show, reindex, filter help) becomes `common.usecase.Documents`.
    - `Scope`, `DocumentQuery` and `Coverage` become classes of `common.domain.document`.
    - All four keep their behaviour and tests. The only addition is a constructor parameter: the statuses hidden without `--all`. `doc` passes `{superseded}`.
    - `doc` changes only imports and construction.
12. **`at-roadmap list`**:
    - It is built on `common.usecase.Documents` with the flags `--type`, `--map MAP-n`, `--filter`, `--all`, `--fields`, `--limit` and `--offset`. `--map` is `--ref-to MAP-n --rel part-of`.
    - Without `--all`, `withdrawn` tickets are hidden, the counterpart of `superseded`.
    - `--ref-to`, `--ref-from`, `--rel`, `--covers` and `--grep` are not offered: tickets carry no Evidence, and `ticket show` gives a ticket's refs.
    - The filter help is `x-cli-values: roadmap-filter` through `Documents.filterHelp`.
13. **A Group for open points** (a Group that is always last and whose Tasks `next` never offers) was raised as a feature of its own and is recorded as the open ticket [A Group for open points](TICKET-0094-a-group-for-open-points.md).
14. **Tests**:
    - T-0056, in `common`:
      - `HistoryTest`, the generic part moved from `task`
      - `BodySkeletonsTest`: Workspace before built-in, `{{.title}}`, a per-verdict name, `""` when none
      - `RefArgumentTest`, moved
      - `LintReportTest`: counts and row order
      - in `DocumentStoreTest`, `openStatuses` deciding which writers' stale pins warn, and `putStalePins`

      In `task`, `TaskHistoryTest` with the Task predicates. The CLI tests of `doc` and `task` stay unchanged and green.
    - T-0057: the tests of the four moved classes move with them. The CLI tests of `doc` stay unchanged and green.
    - T-0038, beyond 084 item 21:
      - `--ref derives-from=SPEC-0001@1`
      - `stale-pins` in a write response
      - a stale-pin warning of an `open` ticket and none of a `resolved` one
      - `lint` with errors exiting 5 with the report, and its `--format md`
      - `list` hiding a `withdrawn` ticket without `--all`
      - `--blocked-by ""` clearing the set, and `""` beside a Handle exit 2
      - `BuiltInTypesTest` renamed for fourteen types, with `at-roadmap` among its owners
15. **Outputs**, by `path`:
    - T-0056: `History`, `BodySkeletons`, `RefArgument`, `LintReport`, `DocumentStore` and `StorePolicy` in `common`; `TaskHistory` in `task`.
    - T-0057: `Documents`, `Scope`, `DocumentQuery` and `Coverage` in `common`.
    - T-0038 keeps 084 item 22's outputs, without the History class and the skeleton lookup, which are now T-0056's. Its inputs add 083, 085, 087, 092 and this ticket.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/093-shared-pieces-for-the-roadmap-store.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.622344600Z r1 agent:author — imported
