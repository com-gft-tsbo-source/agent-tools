---
id: 024
title: Managing Groups
labels: [wayfinder:grilling]
status: closed
assignee: agent:meta
blocked_by: []
---

## Question

How do humans and Agents manage Groups through `at-task` beyond `group.add` / `group.update` ([Group definitions and variables](014-group-definitions-and-variables.md))?

- Listing and showing Groups.
- Setting `vars` and `defaults` without hand-written `--body` JSON, which needs a way to express free-form map entries as CLI flags ([OpenAPI to CLI mapping](004-openapi-cli-mapping.md) allows only `x-cli-name`, `x-cli-stream`, `x-cli-text`).
- Cancelling a Group and deleting one: preconditions, what happens to its Tasks, Sets and Loops, and the Group's status.
- The verb: `group add` vs `create` as used for Tasks.

## Resolution

> Amended by [Detailing group update revisions](089-detailing-group-update-revisions.md): `group update` raises the revisions of the members it re-renders, reports them as `re-rendered`, and refuses to make a member unrenderable (exit 2).

> Amended by [Pinning what a ref was read at](083-pinning-what-a-ref-was-read-at.md): `group update` raises the revision of every member Task whose rendered definition changes.

> Amended by [Filter Expressions](049-filter-expressions.md): `list` and `group list` filter with `--filter '<expr>'` instead of `--status` and `--group`.

> Amended by [Limiting list output](027-limiting-list-output.md): `list` and `group list` take `--limit n` and, with it, `--offset m`. `list` counts Tasks across Groups, and a Group's `total` still counts all of its matching Tasks.

Grilled with the human. Amends [Group definitions and variables](014-group-definitions-and-variables.md) (commands, Group status), [Document and Task List details settled while building P1a](022-document-details-from-p1a.md) (Group `status` no longer always `defined`) and [OpenAPI to CLI mapping](004-openapi-cli-mapping.md) (one more extension). No new term, no ADR.

1. **Commands**: `group create` (renamed from `group add`), `group update`, `group list`, `group show`, `group disable`, `group enable`, `group delete`. Agent Commands: `create`, `update`, `list`, `show`. `disable`, `enable`, `delete` are for humans.
2. **`group list`**: Groups in Planned Order with `handle`, `key`, `title`, `status` and counts per Task state; `--status` filters. **`group show <group>`**: the whole Group (`vars`, `defaults`, body) plus the Handles of its Tasks in Planned Order.
3. **Group status** is `enabled | disabled` (replacing the constant `defined`); new Groups are `enabled`.
4. **`group disable <group> --revision n [--reason]`**: the Group's Tasks keep their states. `next`, `ready` and `start` skip them; views derive `blocked` with the reason "Group … is disabled". Running Tasks may still `finish`, `review submit`, `blocker add`. Tasks elsewhere depending on them wait like on any open dependency. Loops in the Group are not expanded. `create` and `update --group` into a disabled Group stay allowed (preparing a Group while it is off). The Default Group can be disabled. **`group enable`** sets `enabled` again; everything resumes where it stopped.
5. **`group delete <group> [--cleanup] [--dry-run]`**: refused (exit 5) unless the Group is `disabled`, none of its Tasks is `in-progress` or `in-review`, no Task outside the Group refers to one of its Tasks (`depends-on`, inputs `from`, `outputs-of`), and it is not the Default Group. Without `--cleanup` a `done` Task also refuses it, so completed work is not deleted by accident; `--cleanup` deletes it as well. Deletes the Group file, its Tasks, Sets, Loops and their item snapshots. Documents the Tasks created (`docs/`, owned by `at-doc`) and Run records stay; Handles are never reused. `--dry-run` lists what would be deleted.
6. **`x-cli-map: true`** on an object property with `additionalProperties` makes it a repeatable `--<name> key=value` flag, the name taken from `x-cli-name` (`vars` → `--var`, `defaults` → `--default`). Values are strings; `defaults` values are converted to the target Task field's type, anything more complex goes through `--body`. `GroupChanges` gets an array `unset` of `var.<key>` / `default.<field>` entries (`--unset`). The extension is generic: Task `create`/`update` get `--var` too.
7. **`list` groups its Tasks by Group**: `--format text|md` shows each Group (Handle, key, title, status) with its Tasks nested below in Planned Order, derived generically from the JSON; Groups without matching Tasks are left out unless `--group` names them. `--format json` returns `{groups: [{handle, key, title, status, total, tasks: [...]}]}`. `--format jsonl` gives one Task per line with its `group`, so Sets can use it; the dispatcher has no `jsonl` yet, so this arrives with the `jsonl` output of the doc Tool (P2).
8. **Retired Handles** (settled while implementing): a deleted Document's Handle is recorded in `.agent-tools/retired/<index>.jsonl` (committed, unlike the index), so it is never allocated again, even after `reindex`.
9. **Not now** (to "Not yet specified"): nested Groups, and hierarchical inheritance or propagation of variables across Groups, including shared secrets such as API keys.
