---
id: TICKET-01M8EGSPY4YPQDS4Z2ZQ8695ZV
handle: TICKET-0022
type: ticket
title: Document and Task List details settled while building P1a
status: resolved
revision: 1
created: 2026-11-27T12:48:31.686585000Z
updated: 2026-11-27T12:48:31.686585000Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY11F5JTGK7WBHRKN66
    rel: depends-on
    handle: TICKET-0006
  - id: TICKET-01M8EGSPY1J6GFH9ZEFGKX4NDA
    rel: depends-on
    handle: TICKET-0007
  - id: TICKET-01M8EGSPY47ARF8XA71S2ZFN8F
    rel: depends-on
    handle: TICKET-0013
  - id: TICKET-01M8EGSPY4YSJGA2K3X5VXA5BH
    rel: depends-on
    handle: TICKET-0014
  - id: TICKET-01M8EGSPY11F5JTGK7WBHRKN66
    rel: amends
    handle: TICKET-0006
  - id: TICKET-01M8EGSPY1J6GFH9ZEFGKX4NDA
    rel: amends
    handle: TICKET-0007
  - id: TICKET-01M8EGSPY4YSJGA2K3X5VXA5BH
    rel: amends
    handle: TICKET-0014
kind: errand
driver: human
gist: Handle prefixes per type, mandatory `handle` field, `order` for `reorder`, input/output
  field names, `group` defaults to `default`, `role` values, Group status `defined`.
resolved: 2026-11-27T12:48:31.605967000Z
---
# Document and Task List details settled while building P1a

## Question

Writing the Document handling and the built-in type schemas (`types/`) showed details the tickets leave open: the Handle prefixes of most types, where a Document's Handle is stored, where `reorder` is stored, the field names of Task inputs and outputs, a Task without `group`, the allowed `role` values and the `status` of a Group.

## Resolution

> Amended by [Outputs as a contract](TICKET-0041-outputs-as-a-contract.md): the third output shape is `{path}`, a named file, not `{glob}`.

> Amended by [Managing Groups](TICKET-0024-managing-groups.md): a Group's `status` is `enabled | disabled` (item 7).

Proposed by the agent, confirmed by the human.

1. **Handle prefixes**: `brief` BRIEF, `analysis` ANALYSIS, `spec` SPEC, `adr` ADR, `transformation-plan` PLAN, `group` G, `task` T, `set` S, `loop` L, `finding` FINDING, `review-report` REVIEW, `run` RUN. A type schema declares its prefix as `x-prefix`.
2. **`handle` is a mandatory frontmatter field** of every Document, next to `id`. The index can then be rebuilt from the files alone, and renaming a file stays harmless.
3. **`order`** (a number) on Groups, Tasks, Sets and Loops stores the result of `reorder`; absent means Handle order. A number allows "before X" without renumbering others.
4. **Task inputs**: `{id, min-status?, name?}` for Documents, `{glob, name?}` for source files. **Task outputs**: `{type, kind?}` creates a Document, `{id, mode: enrich}` extends one, `{glob}` names source files.
5. **`group`** is required on Tasks, Sets and Loops; `create` fills in `default` when it is not given.
6. **`role`** is one of `analyst | author | coder | reviewer | meta`; Command Tasks have none.
7. **A Group's `status`** is always `defined`.
8. Fields whose value is rendered (`review`, `min-status`, …) are plain strings in the schemas and checked after rendering ([Templated Task definitions](TICKET-0011-templated-task-definitions.md)).

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/022-document-details-from-p1a.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.605967000Z r1 agent:author — imported
