---
id: 14
title: Group definitions and variables
labels: [wayfinder:grilling]
status: closed
assignee: Thomas Brunko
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

## Resolution

> Amended by [Templates from stdin and overrides in at-template render](064-template-stdin-and-overrides.md): `at-template render --set <path>=<value>` comes after `--var` and overrides any path, `task.*`, `group.*` and `inputs.*` included; without `--task`, `vars` are Workspace config → Brief (item 6).

> Amended by [Managing Groups](024-managing-groups.md): `group.add` is renamed `group create`; `group list`, `show`, `disable`, `enable`, `delete` added; Group status is `enabled | disabled`.

> Amended by [Document and Task List details settled while building P1a](022-document-details-from-p1a.md): a Group's `status` is always `defined`; `order` stores Group order changed by `reorder`.

Terms added/changed in `CONTEXT.md`: Task List (new), Group (redefined), Default Group (new).

1. **Task List** = the collection of all entries in the Workspace's Task directory (`<ws>/tasks/`, name configurable as `task.dir`; Workspace found via `--workspace` per [CLI conventions](005-cli-conventions.md) — there is no `--root`). Exactly **one** Task List per Workspace; Planned Order, stop the line, Leases and output overlaps apply to the whole Workspace. Independent work belongs in a separate Workspace.
2. **Group = an entry in the Task List**: a Document of type `group` (Handle prefix `G`), owned by `at-task`, e.g. `tasks/G-0001-wave-1-analysis.md`. Frontmatter: `key` (what Tasks put in `group:`), `title`, `vars`, `defaults` (Task fields filled in when `create` doesn't set them; the Task's own value wins); body describes the Group. A Group is not a Task: no state, never returned by `next`/`ready`, no Run. Created/changed via Agent Commands `group.add` / `group.update` (Meta-Agent, filling it from the Transformation Plan) or by the human; changes recorded with revision check. A Group must exist before any Task referring to it — otherwise `create` exits 5.
3. **Default Group**: the first write to a Task List creates `tasks/G-0000-default.md` (`key: default`, empty `vars`/`defaults`). Tasks created without `group` belong to it. It is first in Group order, movable with `reorder`, editable with `group.update`, not deletable; `{group}` in the Template Search Path resolves to `default`.
4. **Planned Order** (amends [Task model](007-task-model.md)): Group order (Handle order of Group entries, adjustable with `reorder`) → dependencies → Task Handle order. Group order decides only which Ready Task comes first; it is not a barrier — a ready Task in a later Group still runs when earlier Groups have nothing ready.
5. **Dependency direction**: a Task may depend only on Tasks in its own or an earlier Group. A dependency on a later Group is an error (exit 5), checked on `create`, on `update` (when `refs` or `group` change) and on `reorder` of Groups or Tasks.
6. **Variables** (amends [Template tool syntax and features](008-template-tool.md)):
   - Fixed namespaces: `task.*`, `group.*` (`key`, `title`), `inputs.*`, and for iterations `item`, `items`, `index`, `count`.
   - One merged namespace `vars.*`, low → high: Workspace config → Transformation Brief → Group `vars` → Task `vars` → iteration item → `--vars` → `--var`.
   - Available in Task definitions, Set definitions and Prompt Templates; `at-template which` / `render` report where each variable's value came from.
7. **Changing Group variables after Tasks exist**: decided by [Templated Task definitions](011-templated-task-definitions.md) (when rendering happens).
