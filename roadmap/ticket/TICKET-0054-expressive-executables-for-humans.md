---
id: TICKET-01M8EGSPYCSMXNK9659EFV1JZS
handle: TICKET-0054
type: ticket
title: Expressive Executables for humans
status: resolved
revision: 1
created: 2026-11-27T12:48:31.692735100Z
updated: 2026-11-27T12:48:31.692735100Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY6C5RK4WT7VBPG1XJY
    rel: depends-on
    handle: TICKET-0023
  - id: TICKET-01M8EGSPYCMMACGB23PARJZ2N6
    rel: depends-on
    handle: TICKET-0045
  - id: TICKET-01M8EGSPYCJZY0W9HH947GYKBW
    rel: depends-on
    handle: TICKET-0053
  - id: TICKET-01M8EGSPY6C5RK4WT7VBPG1XJY
    rel: amends
    handle: TICKET-0023
  - id: TICKET-01M8EGSPY7DDFZ27ATSZQRN9QW
    rel: amends
    handle: TICKET-0030
  - id: TICKET-01M8EGSPYB80XZ3Q00V1P4MNA8
    rel: amends
    handle: TICKET-0042
  - id: TICKET-01M8EGSPYCMMACGB23PARJZ2N6
    rel: amends
    handle: TICKET-0045
  - id: TICKET-01M8EGSPYCJZY0W9HH947GYKBW
    rel: amends
    handle: TICKET-0053
kind: grilling
gist: 'a split of an Executable pays off when it brings vocabulary of its own; Agents
  use the generic `at-doc`, which writes every type of the doc store, and humans the
  Frontends `at-spec` and `at-review` (no Agent Commands; they refuse types outside
  their subset, naming the covering Frontend and `at-doc`); "one open Review Report
  per Task" becomes a lint error; `at-task review submit` names `at-doc submit` again;
  built as T-0027. Open: `at-finding` (055) and Frontends for Agents (056).'
resolved: 2026-11-27T12:48:31.612000100Z
---
# Expressive Executables for humans

## Question

The human asked whether an `at-finding`, analogous to `at-spec`, makes sense, and added a general consideration: splitting Executables off `at-doc` makes implicit semantics explicit and the toolset more expressive. That clearly helps humans; whether it helps AI is open. [The review Executable](TICKET-0053-the-review-executable.md) had just kept `finding` with `at-doc`, and [Spec/ADR tool and document store](TICKET-0023-spec-adr-tool-and-document-store.md) (item 3) splits the writes strictly by Document Type, so `at-doc` refuses specs, ADRs and Review Reports and an Agent has to learn every Executable that owns a type it writes.

To settle: when a split pays off, whether Agents and humans use the same Executables, what becomes of the refusals, and how `at-finding` and the open question about AI are recorded.

## Resolution

> Amended by [Detailing the human Frontends](TICKET-0065-detailing-the-human-frontends.md): the refusal form of item 3 holds on every path (create, import, show, `list --type`, lint) and for types other Tools own (naming only that Executable); the lint rule of item 4 marks the later `created` (then the higher Handle) and `at-review create` keeps its exit-4 refusal; `at-doc create --type review-report` is generic and `at-doc submit` does not link.

Grilled with the human. Amends [Spec/ADR tool and document store](TICKET-0023-spec-adr-tool-and-document-store.md) (items 3 and 8: `at-doc` writes every type of the store, the other Executables of the `doc` Tool are Frontends without Agent Commands), [Moving the ADRs into docs/](TICKET-0045-moving-the-adrs-into-docs.md) (Agents write ADRs through `at-doc`), [The review Executable](TICKET-0053-the-review-executable.md) (items 2, 3 and 8) and, through it, the hint of [Submitting a Review Report](TICKET-0030-submitting-a-review-report.md) and [Refusing an unsubmitted Review Report](TICKET-0042-refusing-an-unsubmitted-review-report.md). Term added to `CONTEXT.md`: Frontend. No ADR: [ADR 0005](../../docs/adr/ADR-0005-a-tool-may-expose-several-executables-ea.md)'s mechanism (tag-selected subsets of one contract) stands.

1. **Criterion**: splitting an Executable off is justified when it makes the toolset more expressive, i.e. when it brings vocabulary of its own: commands, flags or checks that only make sense in that context (`at-review create --task --verdict`, a `submit` that links). A split that only renames commands does not count. Building such a split may still be put late in the plan; the criterion says whether, not when. Recorded in VISION.md "Named after the task".
2. **Two audiences**: Agents use the generic `at-doc` (and `at-task`); humans get the expressive set. The other Executables of the `doc` Tool are **Frontends**: each covers a subset of `at-doc`'s Document Types over the same store and use cases, in the vocabulary of one context. `at-spec` and `at-review` are Frontends; they carry no Agent Commands (no `x-agent`), so Agent Prompts name only `at-doc` and `at-task`.
3. **Scope and refusals**: each Executable of the `doc` Tool reads and writes the types in its scope. `at-doc`'s scope is the whole store: it writes `spec`, `adr` and `review-report` too. A Frontend refuses a type outside its subset (exit 2), naming the Frontend whose subset contains it, if there is one, and `at-doc` as the generic path, e.g. `SPEC-0001 is a spec, which at-review does not cover. Use at-spec submit SPEC-0001, or at-doc submit SPEC-0001.` `at-doc` refuses only the types other Tools own (`task`, `group`, `set`, `loop` for `at-task`, `run` for the prompt-runner), naming that Executable, as before.
4. **Checks belong to the type**, so the generic path cannot bypass them: "one open Review Report per Task" becomes a lint error (two Review Reports in `draft` or `review` with a `reviews` ref to the same Task; an error on the newer one), which refuses `submit` and `approve` as every lint error does; "exactly one `reviews` ref, to a Task" stays a lint rule. "The Task is in review" at `create` needs `at-task` and stays an `at-review` convenience; on the generic path `at-task review submit` checks it.
5. **The hint** of `at-task review submit` for a draft names `at-doc submit <R> --revision n` again: the one who reads it is an Agent on the generic path. `at-review submit` never hits it, since it submits first.
6. **Writing ADRs**: an Agent writes an ADR with `at-doc create --type adr`, `at-doc revise` and `at-doc submit`; the human approves with `at-spec approve` (or `at-doc approve`). `architecture/CLAUDE.md` says so.
7. **Building it**: a new outline Task in Group `p2` (T-0027), detailed with "Detail T-0027" before it is worked on; T-0008 and T-0010 depend on it.
8. **Open, each in its own ticket**: [A Finding Executable](TICKET-0055-a-finding-executable.md), decided by the criterion of item 1 when Finding-specific operations are designed (P3 Quality check, P7 merge); [Specialised Executables for Agents](TICKET-0056-specialised-executables-for-agents.md), whether Frontends should carry Agent Commands after all, decided after research and experiments in P3.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/054-expressive-executables-for-humans.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.614512700Z r1 agent:author — imported
