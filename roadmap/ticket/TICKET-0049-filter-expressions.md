---
id: TICKET-01M8EGSPYCA78SWKQ8HQY8DPT5
handle: TICKET-0049
type: ticket
title: Filter Expressions
status: resolved
revision: 1
created: 2026-11-27T12:48:31.692735100Z
updated: 2026-11-27T12:48:31.692735100Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY19G1NDKP9Y44GX52Y
    rel: depends-on
    handle: TICKET-0004
  - id: TICKET-01M8EGSPY49VVH9Q5KEFKVMPXJ
    rel: depends-on
    handle: TICKET-0017
  - id: TICKET-01M8EGSPY6XP6032AV7AVC3RTJ
    rel: depends-on
    handle: TICKET-0024
  - id: TICKET-01M8EGSPY7FJ1C7VRJSTBTTE15
    rel: depends-on
    handle: TICKET-0027
  - id: TICKET-01M8EGSPYCF1KSTWN9BE9F96DS
    rel: depends-on
    handle: TICKET-0048
  - id: TICKET-01M8EGSPY19G1NDKP9Y44GX52Y
    rel: amends
    handle: TICKET-0004
  - id: TICKET-01M8EGSPY1J6GFH9ZEFGKX4NDA
    rel: amends
    handle: TICKET-0007
  - id: TICKET-01M8EGSPY49VVH9Q5KEFKVMPXJ
    rel: amends
    handle: TICKET-0017
  - id: TICKET-01M8EGSPY6XP6032AV7AVC3RTJ
    rel: amends
    handle: TICKET-0024
  - id: TICKET-01M8EGSPY7FJ1C7VRJSTBTTE15
    rel: amends
    handle: TICKET-0027
kind: grilling
gist: '`--filter ''<expr>''` (and, or, not, parentheses; `= != ~ < <= > >=`, `exists()`;
  durations compare age, enums their schema order) over scalar fields, lists of scalars
  and dot paths, plus the Virtual Fields `description`, `state`, `path`, `mtime`,
  `ctime`, `ftime`; replaces `--status`, `--group`, `--label`, `--where`; `--type`
  repeatable; `superseded` only with `--all`; `x-cli-values` lists runtime values
  in `--help` (T-0021).'
resolved: 2026-11-27T12:48:31.612000100Z
---
# Filter Expressions

## Question

[Query, output and graph enhancements in P2](TICKET-0048-query-output-and-graph-enhancements-in-p.md) makes T-0021 replace the filter flags of `at-task`, `at-doc` and `at-spec` with an expression in the manner of GNU `find`, and settle the field model that T-0022 to T-0025 build on. How is the expression passed under [OpenAPI to CLI mapping](TICKET-0004-openapi-to-cli-mapping.md), what can it address, how does it compare values, which flags stay, and how does an Agent learn the fields?

## Resolution

> Amended by [Drafts and Consult Levels](TICKET-0080-drafts-and-consult-levels.md): the Virtual Field `state` ranks `draft` first; `awaiting-approval` and `awaiting-human` share the rank of `in-progress`.

> Amended by [Listing and linting by name](TICKET-0078-listing-and-linting-by-name.md): `at-task list` leaves out `done` and `cancelled` entries unless `--all` is given; a `--filter` never brings them back, as for `superseded`.

> Amended by [Output fields and Print Templates](TICKET-0050-output-fields-and-print-templates.md): `--fields` stays (item 7); in a Print Template every field declared for the object's type is present, nil when absent.

Grilled with the human while detailing T-0021. Amends [Task model](TICKET-0007-task-model.md), [OpenAPI to CLI mapping](TICKET-0004-openapi-to-cli-mapping.md), [Document queries](TICKET-0017-document-queries.md), [Managing Groups](TICKET-0024-managing-groups.md) and [Limiting list output](TICKET-0027-limiting-list-output.md). Terms added to `CONTEXT.md`: Filter Expression, Virtual Field. No ADR; ADR-0002 is unchanged.

1. **Parameter**: `--filter '<expr>'`, a plain string query parameter, repeatable; several are combined with AND. HTTP and MCP get the same string. One parser in `common`.
2. **Syntax**:
   - Keywords `and`, `or`, `not`, parentheses `(` `)`. Precedence `not` > `and` > `or`. Two tests side by side without an operator are combined with AND, as in `find`.
   - A test is `field op value` with `=`, `!=`, `~` (glob, as `--where` today: `*`, `**`, `?`, `{a,b}`), `<`, `<=`, `>`, `>=`; or `exists(field)`.
   - A value is bare if it consists of `[A-Za-z0-9._:/*?-]` only, else quoted in single or double quotes. `and`, `or`, `not` are values only when quoted.
   - A syntax error is a usage error (exit 2) naming the position.
3. **Fields**:
   - Scalar fields and lists of scalars, named exactly as stored (kebab-case: `lease-until`, `min-status`). No aliases.
   - Dot paths reach into objects (`vars.phase`, `submitted.by`) and flatten lists of objects into lists of scalars (`refs.rel`, `items.key`, `evidence.path`), as `--where` did.
   - On a list, a test matches if any element matches.
   - A field must be declared in the effective schema (Type Extensions included) of a type in scope, else exit 2. Below the free-form objects `vars`, `defaults`, `iteration`, `enriched`, any name is accepted.
4. **Virtual Fields** (computed, never stored, addressed like stored fields):
   - `description`: the body without `## History` (Tasks and Groups; Documents have none).
   - `state`: the derived state of a Task (`ready`, `waiting`, `blocked`, or the stored status).
   - `path`: the file relative to the Workspace.
   - `mtime`, `ctime`: aliases of `updated` and `created`.
   - `ftime`: the file system modification time of the file (from the index), which also shows hand edits not yet recorded.
   `title` is an ordinary frontmatter field. Filter and `--format print:` (T-0022) use one data map per object with the same names at the top level; in a template a hyphenated name is read with `index . "lease-until"`.
5. **Comparisons**, by the schema type of the field:
   - `integer`, `number`: numerically.
   - Timestamps: chronologically against a timestamp (a date alone means 00:00 UTC). Against a duration (a number plus `s`, `m`, `h`, `d` or `w`, no space: `30m`, `1d`, `2w`) the age (now minus the timestamp) is compared: `mtime < 1d` is modified less than a day ago, `created > 2w` more than two weeks ago.
   - Enums: by the order of their values in the schema (Task status `open` < `in-progress` < `in-review` < `done` < `cancelled`; lifecycle `draft` < `review` < `approved` < `superseded`; Group `enabled` < `disabled`; likewise `role`, `verdict`, `kind`, …). For `state`, `waiting`, `ready` and `blocked` share the rank of `open`.
   - Ordering a field that has no order (a free string) is exit 2.
   - Each object is compared against its own type. An object whose type does not know the value (or has no enum for the field, like a Loop's status) does not match. A value that no type in scope knows is exit 2, for `=` and `!=` too.
6. **Absent fields**: a test on an absent field is false, except `!=`, which is true; `exists(field)` is false. `field != v` is exactly `not field = v`; on a list it means no element equals `v`.
7. **Reach**: `--filter` replaces
   - `--status`, `--group`, `--label` on `at-task list`;
   - `--status` on `at-task group list`;
   - `--status` and `--where` on `at-doc find`, `at-doc list` and `at-spec list`.

   `show`, `next` and `ready` get no filter. These stay: `--type` (repeatable from now on; it picks the types in scope and so the schemas fields are checked against, and is not part of the expression), `--ref-to`, `--ref-from`, `--rel`, `--covers`, `--grep` (combined with the expression by AND), `--fields` (until T-0022 settles `--format fields:`), `--limit`, `--offset`, and `redo`'s `--group`/`--status` (an action, not a query).
8. **Default status**: `superseded` Documents stay hidden unless `--all` is given; the expression never changes the default.
9. **Group headings** in `at-task list`: a Group is shown only if at least one of its entries (Tasks, Sets, Loops) matches; the exception "unless `--group` names it" is dropped.
10. **Help**:
    - Every option with an enum in the contract lists its values (generic, every Tool; already true for flags derived from enum schemas, now also for repeatable and query parameters).
    - A new generic extension `x-cli-values: <name>` on a parameter lets the Tool supply the values at runtime. `--type` lists the built-in types and, when a Workspace is found, its own types. `--filter` lists the syntax, the operators, the Virtual Fields and the fields of each type in scope with their values. Without a Workspace, only the built-in values are shown.
11. **Migration**: no deprecation period; the old flags are gone. The in-process call of `at-task`'s `AtDocDocuments` passes a filter. Live docs (`CLAUDE.md`, `tools/CLAUDE.md`, Task descriptions still open) and tests use `--filter`; closed tickets and done Tasks keep their text.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/049-filter-expressions.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.612000100Z r1 agent:author — imported
