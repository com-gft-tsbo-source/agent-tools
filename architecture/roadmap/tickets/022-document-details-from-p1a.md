---
id: 22
title: Document and Task List details settled while building P1a
labels: [wayfinder:task]
status: closed
assignee: Thomas Brunko
blocked_by: [6, 7, 13, 14]
---

## Question

Writing the Document handling and the built-in type schemas (`types/`) showed details the tickets leave open: the Handle prefixes of most types, where a Document's Handle is stored, where `reorder` is stored, the field names of Task inputs and outputs, a Task without `group`, the allowed `role` values and the `status` of a Group.

## Resolution

> Amended by [Outputs as a contract](041-outputs-as-a-contract.md): the third output shape is `{path}`, a named file, not `{glob}`.

> Amended by [Managing Groups](024-managing-groups.md): a Group's `status` is `enabled | disabled` (item 7).

Proposed by the agent, confirmed by the human.

1. **Handle prefixes**: `brief` BRIEF, `analysis` ANALYSIS, `spec` SPEC, `adr` ADR, `transformation-plan` PLAN, `group` G, `task` T, `set` S, `loop` L, `finding` FINDING, `review-report` REVIEW, `run` RUN. A type schema declares its prefix as `x-prefix`.
2. **`handle` is a mandatory frontmatter field** of every Document, next to `id`. The index can then be rebuilt from the files alone, and renaming a file stays harmless.
3. **`order`** (a number) on Groups, Tasks, Sets and Loops stores the result of `reorder`; absent means Handle order. A number allows "before X" without renumbering others.
4. **Task inputs**: `{id, min-status?, name?}` for Documents, `{glob, name?}` for source files. **Task outputs**: `{type, kind?}` creates a Document, `{id, mode: enrich}` extends one, `{glob}` names source files.
5. **`group`** is required on Tasks, Sets and Loops; `create` fills in `default` when it is not given.
6. **`role`** is one of `analyst | author | coder | reviewer | meta`; Command Tasks have none.
7. **A Group's `status`** is always `defined`.
8. Fields whose value is rendered (`review`, `min-status`, …) are plain strings in the schemas and checked after rendering ([Templated Task definitions](011-templated-task-definitions.md)).
