---
id: TICKET-01M8EGSPYGVX95VFV2PJJF58TP
handle: TICKET-0084
type: ticket
title: Detailing the roadmap store
status: resolved
revision: 1
created: 2026-11-27T12:48:31.696523900Z
updated: 2026-11-27T12:48:31.696523900Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYFX2SFR0KW57AH75GE
    rel: depends-on
    handle: TICKET-0059
  - id: TICKET-01M8EGSPYGBQKFQ089X810NDTJ
    rel: depends-on
    handle: TICKET-0082
  - id: TICKET-01M8EGSPYFX2SFR0KW57AH75GE
    rel: amends
    handle: TICKET-0059
kind: grilling
gist: 'T-0038: the Map''s type is `map` under `roadmap/map/`; History and body skeletons
  move into `common`; `ticket resolve` writes a Resolution, `resolve` stays the leaf;
  `depends-on` only to tickets and Maps, a Map depending on its tickets for the cycle
  check; body text and refs through flags (`--destination`, `--question`, `--map`,
  `--blocked-by`, `--ref`); `ticket update` open-only for title, Question, Map, kind
  and driver; `driver` only for `errand`; `ticket show` computes "Amended by"; schemas
  complete for the whole contract; a reached Map takes no tickets; ADR "Deciding is
  kept apart from implementing".'
resolved: 2026-11-27T12:48:31.622344600Z
---
# Detailing the roadmap store

## Question

Detailing T-0038, which builds the `roadmap` Tool, its store and `at-roadmap` as [The roadmap contract](TICKET-0059-the-roadmap-contract.md) items 1–9 decide. `common` offers the store (`DocumentStore`, `StorePolicy`), `TypeRegistry` with `x-rels`, `Readiness.closesCycle`, `Lease` and `References`, but neither History (`task.domain.History`) nor the body skeleton lookup (`doc`'s `Drafts`). 059 lists two operations named `resolve` (the ticket's Resolution and the batch leaf), names the Map's type `roadmap` but lays it out as `roadmap/map/`, and calls a cycle through a Map a deadlock although Maps carry no blocking edges. Open: those three points, the targets of `depends-on`, `amends` and "Amended by", `driver` on other kinds, how body text and refs reach the CLI, what `ticket update` may change when, `list` and `show`, History, installing the new owner, Agent Commands, the extent of the schemas, the `lint` rules, tickets in a reached Map, the ADR, the tests and the outputs.

## Resolution

> Amended by [Detailing the roadmap claiming commands](TICKET-0097-detailing-the-roadmap-claiming-commands.md): item 14: of T-0039's commands only `frontier` carries `x-agent`.

> Amended by [Shared pieces for the roadmap store](TICKET-0093-shared-pieces-for-the-roadmap-store.md): item 2: History is split into `common.domain.document.History` and `task`'s `TaskHistory`, and `BodySkeletons` is keyed by skeleton name; both are built by T-0056 before T-0038; item 4: `Readiness` stays as it is, `roadmap` builds its own instance; item 9: `--blocked-by ""` clears the set in `at-roadmap` only, `at-task` refuses it; item 11: `list` is built on `common`'s `Documents` (T-0057) with `--all`, hiding `withdrawn`; item 12: History lines carry `rN`; items 21 and 22: tests and outputs as 093 items 14 and 15.

Grilled with the human on 2026-11-24. Amends [The roadmap contract](TICKET-0059-the-roadmap-contract.md) (item 1: the Map's type is `map`; item 3: blocking edges never point into the Task List; item 4: the rels are declared in `ticket.schema.json`; item 5: a Map depends on its tickets for the cycle check; the Resolution of a ticket is written by `ticket resolve`, the name `resolve` stays the leaf operation). No new term. ADR: "Deciding is kept apart from implementing", as 059 has it (item 20).

1. **`ticket resolve`**: the Agent Command that writes a ticket's Resolution, `gist` and refs (059's `resolve`★, built by T-0039) is `ticket resolve`, beside `ticket create`, `update`, `show` and `withdraw`. `resolve` is the batch leaf operation every owner offers ([Moving shared machinery into common](TICKET-0058-moving-shared-machinery-into-common.md) item 5), called by `OwnerReferences` under that fixed name.
2. **History and body skeletons move into `common`**: `task`'s `History` (line format, `entries`, `changes`, `description`, `withDescription`, …) and `doc`'s lookup of `<type>.body.md` (Workspace types before the built-in ones, `{{.title}}` filled in) become classes of `common`; `task` and `doc` use them with unchanged behaviour.
3. **The type `map`**: the Map's Document Type is `map` (Handle `MAP-NNNN`), files under `roadmap/map/`, tickets under `roadmap/ticket/`, index `.agent-tools/index/roadmap.json`. "roadmap" names the Tool, the store and its index.
4. **Cycles through a Map**: for the cycle check only, a Map depends on its tickets (the inverse of `part-of`). A `depends-on` edge that closes a cycle over these edges is refused with exit 5, so a ticket blocked by its own Map is refused, and so is ticket A of Map M1 → M2 while ticket B of M2 → A. `Readiness.closesCycle` gets a `blockingRefs` function that returns a Map's tickets.
5. **No blocking edges into other stores**: a ticket's `depends-on` may point only at a `ticket` or a `map`; any other target is refused with exit 5 and is a `lint` error. An ADR, spec or Task is referenced with `derives-from` or `implements`; a ticket waiting on work in the Task List is an `errand` ([The Build Roadmap as Documents](TICKET-0047-the-build-roadmap-as-documents.md) item 14). A Task as a blocker would hide deadlocks across stores (a Task's Blocker naming the ticket is an edge in neither store) and would amend 058 item 2; it comes back as a ticket of its own if the test chart (T-0045) asks for it.
6. **`amends` and "Amended by"**: `ticket.schema.json` declares `amends` (targets `ticket`). `ticket show` prints one computed "Amended by" line per ticket that `amends` it, leaving out an amending ticket the body already links in a `> Amended by [..](..)` line ([Detailing P2b](TICKET-0076-detailing-p2b.md) item 11).
7. **`driver`**: required for `errand`, refused for the other kinds (exit 5 on write, an error in `lint`); `ticket show` and the JSON of later commands give the derived value (`research` → `agent`, `grilling` and `prototype` → `human`).
8. **Body text through flags**, each replacing its own section and keeping the History: `create --title --destination <text> [--notes <text>]` (Destination required); `update <MAP> --revision n [--title] [--destination] [--notes] [--not-yet-specified] [--out-of-scope]`; `ticket create --question <text>` (required) and `ticket update --question <text>`.
9. **Refs through flags**: `--map MAP-n` writes the `part-of` ref, first in `refs` (required on `ticket create`); `--blocked-by <Handle>` (repeatable) writes the `depends-on` refs, on `ticket update` replacing the whole set (`--blocked-by ""` clears it), as `at-task update --depends-on` does; `--ref <rel>=<Handle>` writes every other rel (`amends`, `derives-from`, …) and refuses `part-of` and `depends-on` (exit 2, naming the flag to use).
10. **`ticket update`**: `--title`, `--question`, `--map`, `--kind` and `--driver` only while the ticket is `open` (else exit 5); `--blocked-by` and `--ref` while it is `open` or `claimed`; a status or Tool-owned field is a usage error (exit 2, "kept by at-roadmap itself"); any change to a frozen ticket is refused (exit 5). `--revision` is required, as for `update`.
11. **`list` and `show`**: `list` works as `at-doc list` over both types, with `--type`, `--map MAP-n` (the tickets `part-of` it) and `--filter`, `x-cli-objects`; there is no `ticket list`. `show MAP-n` returns the Map with `## Decisions so far` generated between `## Notes` and `## Not yet specified`, and the ruled-out lines appended to `## Out of scope`, neither stored; no list of tickets (that is `list --map`, `frontier`, `graph`). `show` given a ticket and `ticket show` given a Map are usage errors (exit 2) naming the other command.
12. **History**: with the class of item 2, `create` and `ticket create` append `created`, `update` and `ticket update` append `updated <fields>`, with the author and, when set, the Run; the Map's History is written the same way.
13. **Installing the new owner**: once `types/map.schema.json` and `types/ticket.schema.json` name `x-owner: at-roadmap`, every Tool that loads types needs `at-roadmap` installed. `doc`, `task` and `prompt-runner` get `roadmap` as a test dependency; `roadmap` depends only on `common` and tests with a stand-in module for `at-doc`, `at-task` and `at-prompt-runner` (as `prompt-runner`'s `OtherOwnersModule`). `BuiltInTypesTest` and `OwnersInstalledTest` learn the two types and the owner.
14. **Agent Commands**: `x-agent` marks `ticket show`, `show`, `list` and `lint`; the writing commands stay unmarked until a Prompt Template needs them (the wayfinder skill is no Prompt Template and may call every command).
15. **Schemas for the whole contract now**: `ticket`: `status` `open | claimed | resolved | out-of-scope | withdrawn`, `kind` (required), `driver`, `gist`, `reason`, `claimed` (date-time, the Lease's start field), `resolved` (date-time), `lease-until`, `attempts`; `map`: `status` `active | reached`. T-0039 and T-0040 change code, not schemas.
16. **No `reached` field**: `reach` records the change only as a History line (`[active → reached]`, time and author); 059 item 9's Tool-owned fields stand.
17. **The rels in the type's own schema**: `ticket.schema.json` declares `"x-rels": {"part-of": {"targets": ["map"]}, "amends": {"targets": ["ticket"]}}`; 059 item 4's "Type Extension" means an extra rel, not a separate extension file.
18. **`lint` rules** of the `StorePolicy`, beyond 059 item 9 (`gist`, `reason`, `driver`, the `part-of` ref): a `depends-on` target that is no `ticket` or `map` is an error (item 5); a Map body lacking one of `## Destination`, `## Notes`, `## Not yet specified`, `## Out of scope`, or storing `## Decisions so far`, is a warning; a ticket body without `## Question` is a warning; an `open` ticket in a `reached` Map is a warning ("move it to an active Map or withdraw it").
19. **A reached Map takes no tickets**: `ticket create --map` and `ticket update --map` refuse a `reached` target Map (exit 5, "MAP-n is reached; open fog in a new Map"). Moving an open ticket out of a reached Map is allowed. While a Map is `active`, a ticket that needs a follow-up creates it in the same Map; resolving the last open ticket never reaches the Map.
20. **The ADR "Deciding is kept apart from implementing"**: 047 items 1–3 (the three roles, the own store `roadmap/` with its own index, reuse through `common`) and item 5's consequence (no blocking edges into the Task List; implementation waits as an `errand`, feedback goes through Blockers); refs `derives-from` T-0038, `depends-on` ADR-0007 and ADR-0008. Written with `at-doc` once `mvn verify` is green, submitted before `finish`.
21. **Tests**: in `common`, `HistoryTest` (moved from `task`), the skeleton lookup (Workspace before built-in, `{{.title}}`), `BuiltInTypesTest` (14 types, `map` and `ticket` owned by `at-roadmap`, `part-of` and `amends` with their targets). Through `CliHarness` in a scratch Workspace: `create` (skeleton, `MAP-0001` under `roadmap/map/`, History, Destination required); `update --revision` (sections replaced, History kept, stale revision exit 4, reached Map exit 5); `ticket create` (`part-of` first, `--blocked-by`, `--ref`, `--ref part-of=…` exit 2, `driver` required for `errand` and refused for the others, a reached Map exit 5); `ticket update` (an open-only field on a claimed ticket exit 5, `--blocked-by` replacing the set, a status field exit 2, moving out of a reached Map); cycles refused with exit 5 (direct, transitive, through a Map, on its own Map); `depends-on` to an ADR exit 5; `show` with generated Decisions so far and ruled-out lines from fixture files carrying `gist` and `reason`, nothing of it in the file; `ticket show` with a computed "Amended by" line and one left out because the body names it; `show` and `ticket show` on the other type exit 2; `list` with `--type`, `--map` and `--filter`; `resolve` (found, missing, a mixed batch); `lint` (each rule of item 18 and 059 item 9, a ref to a missing ADR through the stand-in owner, a clean store); `reindex`; the startup contract check; `--format md` of every command. `task` and `doc` stay green unchanged with `roadmap` as a test dependency; in the assembly, `OwnersInstalledTest` with `at-roadmap` and `dist/bin/at-roadmap`.
22. **Outputs of T-0038**: `tools/roadmap/src/main/resources/openapi.yaml`; `types/map.schema.json`, `types/ticket.schema.json`, `types/map.body.md`, `types/ticket.body.md`; the History class and the skeleton lookup in `common`; the ADR, `derives-from` the Task; `architecture/README.md` (the `roadmap` row of the Tools table); `tools/CLAUDE.md` ("The Tools so far"). T-0039's description names `ticket resolve`.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/084-detailing-the-roadmap-store.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.622344600Z r1 agent:author — imported
