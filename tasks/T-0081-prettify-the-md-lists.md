---
id: T-01M8V0R7R65HJMF4GGWHJHY6W0
handle: T-0081
type: task
title: Prettify the md lists
status: open
revision: 3
created: 2026-12-02T09:18:13.790457900Z
updated: 2026-12-02T09:33:05.209246800Z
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
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/usecase/Documents.java
  - path: tools/task/src/main/java/com/gft/tsbo/agenttools/task/usecase/ReadModel.java
rework: 0
attempts: 0
blockers: []
---
Make the Markdown output of the lists readable for humans, as settled with the human on 2026-12-02 (Task-level, so no ticket; the rules are this description). Only `--format md` changes; `json`, `jsonl` and `text` stay as they are. A Task of its own between T-0066 and T-0067; it is not part of the P3 scope in the phase file and changes nothing there.

**Which commands**: `list` of `at-doc`, `at-spec`, `at-review`, `at-task` and `at-roadmap`, and `at-doc find`. No `find` is added elsewhere. `at-task group list` stays as it is.

**Layout**: the `total` table at the top stays, and `at-task list` gets one as well (the count of the listed entries), so every list starts alike. `## documents` stays where it is today. `at-task list` becomes one table without a section heading, in place of today's heading per Group; the Group's name, enabled flag and count are no longer shown there (`at-task group list` shows them). Which entries are listed (`--all`, `--filter`, the hidden statuses) does not change.

**Columns**, in this order:

- `at-doc`, `at-spec`, `at-review`: handle, revision, type/kind, status/state, title, refs, labels.
- `at-task`: group, handle, revision, type/kind, status/state, title, role, refs, labels. `group` holds the Group's key (e.g. `p3`).
- `at-roadmap`: handle, revision, type/kind, status/state, title, refs, labels (Maps and tickets).

Today's `id` and `path` columns go. `title` is the stored `title`, never a Task's `display`. `--fields` keeps today's behaviour: its columns follow the default columns, as plain values, without the rules below.

**The `/` columns**: `type/kind` is one column, `status/state` one column. Per table: when no row has the second half (no kind, no state), the column is headed `type` or `status` and shows no slash. When the table mixes rows with and without it, the header is `type/kind` or `status/state` and every row prints the slash, a row without the second half as e.g. `adr/`. The slash lines up in the raw text: the left half is right-aligned and the right half left-aligned to the widest value in the table, padded with plain spaces.

- Kinds exist on tickets, briefs and findings; ADRs and the other Documents have none.
- A Task's type is `task`, `set` or `loop`, its status the stored status and its state the derived one (`ReadModel`), e.g. `open/ready`. The state is printed also when it equals the status: `done/done`.
- A ticket has a state only while `open`: `blocked` or `frontier`, derived by the existing frontier code of `at-roadmap` (`Claims`, `Blocking`), e.g. `open/frontier`. A `claimed`, resolved, out-of-scope or withdrawn ticket and a Map have no state (`claimed/`, `resolved/`, `active/`).

**The `refs` column**: the Handles of the refs that matter to a human, separated by a space, in the order of the refs. Which rels are shown depends on the source:

- Task: `depends-on`.
- Ticket: `depends-on`; not `part-of` and not `amends`.
- ADR, spec and the other Documents: `supersedes` and `depends-on`.
- Review Report: `reviews`.

The mark depends on the target's status, whatever the source's type: `(H-NNNN)` once the target is done with (`done`, `resolved`, `superseded`, a `reached` Map), `[H-NNNN]` once it was dropped (`cancelled`, `out-of-scope`, `withdrawn`), plain `H-NNNN` otherwise. A target that cannot be resolved (missing, or its owner Tool unavailable) prints as `/H-NNNN/` with its stored Handle; the list never fails over it. The status of a target in another store is read through the owner's `resolve` (`common.port.References`, whose `Resolution` carries the `status`), as refs are resolved today.

**`labels`**: the column is always there; it is empty where a type has no labels (today every type but Task).

**Where it goes**: the `Renderer` builds md generically from the JSON tree, and the JSON must not change. So the list handler adds an md-only view next to its JSON result: rows of cells, a cell being plain text, a two-half cell (left, right) or a list of refs (Handle and mark: plain, done, dropped, unresolved). The `Renderer` in `common` draws this view for `--format md` when one is present, the generic path otherwise; it owns the rules every Tool gets: the slash header and alignment, the ref marks and the empty `labels`. The rows are built in common `Documents.find` for `at-doc`, `at-spec`, `at-review` and `at-roadmap` (`at-roadmap` hands in the ticket state) and in `ReadModel` for `at-task`.

Tests: per Executable the md columns of `list` (and `at-doc find`), with `total` at the top, also for `at-task`; the slash rule for a table without a second half, with mixed rows and with both halves everywhere, and the alignment on the slash; `done/done` and `claimed/`; a ticket's `open/blocked` and `open/frontier`; the three ref marks and `/H-NNNN/` per source type, including a cross-store target; the empty `labels` column; `at-task list` as one table with `group`; `--fields` columns after the default ones; `json` output unchanged.

## History

- 2026-12-02T09:18:13.739447400Z r1 agent:meta — created
- 2026-12-02T09:18:27.413924800Z r2 agent:meta — updated labels
- 2026-12-02T09:33:05.209246800Z r3 agent:meta — updated description, outputs
