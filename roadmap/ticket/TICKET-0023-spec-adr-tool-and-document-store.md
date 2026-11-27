---
id: TICKET-01M8EGSPY6C5RK4WT7VBPG1XJY
handle: TICKET-0023
type: ticket
title: Spec/ADR tool and document store
status: resolved
revision: 1
created: 2026-11-27T12:48:31.686585000Z
updated: 2026-11-27T12:48:31.686585000Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: grilling
gist: one `doc` Tool, Executables `at-spec` (spec, adr) and `at-doc` (other types)
  named after their task, each refusing the other's writes; reads and checks store-wide
  in `at-doc`; `create` + edit in file + `revise`; `submit`/`approve`/`rework`/`supersede`;
  `validate`/`lint`/`schema`; atomic per-Executable `import`; `at-task` reads through
  `at-doc`.
resolved: 2026-11-27T12:48:31.605967000Z
---
# Spec/ADR tool and document store

## Question

What exactly do the P2 Tools `at-doc` and `at-spec` offer, so the P2 outline can become deliverables with a "done when" list?

- The command set of `at-doc` beyond `find`/`show`/`list` ([Document queries](TICKET-0017-document-queries.md)): `create`/`update`/transitions, `lint`, `validate`, `reanchor`, `import`, `reindex`, and which are Agent Commands.
- What `lint` and `validate` each check, and how they report (including printing a type's effective schema, `stale-evidence`, kind mismatches of Findings).
- Whether `at-spec` is a second executable of the doc Tool ([ADR 0005](../../docs/adr/ADR-0005-a-tool-may-expose-several-executables-ea.md)) or a Tool of its own writing through `at-doc`.
- The spec and ADR templates: where they live, what sections they carry, how they are rendered.
- How `at-task` hands its document reads (inputs, Finding approval) over to the doc Tool.

Driven by the P2 Task T-0001 in the repo Workspace.

## Resolution

> Amended by [Fixing the P2 review findings](TICKET-0071-fixing-the-p2-review-findings.md): the Review Report has a second skeleton, `review-report.approved.body.md`, which `--verdict approved` picks; still only `{{.title}}` is substituted (item 6).

> Amended by [Naming the Finding Kind's schema in Prompts](TICKET-0066-naming-the-finding-kind-s-schema-in-prom.md): `schema` joins the Agent Commands of item 8 (its item 1).

> Amended by [Expressive Executables for humans](TICKET-0054-expressive-executables-for-humans.md): `at-doc` writes every type of the store; `at-spec` (and `at-review`) are Frontends over a subset of its types, without Agent Commands, and refuse types outside their subset naming the covering Frontend and `at-doc` (items 3 and 8).

> Amended by [The review Executable](TICKET-0053-the-review-executable.md): the `doc` Tool has a third Executable `at-review`, which writes `review-report`; `at-doc` no longer writes it (items 2 and 3).

> Amended by [Moving the ADRs into docs/](TICKET-0045-moving-the-adrs-into-docs.md): `import` copies, so `architecture/adr/` is deleted after a clean import; every active file's links are updated, closed tickets, done Tasks and Documents keep theirs; there are no hand-written specs (item 10).

> Amended by [Handing at-task's Document reads to at-doc](TICKET-0035-handing-at-task-s-document-reads-to-at-d.md): the port `Documents` runs one lazy `at-doc find` per invocation and filters it in `at-task`, `show` for bodies; `at-doc` is started as a child `java` process through a mechanism in `tools/common`; `finish` lints the Run's Findings with `at-doc lint`, approves them with `at-doc approve`, and writes the Task last (item 11).

> Amended by [Document lifecycle details](TICKET-0031-document-lifecycle-details.md): the index records each Document's written state, so `revise` without hand edits changes nothing and hand edits of Tool fields or frozen Documents are refused or linted (item 5); `approve` from `draft` or `review`, both `submit` and `approve` refused on lint errors; `supersede` on `draft`, `review` or `approved` with one open successor (item 7).

> Amended by [Checking Documents](TICKET-0029-checking-documents.md): `validate` is an Agent Command too (item 8); `lint` resolves refs only to the doc store's own types and checks refs to Tasks, Groups, Sets, Loops and Runs by form (item 9).

Grilled with the human. Term added to `CONTEXT.md`: Executable. No ADR: [ADR 0005](../../docs/adr/ADR-0005-a-tool-may-expose-several-executables-ea.md)'s mechanism stands; its closing "case by case" is replaced by the principle in 1. The deliverables and "done when" are in [phase-2-specs-and-documents.md](../../architecture/roadmap/phase-2-specs-and-documents.md).

1. **Principle (all Tools)**: an Executable is named after the task it serves (you write specs with `at-spec`, documentation with `at-doc`). It offers only the operations that task needs, enforces that context's internal consistency and refuses work belonging to another Executable's context. Recorded in VISION.md.
2. **One `doc` Tool, two Executables** over one store, tag-selected per ADR 0005, with their own operations (e.g. `/specs/...`) over shared use cases. `at-spec` writes `spec` and `adr`; `at-doc` writes `brief`, `analysis`, `transformation-plan`, `review-report`, `finding`. No separate planning Executable for now; one can be added later over the same store.
3. **Writes are strictly split**: `create`, `revise`, `submit`, `approve`, `rework`, `supersede`, `reanchor`, `import` exist in both Executables, each only for its own types; a foreign type is refused (exit 2, naming the right Executable).
4. **Reading and checking are store-wide in `at-doc`**: `find`, `show`, `list` (incl. specs and ADRs), `lint`, `validate`, `schema`, `reindex`. `at-spec` has `show`, `list`, `lint` for its own types.
5. **Writing a Document**: `create` writes identity, Handle, frontmatter and a body skeleton and returns the `path`; drafts are edited in the file. `revise --revision n` records hand edits as a new revision (validate, normalise, hash, link definitions, `revision`++); every Tool write folds pending hand edits in the same way. `revision` is raised only by Tool writes.
6. **Body skeletons**: static `dist/types/<type>.body.md`, overridable in `<ws>/.agent-tools/types/`, only `{{.title}}` substituted (no dependency on the template Tool). `adr`: the house format; `spec`: Purpose, Scope, Interface, Behaviour, Acceptance criteria. Other types get one when needed.
7. **Lifecycle**: `submit` (draft→review, refused on lint errors), `approve`, `rework` (review→draft), `supersede <Handle>` (new draft with `supersedes` ref and the old body; the old one becomes `superseded` only when the new one is approved). All with `--revision`. No role checks in the doc Tool; review gates stay in `at-task`.
8. **Agent Commands**: `find`, `show`, `lint`, `create`, `revise`, `submit`, `reanchor`. Not `approve`, `rework`, `supersede`.
9. **Checks**: `validate <file|Handle>…` = effective schema only, also for files outside the store; `lint [<Handle>…]` = all checks (refs, link names, `stale-evidence`, unnormalised Handles, Finding Kinds, duplicate Handles, evidence paths pointing at Documents) with a severity per issue, exit 5 on errors; `schema <type>` prints the effective schema as its own command.
10. **Import**: per Executable for its own types; atomic, a source with a foreign type is refused as a whole (exit 2, listing the files). Hand-written ADRs are **moved** with `at-spec import architecture/adr`; links in VISION, README and phase files are updated in the same change, closed tickets keep theirs.
11. **`at-task` handover**: a port `Documents` in `at-task`, its adapter runs `at-doc` (`find`, `show`, `approve`) as a child process; `at-task` stops reading `docs/` through `DocumentStore`.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/023-spec-adr-tool-and-document-store.md, assignee: agent:meta
- 2026-11-27T12:48:31.605967000Z r1 agent:author — imported
