---
id: 029
title: Checking Documents
labels: [wayfinder:grilling]
status: closed
assignee: Thomas Brunko
blocked_by: []
---

## Question

Gaps found while building `lint`, `validate`, `schema` and `reanchor` (P2 Task T-0003):

- [Spec/ADR tool and document store](023-spec-adr-tool-and-document-store.md) gives `lint [<Handle>…]` and `validate <file|Handle>…`, but [OpenAPI to CLI mapping](004-openapi-cli-mapping.md) maps only path parameters to positionals, one each. How does a command take any number of positional arguments, or none?
- `lint` checks that refs resolve. The doc store holds `docs/<type>/` only; refs to Tasks (e.g. a review report's `reviews`) point into `at-task`'s Documents. How are those checked?
- [Structured Findings](019-structured-findings.md) calls `at-doc validate <Handle>` an Agent Command; Spec/ADR tool and document store and the P2 phase file do not list it among the Agent Commands. Which holds?
- `schema <type>` prints one type; `schema finding` names the Finding Kinds but not their item schemas, so an Agent cannot see which item fields its kind requires. (From the review of T-0003, [REVIEW-0005](../../../docs/review-report/REVIEW-0005-review-of-t-0003-build-lint-validate-schem.md).)
- With errors (exit 5), `lint` and `validate` report their issues as problem details on stderr, as JSON in every `--format` ([CLI conventions](005-cli-conventions.md)). Should `--format md` show them readably?

## Resolution

> Amended by [Errors as JSON, reports in the requested format](087-errors-as-json-reports-in-the-requested-format.md): the known gap of item 5 is closed; with errors `lint` and `validate` still exit 5, but print their issues as the response in the requested format.

> Amended by [Detailing references across stores](082-detailing-references-across-stores.md): the "Not decided" note is settled: a Workspace type belongs to `at-doc` and may name no other owner (item 3).

> Amended by [Moving shared machinery into common](058-moving-shared-machinery-into-common.md): refs to other Tools' types are resolved through the owning Executable's `resolve`, and a missing target is an error; refs to a Stub Owner's types are reported as an info (items 4–8), no longer checked by form only (item 2).

> Amended by [Naming the Finding Kind's schema in Prompts](066-naming-the-finding-kind-s-schema-in-prompts.md): `schema` is an Agent Command too, so Prompts can name `at-doc schema finding --kind <kind>`; Agents check a Finding before `finish` with `at-doc lint`, the check `finish` runs (items 1 and 2).

Decided by the human while working on P2 Task T-0003. Amends OpenAPI to CLI mapping and Spec/ADR tool and document store. No new term, no ADR.

1. **`x-cli-rest`**: a generic extension on one query parameter with an array schema. It takes every positional after the path parameters instead of a flag; with `required: true` at least one. Help shows it as `<name>...` or `[<name>...]`. HTTP and MCP adapters see a plain array parameter. Contract checks reject it on any other parameter, and more than one per operation.
2. **Refs to other Tools' types** (`task`, `group`, `set`, `loop`, `run`) are checked by form only (a Document ID or Handle of a known type); the doc Tool does not read another Tool's Documents. Refs to the doc store's own types must resolve there. A ref whose prefix belongs to no type is an error.
3. **`validate` is an Agent Command**, as Structured Findings says: Agents check a Document or Finding before `finish`.
4. **`schema [<type>…] [--kind <name>]`**: without a type, all types; always `{types: […]}` in name order. `finding` lists its kinds (name, description, whether items are allowed, key pattern). `--kind`, only with `finding`, fixes `kind` and replaces `items` by the kind's closed item schema (with `x-key` and `x-merge`), or forbids items for a kind without them: the schema `validate` and `at-task finish` check against.
5. **Errors stay problem details on stderr**, JSON in every format. `--format md` shows the issue table only when there are no errors. Left as a known gap.

Not decided: which Executable writes a type a Workspace adds. For now the code (`Scope.owner`) gives every type other than `spec`, `adr` and at-task's and prompt-runner's types to `at-doc`, so Workspace types are written by `at-doc` and their refs must resolve in the doc store. To be settled when a Workspace first adds a type.
