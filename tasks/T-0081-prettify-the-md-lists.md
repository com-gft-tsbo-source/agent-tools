---
id: T-01M8V0R7R65HJMF4GGWHJHY6W0
handle: T-0081
type: task
title: Prettify the md lists
status: open
revision: 2
created: 2026-12-02T09:18:13.790457900Z
updated: 2026-12-02T09:18:27.414929500Z
author: agent:meta
refs: []
group: p3
role: coder
template: work-on-task
review: human
labels: []
inputs:
  - name: phase
    glob: architecture/roadmap/phase-3-preflight-and-waits.md
outputs:
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/adapter/cli/Renderer.java
  - path: tools/task/src/main/java/com/gft/tsbo/agenttools/task/usecase/ReadModel.java
rework: 0
attempts: 0
blockers: []
---
Make the Markdown output of the lists readable for humans, as settled with the human on 2026-12-02 (Task-level, so no ticket; the rules are this description). Only `--format md` changes; `json`, `jsonl`, `text` and `--fields` stay as they are. A Task of its own between T-0066 and T-0067; it is not part of the P3 scope in the phase file and changes nothing there.

**Which commands**: `list` of `at-doc`, `at-spec`, `at-review`, `at-task` and `at-roadmap`, and `at-doc find`. No `find` is added elsewhere. `at-task group list` stays as it is.

**Columns**, in this order:

- `at-doc`, `at-spec`, `at-review`: handle, revision, type/kind, status/state, title, refs, labels.
- `at-task`: group, handle, revision, type/kind, status/state, title, role, refs, labels. One table, `group` holding the Group's key (e.g. `p3`), in place of today's heading per Group.
- `at-roadmap`: handle, revision, type/kind, status, title, refs, labels (Maps and tickets).

Today's `id` and `path` columns go; the `total` table at the top stays. `--fields` still replaces the default columns, without the rules below.

**The `/` columns**: `type/kind` is one column, `status/state` one column. Per table: when no row has the second half (no kind, no state), the column is headed `type` or `status` and shows no slash. When the table mixes rows with and without it, the header is `type/kind` or `status/state` and every row prints the slash, a row without the second half as e.g. `adr/`. The slash lines up in the raw text: the left half is right-aligned and the right half left-aligned to the widest value in the table, padded with plain spaces. Kinds exist on tickets, briefs and findings; a Task's type is `task`, `set` or `loop`, its status the stored status and its state the derived one (e.g. `open/ready`); a ticket's state is `blocked` or `frontier` while open.

**The `refs` column**: the Handles of the refs that matter to a human, separated by a space, in the order of the refs, marked by the target's status: plain `H-NNNN` while it is still relevant, `(H-NNNN)` once it is done with, `[H-NNNN]` once it was dropped.

- Task: `depends-on`; `(…)` when the Task is `done`, `[…]` when it is `cancelled`.
- Ticket: `depends-on`; `(…)` when the ticket is resolved, `[…]` when it is out-of-scope or withdrawn. Not `part-of` and not `amends`.
- ADR, spec and the other Documents: `supersedes` and `depends-on`; `(…)` when the target is superseded.
- Review Report: `reviews`; `(…)` when the reviewed Task is `done`.

The status of a target in another store is read through the owner's `resolve`, as refs are resolved today.

**`labels`**: the column is always there; it is empty where a type has no labels (today every type but Task).

The md table is drawn by the shared `Renderer` in `common`; put the rules where every Tool gets them, and the columns into each Tool's list view (for `task` `ReadModel`).

Tests: per Executable the md columns of `list` (and `at-doc find`); the slash rule for a table without a second half, with mixed rows and with both halves everywhere, and the alignment on the slash; the three ref markers per type, including a cross-store target; the empty `labels` column; `at-task list` as one table with `group`; `json` output unchanged.

## History

- 2026-12-02T09:18:13.739447400Z r1 agent:meta — created
- 2026-12-02T09:18:27.413924800Z r2 agent:meta — updated labels
