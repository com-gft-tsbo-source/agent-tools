---
id: T-01M841PGGT8Z59MJFQ5BKDBQ2G
handle: T-0038
type: task
title: Build the roadmap store
status: done
revision: 8
created: 2026-11-23T11:12:13.871831000Z
updated: 2026-11-26T08:13:57.946063800Z
author: agent:meta
refs:
  - id: T-01M8BABTGR35K0JABC4QH30206
    rel: depends-on
    handle: T-0057
group: p2b
role: coder
template: work-on-task
review: human
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/059-the-roadmap-contract.md
  - name: detail-store
    glob: architecture/roadmap/tickets/084-detailing-the-roadmap-store.md
  - name: shared
    glob: architecture/roadmap/tickets/093-shared-pieces-for-the-roadmap-store.md
  - name: roadmap
    glob: architecture/roadmap/tickets/047-the-build-roadmap-as-documents.md
  - name: common
    glob: architecture/roadmap/tickets/058-moving-shared-machinery-into-common.md
  - name: detail-refs
    glob: architecture/roadmap/tickets/082-detailing-references-across-stores.md
  - name: detail
    glob: architecture/roadmap/tickets/076-detailing-p2b.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
  - name: executables-adr
    id: ADR-0005
  - name: refs-adr
    id: ADR-0007
  - name: calls-adr
    id: ADR-0008
  - name: pins
    glob: architecture/roadmap/tickets/083-pinning-what-a-ref-was-read-at.md
  - name: detail-pins
    glob: architecture/roadmap/tickets/085-detailing-pins-in-common.md
  - name: reports
    glob: architecture/roadmap/tickets/087-errors-as-json-reports-in-the-requested-format.md
  - name: detail-reports
    glob: architecture/roadmap/tickets/092-detailing-reports-in-the-requested-format.md
outputs:
  - path: tools/roadmap/src/main/resources/openapi.yaml
  - path: types/map.schema.json
  - path: types/ticket.schema.json
  - path: types/map.body.md
  - path: types/ticket.body.md
  - type: adr
  - path: architecture/README.md
  - path: tools/CLAUDE.md
rework: 0
attempts: 0
blockers: []
---
Create the `roadmap` Tool in `tools/roadmap/` with the Executable `at-roadmap` and its store, as [The roadmap contract](architecture/roadmap/tickets/059-the-roadmap-contract.md) items 1-9 decide (input `decision`) and [Detailing the roadmap store](architecture/roadmap/tickets/084-detailing-the-roadmap-store.md) details (input `detail-store`; the item numbers below are its own), with the changes of [Shared pieces for the roadmap store](architecture/roadmap/tickets/093-shared-pieces-for-the-roadmap-store.md) (input `shared`; cited as 093 item n), on the model of [The Build Roadmap as Documents](architecture/roadmap/tickets/047-the-build-roadmap-as-documents.md) (input `roadmap`). A Tool never imports another Tool's code: reuse the store, `Readiness`, `References` and the shared helpers of `common`.

## Scope

1. **Built on `common`** (item 2, 093 items 2-4, 7-11): T-0056 and T-0057 have moved what this Tool needs into `common`, and `roadmap` uses it:
   - `common.domain.document.History` for the History
   - `common.usecase.BodySkeletons` for the skeletons
   - `common.domain.document.RefArgument` for `--ref`
   - `DocumentStore.putStalePins` for the write responses
   - `common.domain.document.LintReport` for `lint`
   - `common.usecase.Documents` with `Scope` for `list`

   Copy nothing from `doc` or `task`. If a piece is missing, ask with `at-task blocker add`.
2. **Types** (items 3, 7, 15, 17): `types/map.schema.json` (`x-prefix: MAP`, `status` `active | reached`) and `types/ticket.schema.json` (`x-prefix: TICKET`; `status` `open | claimed | resolved | out-of-scope | withdrawn`; `kind` `research | prototype | grilling | errand`, required; `driver` `agent | human`; `gist`; `reason`; `claimed` and `resolved` as date-time; `lease-until`; `attempts`; `x-rels` `part-of` with targets `map` and `amends` with targets `ticket`), both `x-owner: at-roadmap`. Body skeletons `types/map.body.md` (`## Destination`, `## Notes`, `## Not yet specified`, `## Out of scope`) and `types/ticket.body.md` (`## Question`). Files under `roadmap/map/` and `roadmap/ticket/`, index `roadmap`.
3. **Installing the owner** (item 13): `doc`, `task` and `prompt-runner` get `roadmap` as a test dependency; `roadmap` depends only on `common` and tests with a stand-in module for `at-doc`, `at-task` and `at-prompt-runner`; the root `pom.xml` and `assembly/pom.xml` list the module.
4. **`StorePolicy`** (059 item 9, items 5, 18): Tool-owned fields `status`, `run`, `lease-until`, `attempts`, `claimed`, `resolved`, `gist`, `reason`; frozen: a ticket in `resolved`, `out-of-scope` or `withdrawn`, a Map in `reached`; `lint` errors: no `gist` from `resolved` on, no `reason` for `out-of-scope` and `withdrawn`, `driver` missing on an `errand` or given on another kind, a first ref that is not the only `part-of` ref, a `depends-on` target other than `ticket` or `map`; `lint` warnings: a Map body missing one of its four sections or storing `## Decisions so far`, a ticket body without `## Question`, an `open` ticket in a `reached` Map; `openStatuses` `open`, `claimed` and `active`, so `lint` warns about a stale pin of an open or claimed ticket and of an active Map (093 item 9).
5. **Operations** in `tools/roadmap/src/main/resources/openapi.yaml` (items 8-12, 14, 19):
   - `create --title --destination [--notes]`: an `active` Map with its skeleton; Destination required.
   - `update <MAP> --revision n [--title] [--destination] [--notes] [--not-yet-specified] [--out-of-scope]`: each flag replaces its section; refused for a `reached` Map (exit 5).
   - `list [--type]... [--map MAP-n] [--filter]... [--all] [--fields] [--limit] [--offset]` (093 item 12):
     - built on `common.usecase.Documents`, `x-cli-objects`
     - `--map` is `--ref-to MAP-n --rel part-of`
     - without `--all`, `withdrawn` tickets are hidden
     - no `--ref-to`, `--ref-from`, `--rel`, `--covers` or `--grep`
     - the filter help is `x-cli-values: roadmap-filter` through `Documents.filterHelp`
   - `show <MAP>`: the Map with `## Decisions so far` (title, `gist`, link of each resolved ticket) generated between Notes and Not yet specified, and one line per `out-of-scope` ticket (its `gist` or `reason`, link) appended to Out of scope; neither stored; no list of tickets.
   - `ticket create --map MAP-n --kind --title --question [--driver] [--blocked-by <Handle>]... [--ref <rel>=<Handle>]...`: status `open`, the `part-of` ref first in `refs`; `driver` required for `errand` and refused for the other kinds; a `reached` Map refused (exit 5).
   - `ticket update <TICKET> --revision n`: `--title`, `--question`, `--map`, `--kind`, `--driver` only while `open`; `--blocked-by` (replacing the set; `--blocked-by ""` clears it, `""` beside a Handle is exit 2, 093 item 6) and `--ref` while `open` or `claimed`; a status or Tool-owned field exit 2; a frozen ticket exit 5; a `reached` target Map exit 5, moving out of one allowed.
   - `ticket show <TICKET>`: the ticket with the derived `driver` for the other kinds (`research` agent, `grilling` and `prototype` human) and one computed "Amended by" line per ticket that `amends` it, unless the body already links it in a `> Amended by` line.
   - `show` given a ticket and `ticket show` given a Map: exit 2 naming the other command.
   - `resolve` (the batch leaf, `x-leaf`, positional refs, from the index alone), `lint [<refs>...]` (with the rules of `at-doc lint`, refs across stores through `References`), `reindex`.
   - `--ref` takes `RefArgument`'s full form `<rel>=<Handle>[@<revision>][:<name>]` and refuses `part-of` and `depends-on` (exit 2, naming `--map` or `--blocked-by`). `--map` and `--blocked-by` take bare Handles (093 item 7).
   - `create`, `update`, `ticket create` and `ticket update` add `stale-pins` to their response as `at-doc`'s writes do (093 item 8).
   - `lint` returns `LintReport` through 092 item 2's helper: exit 5 with the report when there are errors. Its contract description says so (093 item 10).
   - `x-agent` on `ticket show`, `show`, `list` and `lint` only.
   - The name `ticket resolve` stays free for T-0039 (item 1).
6. **Cycles** (items 4, 5): a `depends-on` edge to a ticket or Map that closes a cycle is refused with exit 5, using `closesCycle` of an own `Readiness` instance whose `blockingRefs` adds a Map's tickets to its `depends-on` refs (as `task`'s `TaskReadiness`; `common` unchanged, 093 item 5); a ticket blocked by its own Map is such a cycle. A `depends-on` to any other type is refused with exit 5.
7. **History** (item 12): `create` and `ticket create` append `created`, `update` and `ticket update` append `updated <fields>`, with the author, the `rN` marker and, when set, the Run (093 item 3).

## Tests

Test-first (item 21, 093 item 14). In `common`: `BuiltInTypesTest`, renamed for fourteen types, with `map` and `ticket` owned by `at-roadmap`, `at-roadmap` among its `OWNERS`, and `part-of` and `amends` with their targets. Through `CliHarness` in a scratch Workspace, never the repo's own `roadmap/`, `docs/` or `tasks/`:

- `create`: skeleton, `MAP-0001` under `roadmap/map/`, History with `rN`, Destination required.
- `update --revision`: sections replaced, History kept, a stale revision exit 4, a reached Map exit 5.
- `ticket create`: `part-of` first, `--blocked-by`, `--ref`, `--ref derives-from=SPEC-0001@1` keeping the pin, `--ref part-of=...` exit 2, `driver` required for `errand` and refused for the others, a reached Map exit 5.
- `ticket update`: an open-only field on a claimed ticket exit 5, `--blocked-by` replacing the set, `--blocked-by ""` clearing it, `""` beside a Handle exit 2, a status field exit 2, moving out of a reached Map.
- Cycles refused with exit 5: direct, transitive, through a Map, on its own Map; `depends-on` to an ADR exit 5.
- `show` with generated Decisions so far and ruled-out lines from fixture files carrying `gist` and `reason`, nothing of it written to the file; `ticket show` with a computed "Amended by" line and one left out because the body names it; `show` and `ticket show` on the other type exit 2.
- `list` with `--type`, `--map` and `--filter`, and a `withdrawn` ticket hidden without `--all`.
- `resolve`: found, missing, a mixed batch, with `revision` in the answer.
- `stale-pins` in the response of a ticket write whose pinned Spec was revised.
- `lint`:
  - each rule of the `StorePolicy`
  - a stale pin warning in an `open` ticket and silent in a `resolved` one
  - a ref to a missing ADR through the stand-in owner
  - a clean store
  - errors exiting 5 with the report on stdout, and its `--format md` `reindex`; the startup contract check; `--format md` of every command.
- `task` and `doc` stay green with their tests unchanged; in the assembly, `OwnersInstalledTest` with `at-roadmap`, and `dist/bin/at-roadmap` exists.

## Documents

Once `mvn verify` is green, write the ADR "Deciding is kept apart from implementing" with `at-doc` (item 20): 047 items 1-3 (the three roles, the own store `roadmap/` with its own index, reuse through `common`) and that no blocking edge points into the Task List (implementation waits as an `errand`, feedback goes through Blockers); refs `derives-from` T-0038, `depends-on` ADR-0007 and ADR-0008. Submit it before `finish`. Add the `roadmap` Tool with `at-roadmap` to the Tools table of `architecture/README.md` (P2 review finding 17) and to "The Tools so far" in `tools/CLAUDE.md`.

## History

- 2026-11-23T11:12:13.840818600Z agent:meta — created
- 2026-11-24T14:47:17.752143300Z agent:meta — updated description, inputs, outputs
- 2026-11-24T14:52:21.827679100Z agent:meta — updated description, inputs
- 2026-11-24T14:57:50.528713400Z agent:meta — updated depends-on
- 2026-11-26T06:58:50.459739700Z r5 agent:meta — updated description, depends-on, inputs, outputs
- 2026-11-26T07:51:02.695724000Z r6 agent:coder [open → in-progress] — started
- 2026-11-26T08:04:04.424508800Z agent:coder — Types map and ticket with skeletons, the roadmap module (contract, policy, Maps, Tickets, Blocking, Checks) and its CLI tests; 54 roadmap tests green.
- 2026-11-26T08:12:15.640024200Z r7 agent:coder [in-progress → in-review] — finished: Built the roadmap Tool (at-roadmap) with the map and ticket types, its store, contract, StorePolicy, cycle check and CLI tests, wired it into the build and the owners' tests, and wrote ADR-0009; reviewers should also look at: template now takes roadmap as a test dependency too (it loads the types), ticket update --ref replaces the other refs keeping a re-given ref's Pin, changing an errand's kind drops its driver, and the hand edit of a frozen ticket is linted but not tested until T-0039 can write one.; waiting for review
- 2026-11-26T08:13:57.937959300Z r8 human:tsbo [in-review → done] — approved in REVIEW-0049
