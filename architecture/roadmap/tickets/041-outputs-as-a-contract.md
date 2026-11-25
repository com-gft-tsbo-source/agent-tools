---
id: 041
title: Outputs as a contract
labels: [wayfinder:grilling]
status: closed
assignee: Thomas Brunko
blocked_by: [7, 13, 28]
---

## Question

T-0006's rework Run could not pass `finish`: every glob output must have changed after the current Run's `start` ([Task model](007-task-model.md), Inputs/outputs), and the files had changed in the first Run. The same happens to any Run after a Failed Run whose work was already done. Behind it lies a broader question: what are a Task's outputs for? Today they are globs over everything a Task may touch (`tools/task/**`), checked for "changed in this Run", used by the overlap rule and shown to the Agent as its write area. Should they be, and how are they checked across several Runs?

## Resolution

> Amended by [Detailing which Findings finish counts](091-detailing-which-findings-finish-counts.md): the draft Findings count when changed (file mtime) since the first start after the last successful `finish`; the other outputs keep this ticket's rule.

> Amended by [Pinning what a ref was read at](083-pinning-what-a-ref-was-read-at.md): `finish` approves only the draft Findings changed since the later of the first start and the last successful `finish` (items 3, 4).

> Amended by [Dropping unmarked History lines](067-dropping-unmarked-history-lines.md): item 12's rule is removed in P2 by T-0019; only marked lines count, and old Histories are not migrated.

Proposed by the agent, decided by the human while T-0006 was blocked on it. Amends [Document identity and types](006-document-identity-and-types.md) (item 1), [Task model](007-task-model.md) (Inputs/outputs), [Sets and iteration](012-sets-and-iteration.md) (overlapping globs), [Recovering from aborted Runs](013-recovering-from-aborted-runs.md) (items 6, 7 and 8), [Document and Task List details settled while building P1a](022-document-details-from-p1a.md) (item 4) and [Reviewing a done Task](028-reviewing-a-done-task.md) (item 5). Term sharpened in `CONTEXT.md`: Output. Principle added to `VISION.md`.

1. **What outputs are**: a Task's outputs name what it promises: the files and Documents a person or a follow-up Task relies on (roadmaps, tickets, ports, guides, Findings). They are its success test and its contract with what comes after, not a list of everything it touches; a Task may change other files as its work requires. A Task may have no outputs; then only its review checks it.
2. **Shapes**: `{path: <file relative to the Workspace>}`, `{type, kind?}` (a Document deriving from the Task) or `{id, mode: enrich}` (extends a draft). Globs are not outputs: `create` and `update` refuse any other shape (exit 5), and `update` checks outputs as `create` does. Inputs keep their globs.
3. **Until the first successful `finish`**, every output must be produced: a `path` exists and has changed since the Task's **first** `start` (not the current Run's), a Document of the type (and kind) derives from the Task, an `enrich` target's revision rose. A Failed Run does not reset this, so the next Run only fixes what failed. The first start is the first state change into `in-progress` in the History (item 11).
4. **The first successful `finish`** is the first state change `in-progress → done` or `in-progress → in-review` in the History. **Every later Run** (after a rework, `review request`, `redo`) only requires every output to exist: the file, a Document of the type deriving from the Task, the `enrich` target. Whether the later Run changed what it should is the review's job. No new frontmatter field is needed.
5. **Overlap**: two Tasks overlap if they name the same `path` or the same Document (`id`). Write conflicts outside the outputs are not detected; running Tasks in parallel in one Workspace is the human's call. A field for a write area may come with parallel Agents (P3), not before.
6. **No record of changed files**: the Tools cannot tell an Agent's changes from a human's working in parallel, so neither `finish` nor the P3 runner records changed files, and there is no "undeclared write" warning. The finish summary names what a reviewer should look at beyond the outputs.
7. **Lint**: `at-task lint` reports a glob output on a Task that is not `done` or `cancelled` (error), and a Task with `review: none` and no outputs (warning: nothing checks it).
8. **Prompt**: the work-on-task template shows each output by its shape ("the file …", "a … Document (kind …) deriving from the Task", "extend … (enrich)").
9. **Migration**: the open Tasks of Group `p2` get named outputs when T-0018 is detailed, or none; until T-0018 supports `path`, a named file is written as a glob matching exactly that file, and T-0018 converts these into `path`. Done Tasks keep their globs. The Group's rule "Name every change outside the Task's outputs" becomes "Name in the finish summary what a reviewer should look at beyond the outputs", and detailing a Task asks for "outputs naming what a person or a follow-up Task relies on".
10. **Order**: T-0018 builds on T-0006's branch, whose `finish` and `start` it changes again; then T-0006's rework Run finishes under these rules (its first `finish` succeeded), and T-0006's PR is merged before T-0018's.
11. **State changes in the History**: every History line written by a transition that changes `status` carries the change in brackets before the dash: `- <instant> <author> [run <Run>] [<from> → <to>] — <text>`. `log` and `update` never write one, and a message cannot reach that position, so the marker cannot be forged. `History.lastRunFailed` reads the markers too (a failed Run and a release both go `in-progress → open`; the Tool's text after the dash tells them apart).
12. **Unmarked lines, temporarily**: in a History written before item 11, lines without a marker count by their text (`started`, `finished`, `failed run:`) only if they come before the Task's first marked line; later unmarked lines are always `log` or `update`. This spares rewriting the existing Tasks, whose History stays append-only, but it is a transitional rule: it is removed by its own Task before P3's first end-to-end check against the Test Project, once no open Task relies on it.
