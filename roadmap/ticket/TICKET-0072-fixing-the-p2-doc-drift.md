---
id: TICKET-01M8EGSPYGC5V30S9Z4PC9RE1T
handle: TICKET-0072
type: ticket
title: Fixing the P2 doc drift
status: resolved
revision: 1
created: 2026-11-27T12:48:31.696523900Z
updated: 2026-11-27T12:48:31.696523900Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYGYR7CQT38WEVJJ6WQ
    rel: depends-on
    handle: TICKET-0070
  - id: TICKET-01M8EGSPYGG6D3ZD029S9VXY14
    rel: depends-on
    handle: TICKET-0071
  - id: TICKET-01M8EGSPYCJZY0W9HH947GYKBW
    rel: amends
    handle: TICKET-0053
kind: grilling
gist: 'T-0031 fixes review findings 11, 12, 13, 15, 16 without code: the phase file
  states the layered-`vars` render rule, which commands take `--filter` and `fields:`/`print:`
  and which flags stay, three Executables with `at-review` lacking `import`, and the
  Review Report lint rules; `at-review show` takes no `--filter`; `CONTEXT.md` gains
  "Self-hosting Workspace"; the README layout shows `prompts/[<role>/]`, `_partials/`
  and the body skeletons.'
resolved: 2026-11-27T12:48:31.617150900Z
---
# Fixing the P2 doc drift

## Question

Detailing T-0031: the [P2 review](../../architecture/roadmap/reviews/phase-2-review.md) proposes to fix its drift findings 11, 12, 13, 15 and 16 in one docs Task. Open: what exactly the phase file, `CONTEXT.md` and `architecture/README.md` say instead, where the review names only the drift; whether neighbouring lines (Done when 10) belong to the Task; and how the p2 Group's rules for code apply to a Task without code.

Facts found while detailing: [The review Executable](TICKET-0053-the-review-executable.md) item 3 gives `at-review show` a `--filter`, [Filter Expressions](TICKET-0049-filter-expressions.md) item 7 gives no `show` one, and the doc contract follows 049. Beyond 049 item 7's list, `at-task graph`, `at-doc graph` and `at-review list` take `--filter` too.

## Resolution

Decided by the human while detailing P2 Task T-0031. Amends [The review Executable](TICKET-0053-the-review-executable.md) (item 3). No new decision on behaviour: the phase file, `CONTEXT.md` and `architecture/README.md` are brought in line with the tickets and the code. Adds the term "Self-hosting Workspace" to `CONTEXT.md`, no ADR.

1. **One Task, no code**: T-0031 fixes findings 11, 12, 13, 15 and 16 on branch `p2/doc-drift`, one commit per finding, and also Done when 3 and 10 of the phase file. It leaves untouched the map lines (finding 14, accepted), the Tools table and `plugins/` in `architecture/README.md` (17, 18, deferred to P2b), "Snapshot" and "effective schema" (21, deferred to P2b) and the "Decision:" lines of the review file (T-0029 records the outcomes). Since no code changes, the Group's test-first, CliHarness, `--format md` and `mvn verify` rules do not apply; the worker checks instead that every relative link it writes resolves. It names the facts below in the phase file's own style, linking the tickets, and adds a link to this ticket where it rewrites.
2. **Deliverable 6, the render rule** (finding 11): `at-task` builds `vars` in layers (iteration, Task, Group, then workspace config and Brief) and fetches the Brief only for a key no higher layer holds, or when the `vars` are listed or printed; `list`, `lint`, `progress` and `ready` need no Brief. `at-template render` always fetches the Brief, once per render, with or without `--task` ([Refinements to handing Document reads to at-doc](TICKET-0039-refinements-to-handing-document-reads-to.md) items 1–2, [Templates from stdin and overrides in at-template render](TICKET-0064-templates-from-stdin-and-overrides-in-at.md) item 8). This replaces "A render starts `at-doc` only when its template uses a `vars` key that only the Brief or the workspace config holds."
3. **Deliverable 10 and Done when 10, filters and formats** (finding 12):
   - `--filter` is on `at-task list`, `at-task group list`, `at-task graph`, `at-doc find`, `at-doc list`, `at-doc graph`, `at-spec list` and `at-review list`; `show`, `next` and `ready` take none.
   - It replaced `--status`, `--group`, `--label` on `at-task list`, `--status` on `at-task group list`, and `--status`, `--where` on `at-doc find`, `at-doc list` and `at-spec list`.
   - These stay: `--type`, `--ref-to`, `--ref-from`, `--rel`, `--covers`, `--grep`, `--fields`, `--limit`, `--offset`, `--all`, and `redo`'s `--group`/`--status`, an action, not a query ([Filter Expressions](TICKET-0049-filter-expressions.md) item 7, [Output fields and Print Templates](TICKET-0050-output-fields-and-print-templates.md) item 9).
   - `--format fields:` and `print:` are on the list and show commands only: `at-task list`, `ready`, `show`, `next`, `group list`, `group show`; `at-doc find`, `list`, `show`; `at-spec list`, `show`; `at-review list`, `show` (050 item 8, `x-cli-objects`).
   - Done when 10 says "`--status`, `--group`, `--label` and `--where` are gone from the query commands" instead of "the old filter flags are gone".
4. **Deliverables 2, 4, 5 and Done when 3, three Executables** (finding 13):
   - Deliverable 2: `at-spec` and `at-review` each offer `show` and `list` for their own types.
   - Deliverable 4: `at-spec lint` and `at-review lint` for their own types, and the two lint rules of the Review Report: exactly one `reviews` ref, to a Task (053 item 6); one open Review Report per Task: of two in `draft` or `review` with a `reviews` ref to the same Task, the newer (later `created`, then higher Handle) gets the error; approved and superseded reports do not count, and the reports of one `supersedes` chain count as one ([Expressive Executables for humans](TICKET-0054-expressive-executables-for-humans.md) item 4, [Detailing the human Frontends](TICKET-0065-detailing-the-human-frontends.md) item 4 and its amendment).
   - Deliverable 5: `import` is in `at-doc` and `at-spec`; `at-review` has none (053 item 3).
   - Done when 3: the write and lifecycle commands work in all three Executables (`at-review` without `import`).
5. **`at-review show` takes no `--filter`**: as 049 item 7 decides for every `show` and the contract does; 053 item 3 is amended. The phase file follows the contract.
6. **`CONTEXT.md`** (finding 15), verbatim:
   - **Workspace**: "The directory holding everything for one Transformation — legacy sources, Transformation Plan, documents, tasks, generated code. Usually a directory of its own; the Self-hosting Workspace is the framework repository itself." _Avoid_ stays.
   - **Self-hosting Workspace** (new, after Workspace): "The framework repository's root as its own `creation` Workspace: the framework's own Transformation, tracked as Tasks and Documents with the framework's Tools." _Avoid_: repo Workspace, framework Workspace.
7. **`architecture/README.md` layout** (finding 16), verbatim:
   - `prompts/[<role>/]<name>.md   Prompt Templates (content, not code); _partials/ holds the shared partials`
   - `types/                  Document Type schemas: document, defs, <type>, <type>.ext-<name>, finding.kind-<name>; body skeletons <type>[.<variant>].body.md`
8. **Outputs of T-0031**: the phase file, `CONTEXT.md` and `architecture/README.md`, each by `path`.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/072-fixing-the-p2-doc-drift.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.620319000Z r1 agent:author — imported
