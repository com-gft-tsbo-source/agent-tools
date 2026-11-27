---
id: TICKET-01M8EGSPY1J6CBXDHV5HQZHCXN
handle: TICKET-0012
type: ticket
title: Sets and iteration
status: resolved
revision: 1
created: 2026-11-27T12:48:31.684018300Z
updated: 2026-11-27T12:48:31.684018300Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY16638QHX4D1S9DXSH
    rel: depends-on
    handle: TICKET-0011
  - id: TICKET-01M8EGSPY4KQ2M73ZQ5G8VFWCE
    rel: depends-on
    handle: TICKET-0015
  - id: TICKET-01M8EGSPY1J6GFH9ZEFGKX4NDA
    rel: amends
    handle: TICKET-0007
  - id: TICKET-01M8EGSPY16XJ103FQMB73YMTH
    rel: amends
    handle: TICKET-0008
  - id: TICKET-01M8EGSPY16638QHX4D1S9DXSH
    rel: amends
    handle: TICKET-0011
kind: grilling
gist: Sets (generators `command`/`task`/`template`/`list`/`outputs-of`; modes `static`/`positional`/`dynamic`)
  and Loops with inline, nestable steps expanded inside `next`; Command, Update and
  callable Tasks; `finding` Document Type; all commands allowed (accepted risk); Go
  templates everywhere ([ADR 0004](../../docs/adr/ADR-0004-go-text-template-as-the-single-template.md)).
resolved: 2026-11-27T12:48:31.603961400Z
---
# Sets and iteration

## Question

How does a large input (e.g. ~2000 source files, "all files related to table X") get processed in many small Tasks instead of one, so that token use per Run stays bounded and an interruption loses only one small Task?

The human proposes a **Set**: a defined collection of iterable objects, produced by a shell command (one object per line, e.g. `find . -type f -name '*.py'`) or by a prompt. The Set is an input dependency of the Tasks that iterate over it. To decide:

- Is the Set a Task type, a Document Type (`set`) produced by an ordinary "Set Task", or both? Given by [Group definitions and variables](TICKET-0014-group-definitions-and-variables.md): the Task List holds Groups and Tasks as typed entries in `<ws>/tasks/`; a Set definition could be another entry type there. Iteration items are available as `item`/`items`/`index`/`count` and override Group/Task `vars`.
- Producers: Tool command (e.g. `at-source-inventory`), shell command, prompt. Safety of shell producers, since Task definitions may be written by Agents exposed to prompt injection from Legacy Source (human approval, allowlist in the Workspace config?); which shell runs them on Windows vs POSIX; Review of prompt-produced Sets.
- Items: plain lines vs JSON Lines (structured items such as path, size, language); what the iterating template sees (`{{items}}`, `{{index}}`, `{{count}}`).
- Batching: fixed count vs token budget (needs size estimates per item).
- Expansion: when and by which command an iterating Task is expanded into instance Tasks; how this fits the decision for flat Tasks ([Task model](TICKET-0007-task-model.md)) — does the iterating Task run, become `done` with its instances, or remain a pure template?
- Reduce: how the results of all instances are consolidated (one Reduce Task, or a reduce tree when there are too many results for one Run); whether per-instance results need a lighter Document Type (e.g. `finding`).
- Superseded Sets: what happens to existing instances when a Set is produced again.
- Given by [Recovering from aborted Runs](TICKET-0013-recovering-from-aborted-runs.md): instances that write the same Document (`enrich`) or overlapping globs never run at the same time; parallel section contributions to one Document were rejected. Reduce via a shared enriched Document is therefore sequential.
- Given by [Templated Task definitions](TICKET-0011-templated-task-definitions.md): Task fields are rendered on read in a fixed order with iteration values available from step 1; instances can use `display` (e.g. "Table ORDERS: batch {{index}}/{{count}}"); `redo` reopens Tasks transitively.
- Interaction with stop the line ([ADR 0003](../../docs/adr/ADR-0003-a-single-open-blocker-stops-all-processi.md)) and Parallel Mode.

## Resolution

> Amended by [Outputs as a contract](TICKET-0041-outputs-as-a-contract.md): instances overlap when they name the same file or Document; output globs no longer exist.

> Amended by [Structured Findings](TICKET-0019-structured-findings.md): a `finding` has a required `kind` (Finding Kind, declared in `finding.kind-<name>.schema.json`) and carries its claims as frontmatter `items` with `key`, `confidence` and evidence names; outputs name the kind (`{type: finding, kind: …}`); built-in kind `note` for prose only.

Terms added to `CONTEXT.md`: Set, Generator, Loop, Instance Task, Command Task, Update Task, Finding. Research behind the engine choice: [Jinja2-compatible template engine for Java](TICKET-0015-jinja2-compatible-template-engine-for-ja.md). **Template language switched to Go templates** — [ADR 0004](../../docs/adr/ADR-0004-go-text-template-as-the-single-template.md).

### Template language
- **Go `text/template` everywhere** (Task/Set/Loop definitions and Prompt Templates), implemented in-house as a **complete** `text/template` implementation in `common/template`, with our own small function library (`eq`, `lt`, `and`, `or`, `not`, `index`, `len`, `hasPrefix`, `hasSuffix`, `lower`, `upper`, `join`, `default`, …). Templates can call only registered functions; `missingkey=error` is the default. JMustache leaves the Whitelist; the plan for a Jinja2 engine is dropped.
- Consequences for earlier decisions: namespaces are written `{{ .task.title }}`, `{{ .vars.table }}`; partials become `{{ template "…" . }}`; literal braces via `{{"{{"}}` or per-entry `delims`, `render: false` stays.

### Sets
1. A **Set** is an entry in the Task List (type `set`, Handle prefix `S`, e.g. `tasks/S-0003-orders-candidates.md`) that behaves like a Task (states, dependencies, Planned Order, Group, stop the line), with a **generator** instead of `role`/`template`. Items are frozen in a sidecar snapshot `tasks/S-0003-….items.<n>.jsonl`.
2. **Generators** (all definitions are templates):
   - `command` — a script handed to a shell (default `bash`, configurable as `task.shell`; working directory = Workspace root); output becomes items.
   - `task` — runs a Command Task **inside the current `at-task` process** with the full variable context (Group vars, enclosing Loop vars, Set vars); its stdout becomes items. Either written inline under `task:` or a reference to a Task marked `callable: true` (callable Tasks are never returned by `next`/`ready`). Only Command Tasks may be called.
   - `template` — a template expanded into lines, one value per line.
   - `list` — values written inline under `list:`.
   - `outputs-of: <Loop>` — the outputs of a Loop's instances as items (built in, no shell); used for reduce trees.
   - No `prompt` generator: Agents produce lists as reviewed Task outputs, which a Set then reads (e.g. `command: cat …`).
3. **Item format**: `format: lines | jsonl`. `lines` has `separator: newline | null` (`\0`, e.g. from `find -print0`) and yields `{value: …}`; `jsonl` yields objects. `\r\n` is always converted to `\n`. Optional `key` field (default `value`/`path`).
4. **Modes** (`mode`, default `positional`):
   - `static` — calculated exactly once, before the first Task of the Task List (on the first `next`). May use Workspace config, Brief and Group vars only; inside a Loop it is an error (exit 5); `generator: task` allowed.
   - `positional` — calculated once when `next` first passes its position.
   - `dynamic` — calculated again every time a Loop using it is expanded (for nested Loops: once per outer round, with that round's variables). Each calculation is its own snapshot; the Loop instance records which snapshot it used.
5. **Producing inside `next`**: success freezes the snapshot and `next` continues; failure (non-zero exit, missing variable) is a **Failed Run** (attempts, Blocker above the limit) and, by stop the line, `next` exits 10. Per-Set `timeout`. Run record holds generator, exit code, output hash.
6. **Safety**: every command is allowed — no allowlist, no approval step (pattern allowlists are trivially bypassed, e.g. `find … -exec`). **Accepted risk**: a command written by an Agent into a definition (e.g. after reading manipulated Legacy Source) runs without human review. Every command is recorded in full in its Run record and the History.

### Loops
7. A **Loop** is an entry (type `loop`, Handle prefix `L`) with **inline steps** under `do:`; a step can be a Task, a Set or a nested Loop.
   ```yaml
   type: loop
   for-each:
     set: S-0003
     as: file            # item variable name
     batch: 10           # optional; default: single items
     batch-as: files     # list of the batch's items: {{ index .files 0 }}
     index-as: n         # round counter, starting at 0
     filter: '{{ hasSuffix .file.path ".py" }}'   # or: {command: "test -f {{ .file.path }}"}
   do:
     - {title: …, role: analyst, template: module-analysis, outputs: [{type: finding}]}
     - type: loop
       for-each: {set: S-0004, as: table}
       do: [ … ]
   ```
   `.loop.count` is always available. `filter` keeps an item if the template renders `true` (trimmed), or if the filter command exits 0; anything else skips; a rendering error or command failure makes the Loop a Failed Run. Outer Loop variables are visible in nested Loops under their names.
8. **Expansion**: when `next` reaches a Loop, **all rounds are expanded at once** into Instance Tasks (each step its own file, `derives-from` the Loop, frozen `iteration` data in the frontmatter), placed in the Planned Order right after the Loop, ordered by round and step. Nested Loops and Sets inside a round become their own instance entries and are expanded/produced only when `next` reaches them, with that round's variables.
9. **Loop state** is derived from its instances (`open` until expanded, `in-progress` while any instance is unfinished, `done` when all are `done`/`cancelled`); a Loop never runs itself. Depending on a Loop means waiting for all its instances.

### Command, Update and reduce
10. **Command Task**: a Task with `command:` instead of `role`/`template`. It goes through the Orchestrator like any Task (`next` returns it); `at-prompt-runner` runs it with a new **exec adapter** (shell, same Run record, then `finish` or `release`). Exit 0 → normal `finish` (output checks, Review); non-zero → Failed Run. Called by a Set's `task` generator, it runs inside `at-task` instead.
11. **Update Task**: a Task with `update: S-…`; when `next` reaches it, the Set is recalculated inside `at-task` as a new snapshot. Allowed for `positional` and `dynamic` Sets (harmless for dynamic), an error for `static` Sets (exit 5). **Only Loops expanded afterwards** see the new items; existing instances stay — rewriting them is an explicit `redo`.
12. **Reduce**: a normal Task after the Loop with `depends-on` the Loop and input `{from: L-…, outputs: all}`. Reduce trees: a Set with `outputs-of: L-…` iterated by a second Loop with `batch: 20`, then a final Task.
13. **Finding**: new lightweight Document Type `finding` (`docs/finding/`), approved automatically on `finish`, no Review, used only as input for reduce Tasks.
14. **Re-producing a Set** (`redo` on a Set): every Loop over it has all instances cancelled and is expanded again; dependants are reopened transitively; `--dry-run` shows the chain. No item-key reconciliation for now.
15. **Stop the line / Parallel Mode**: unchanged rules apply to instances — one open Blocker stops everything; instances with disjoint outputs may run in parallel in Parallel Mode.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/012-sets-and-iteration.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.603961400Z r1 agent:author — imported
