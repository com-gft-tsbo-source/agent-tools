---
id: ADR-01M86SHF905RQ5RVHXME2C4YEZ
handle: ADR-0007
type: adr
title: One Handle namespace; refs resolved across stores through the owning Tool
status: approved
revision: 5
created: 2026-11-24T12:47:23.453865000Z
updated: 2026-11-24T12:54:23.424759800Z
author: agent:coder
refs:
  - id: T-01M841PEEBKY3TWK0J8TB8SQZK
    rel: derives-from
    handle: T-0037
  - id: ADR-01M86SNBT4XJ4ANC7AAGX6F0YT
    rel: depends-on
    handle: ADR-0008
submitted:
  by: agent:coder
  at: 2026-11-24T12:51:08.619554400Z
  revision: 4
approved:
  by: human:tsbo
  at: 2026-11-24T12:54:23.424759800Z
  revision: 5
---
# One Handle namespace; refs resolved across stores through the owning Tool

A Workspace has several Document stores: the doc store, the Task List and, from P2b on, the Roadmap. Their Documents refer to each other (a Finding derives from a Task, a Review Report reviews one, a Research Note derives from a ticket), and until now a ref into another store was checked by its form only, because no Tool reads another Tool's Documents.

We decided on one Handle namespace per Workspace, with every store answering for its own types:

- Each type's schema names the Executable that owns it, `x-owner`. A built-in type must carry it; a Workspace type without it belongs to `at-doc`, the only Executable that stores Workspace types; a Type Extension takes the owner of its base type. The Type Registry refuses on load a type whose owner is not installed. Each store scans, creates and numbers exactly the types its Tool owns, and the one registry keeps every prefix reserved Workspace-wide, so no registry of prefixes is needed besides it.
- Every Executable that owns types offers the batch operation `resolve`: given Handles or Document IDs, it answers per ref the Document ID, Handle, type, title and status, or that it is missing. It reads only its own index and calls no Tool, so it is a leaf operation and may be called while its Executable is already in the chain of calls (ADR 0008, the successor of ADR 0006).
- A `References` port in `common` resolves the refs of a Tool: those of its own types from its own index, the others grouped by owner, one `resolve` call per owner through `InvocationContext.call`.
- An owner whose Tool is not built yet is a Stub Owner: its `resolve` echoes a ref of its types with the form checked. `at-prompt-runner` is the Stub Owner of `run` until P3.
- A ref that resolves is written with its Document ID in `id` and the target's Handle in `handle`, which is informational; a ref given with an unknown target is refused. A Handle in `id` stays valid, since Handles are never changed or reused, so nothing is migrated: refs are normalised on writes that happen anyway, and `reindex` fills a missing `handle` into the index only. `lint` reports a missing target as an error, a `handle` that no longer names its target as a warning, and a Stub Owner's answer as an info.

We chose this because it keeps each Tool the only reader of its own store while letting every store check every ref. The owner is a fact about the type, so it belongs in the schema where the type is declared, not in a table in some Tool's code (the doc Tool's former list of other Tools' types). Asking the owner through its contract keeps the stores replaceable behind their contracts (ADR 0002, ADR 0008), and one call per owner keeps the cost of a `lint` over many Documents to a handful of in-process calls.

## Considered Options

- **Check refs into other stores by form only** (the former rule): no coupling between the stores, but a ref to a Task that does not exist lints clean, and the Roadmap's tickets, Research Notes and Findings would all point into the void unchecked.
- **Read the other stores' index files directly**: no calls, but every Tool would depend on every other Tool's index format and directory layout, which `common`'s neutral store exists to hide.
- **A shared Workspace-wide index of all Documents**: one lookup, but one file written by several Tools, with locking and a single point that every store change has to keep consistent.
- **Name the owning Tool instead of an Executable, or a Frontend** (`at-spec` for ADRs): the Frontends write the same store as `at-doc`, so naming them would make the owner mean "a writer" rather than "the store that keeps the type", and `References` would have to map Executables to Tools first.

## Consequences

- Every Tool that loads the types needs the owner of every type on its class path; its tests include the owners or stand-ins for them, and the assembly checks that `dist/lib` holds the owner of every built-in type.
- A new store (the roadmap Tool) declares `x-owner` for its types, offers `resolve`, and gets refs into and out of it checked without any change to the other Tools.
- A store's `lint` calls the other owners, so it fails when an owner's `resolve` fails; a missing owner is caught earlier, when the types load.
- Documents written before this change keep Handles in `id` and refs without `handle`; they lint clean and gain `handle` on their next write.
- The doc Tool reads the Task of a Review Report by the `handle` its `reviews` ref carries, so messages and its calls to `at-task` keep naming the Task by Handle.
