---
id: TICKET-01MAQENYVVZQXGJD2ZF7753V75
handle: TICKET-0167
type: ticket
title: The command of a Task as a template
status: resolved
revision: 3
created: 2026-12-25T20:36:05.120150652Z
updated: 2026-12-25T20:36:07.479636825Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY16638QHX4D1S9DXSH
    rel: amends
    handle: TICKET-0011
  - id: TICKET-01M8EGSPY1J6CBXDHV5HQZHCXN
    rel: derives-from
    handle: TICKET-0012
kind: grilling
gist: A Task's `command` is rendered like its `outputs` (vars, group, task, iteration
  values; verbatim, no shell quoting) and shown rendered by `at-task show`.
resolved: 2026-12-25T20:36:07.471358473Z
---
# The command of a Task as a template

## Question

Sets and iteration says that Go templates apply everywhere, in Task, Set and Loop definitions alike, but the fields item 2 of Templated Task definitions renders leave out the command of a Command Task, and at-task neither renders nor shows it: the exec adapter would hand the braces to the shell. Is a Task's command rendered, when, and who sees the result?

## Resolution

Decided with the human on 2026-12-25 in the Preflight of T-0127; built in T-0127. Amends [Templated Task definitions](TICKET-0011-templated-task-definitions.md) items 2 and 3, and says for a Task's own command what [Sets and iteration](TICKET-0012-sets-and-iteration.md) says of all definitions.

1. **`command` is rendered**, in the second step of item 3, with `outputs`: it may use `vars.*`, `group.*`, the structural `task.*` and the iteration values, not `inputs.*`. `render: false` and `delims` apply as to every other field.
2. **A command that does not render** is treated like any other field: `create` and `update` refuse it (exit 2), a later failure raises a Blocker at the next `next`, `ready` or `start`.
3. **`at-task show` outputs the rendered `command`** of a Command Task, as do `next` and `start`, which answer with the same view. The Task file keeps the raw template; the Run record keeps the command that ran.
4. **Values go in verbatim**, without quoting for the shell: `at-task` does not know the shell's rules, and whoever writes the command quotes it. This adds nothing to the risk item 9 of Sets and iteration accepts for commands.
5. **A callable Command Task** run by a Set is rendered in the Set's scope, as before.

## History

- 2026-12-25T20:36:05.061502812Z r1 agent:coder ticket create content — created
- 2026-12-25T20:36:06.305506523Z r2 agent:coder [open → claimed] claim lifecycle — claimed
- 2026-12-25T20:36:07.473931582Z r3 agent:coder [claimed → resolved] ticket resolve content — resolved
