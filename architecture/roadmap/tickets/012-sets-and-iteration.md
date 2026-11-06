---
id: 12
title: Sets and iteration
labels: [wayfinder:grilling]
status: open
assignee:
blocked_by: [11]
---

## Question

How does a large input (e.g. ~2000 source files, "all files related to table X") get processed in many small Tasks instead of one, so that token use per Run stays bounded and an interruption loses only one small Task?

The human proposes a **Set**: a defined collection of iterable objects, produced by a shell command (one object per line, e.g. `find . -type f -name '*.py'`) or by a prompt. The Set is an input dependency of the Tasks that iterate over it. To decide:

- Is the Set a Task type, a Document Type (`set`) produced by an ordinary "Set Task", or both? Given by [Group definitions and variables](014-group-definitions-and-variables.md): the Task List holds Groups and Tasks as typed entries in `<ws>/tasks/`; a Set definition could be another entry type there. Iteration items are available as `item`/`items`/`index`/`count` and override Group/Task `vars`.
- Producers: Tool command (e.g. `at-source-inventory`), shell command, prompt. Safety of shell producers, since Task definitions may be written by Agents exposed to prompt injection from Legacy Source (human approval, allowlist in the Workspace config?); which shell runs them on Windows vs POSIX; Review of prompt-produced Sets.
- Items: plain lines vs JSON Lines (structured items such as path, size, language); what the iterating template sees (`{{items}}`, `{{index}}`, `{{count}}`).
- Batching: fixed count vs token budget (needs size estimates per item).
- Expansion: when and by which command an iterating Task is expanded into instance Tasks; how this fits the decision for flat Tasks ([Task model](007-task-model.md)) — does the iterating Task run, become `done` with its instances, or remain a pure template?
- Reduce: how the results of all instances are consolidated (one Reduce Task, or a reduce tree when there are too many results for one Run); whether per-instance results need a lighter Document Type (e.g. `finding`).
- Superseded Sets: what happens to existing instances when a Set is produced again.
- Given by [Recovering from aborted Runs](013-recovering-from-aborted-runs.md): instances that write the same Document (`enrich`) or overlapping globs never run at the same time; parallel section contributions to one Document were rejected. Reduce via a shared enriched Document is therefore sequential.
- Given by [Templated Task definitions](011-templated-task-definitions.md): Task fields are rendered on read in a fixed order with iteration values available from step 1; instances can use `display` (e.g. "Table ORDERS: batch {{index}}/{{count}}"); `redo` reopens Tasks transitively.
- Interaction with stop the line ([ADR 0003](../../adr/0003-stop-the-line.md)) and Parallel Mode.
