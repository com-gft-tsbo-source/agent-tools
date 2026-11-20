---
id: 072
title: Fixing the P2 doc drift
labels: [wayfinder:grilling]
status: closed
assignee: Thomas Brunko
blocked_by: [70, 71]
---

## Question

Detailing T-0031: the [P2 review](../reviews/phase-2-review.md) proposes to fix its drift findings 11, 12, 13, 15 and 16 in one docs Task. Open: what exactly the phase file, `CONTEXT.md` and `architecture/README.md` say instead, where the review names only the drift; whether neighbouring lines (Done when 10) belong to the Task; and how the p2 Group's rules for code apply to a Task without code.

Facts found while detailing: [The review Executable](053-the-review-executable.md) item 3 gives `at-review show` a `--filter`, [Filter Expressions](049-filter-expressions.md) item 7 gives no `show` one, and the doc contract follows 049. Beyond 049 item 7's list, `at-task graph`, `at-doc graph` and `at-review list` take `--filter` too.

## Resolution

Decided by the human while detailing P2 Task T-0031. Amends [The review Executable](053-the-review-executable.md) (item 3). No new decision on behaviour: the phase file, `CONTEXT.md` and `architecture/README.md` are brought in line with the tickets and the code. Adds the term "Self-hosting Workspace" to `CONTEXT.md`, no ADR.

1. **One Task, no code**: T-0031 fixes findings 11, 12, 13, 15 and 16 on branch `p2/doc-drift`, one commit per finding, and also Done when 3 and 10 of the phase file. It leaves untouched the map lines (finding 14, accepted), the Tools table and `plugins/` in `architecture/README.md` (17, 18, deferred to P2b), "Snapshot" and "effective schema" (21, deferred to P2b) and the "Decision:" lines of the review file (T-0029 records the outcomes). Since no code changes, the Group's test-first, CliHarness, `--format md` and `mvn verify` rules do not apply; the worker checks instead that every relative link it writes resolves. It names the facts below in the phase file's own style, linking the tickets, and adds a link to this ticket where it rewrites.
2. **Deliverable 6, the render rule** (finding 11): `at-task` builds `vars` in layers (iteration, Task, Group, then workspace config and Brief) and fetches the Brief only for a key no higher layer holds, or when the `vars` are listed or printed; `list`, `lint`, `progress` and `ready` need no Brief. `at-template render` always fetches the Brief, once per render, with or without `--task` ([Refinements to handing Document reads to at-doc](039-at-doc-handover-refinements.md) items 1–2, [Templates from stdin and overrides in at-template render](064-template-stdin-and-overrides.md) item 8). This replaces "A render starts `at-doc` only when its template uses a `vars` key that only the Brief or the workspace config holds."
3. **Deliverable 10 and Done when 10, filters and formats** (finding 12):
   - `--filter` is on `at-task list`, `at-task group list`, `at-task graph`, `at-doc find`, `at-doc list`, `at-doc graph`, `at-spec list` and `at-review list`; `show`, `next` and `ready` take none.
   - It replaced `--status`, `--group`, `--label` on `at-task list`, `--status` on `at-task group list`, and `--status`, `--where` on `at-doc find`, `at-doc list` and `at-spec list`.
   - These stay: `--type`, `--ref-to`, `--ref-from`, `--rel`, `--covers`, `--grep`, `--fields`, `--limit`, `--offset`, `--all`, and `redo`'s `--group`/`--status`, an action, not a query ([Filter Expressions](049-filter-expressions.md) item 7, [Output fields and Print Templates](050-output-fields-and-print-templates.md) item 9).
   - `--format fields:` and `print:` are on the list and show commands only: `at-task list`, `ready`, `show`, `next`, `group list`, `group show`; `at-doc find`, `list`, `show`; `at-spec list`, `show`; `at-review list`, `show` (050 item 8, `x-cli-objects`).
   - Done when 10 says "`--status`, `--group`, `--label` and `--where` are gone from the query commands" instead of "the old filter flags are gone".
4. **Deliverables 2, 4, 5 and Done when 3, three Executables** (finding 13):
   - Deliverable 2: `at-spec` and `at-review` each offer `show` and `list` for their own types.
   - Deliverable 4: `at-spec lint` and `at-review lint` for their own types, and the two lint rules of the Review Report: exactly one `reviews` ref, to a Task (053 item 6); one open Review Report per Task: of two in `draft` or `review` with a `reviews` ref to the same Task, the newer (later `created`, then higher Handle) gets the error; approved and superseded reports do not count, and the reports of one `supersedes` chain count as one ([Expressive Executables for humans](054-expressive-executables-for-humans.md) item 4, [Detailing the human Frontends](065-detailing-the-human-frontends.md) item 4 and its amendment).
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
