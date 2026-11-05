---
id: 14
title: Group definitions and variables
labels: [wayfinder:grilling]
status: open
assignee:
blocked_by: []
---

## Question

Request from the human: Groups are defined up front, "at the beginning of the tasklist", and a Group can define variables that are available in the Task and Set templates of its Tasks.

To decide:

- What is "the tasklist"? Today Tasks are individual files in `<ws>/tasks/`, and a Task's `group` is a plain value the Meta-Agent takes from the Transformation Plan ([Template tool syntax and features](008-template-tool.md)). Where does a Group definition live: in the Transformation Plan, in its own Document (e.g. type `group`, or one file listing all Groups), or in a Task-list file owned by `at-task`?
- What does a Group definition contain besides its variables (title, order relative to other Groups, defaults for Task fields such as `role`, `review`, `labels`)? Does Group order feed into the Planned Order?
- Variables: their shape (scalars, lists, maps) and precedence relative to the other variable sources (`--var`, `--vars`, Task fields, Workspace config, per-item data from iteration). Are they also available to Prompt Templates rendered by `at-template`, not only to Task and Set templates?
- Lifecycle: can Groups or their variables change after Tasks in them have been created, and what happens to Tasks already rendered with the old values (see [Templated Task definitions](011-templated-task-definitions.md) on when rendering happens)?
- Must a Task's `group` refer to a defined Group (validated on `create`)?
