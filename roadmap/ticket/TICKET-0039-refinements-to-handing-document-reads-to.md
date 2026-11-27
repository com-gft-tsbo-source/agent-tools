---
id: TICKET-01M8EGSPY92CXVXM25RH1WJZ7X
handle: TICKET-0039
type: ticket
title: Refinements to handing Document reads to at-doc
status: resolved
revision: 1
created: 2026-11-27T12:48:31.689113000Z
updated: 2026-11-27T12:48:31.689113000Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY9V490FY6H9QRJN2NN
    rel: depends-on
    handle: TICKET-0035
  - id: TICKET-01M8EGSPY9DJ5T1HBEJ1P72W3C
    rel: depends-on
    handle: TICKET-0038
  - id: TICKET-01M8EGSPY9V490FY6H9QRJN2NN
    rel: amends
    handle: TICKET-0035
  - id: TICKET-01M8EGSPY9DJ5T1HBEJ1P72W3C
    rel: amends
    handle: TICKET-0038
kind: grilling
gist: '`vars` is a layered map that fetches the Brief only for a key no Group, Task
  or iteration holds; `start` records the `enrich` revision in a Task field `enriched`;
  the port also lints, and lint errors become ordinary violations; the parent''s `--config`
  reaches the child.'
resolved: 2026-11-27T12:48:31.609978200Z
---
# Refinements to handing Document reads to at-doc

## Question

Starting T-0006, the code still left open or contradicted [Handing at-task's Document reads to at-doc](TICKET-0035-handing-at-task-s-document-reads-to-at-d.md) and [Gaps in handing Document reads to at-doc](TICKET-0038-gaps-in-handing-document-reads-to-at-doc.md):

- `RenderTask.scope` layers `vars` eagerly (config, Brief, Group, Task, iteration) and renders each Group and Task var against a copy of the layers below. A Brief merely wrapped in a lazy value would still be needed by every Task that has `vars`, which is nearly every Task.
- `at-template render --task` copies the whole template data up front (`PromptTemplates.Tracking`, outside T-0006's outputs).
- The Task holds no structured Run record, only `run`, `started` and `lease-until`; its schema is closed, so the `enrich` revision has no place to go.
- `checkEnriched` uses the snapshot only to parse a revision; 038's "compared as bytes" has no counterpart in the code.
- No "previous attempt" section exists for lint issues to go to.
- The port lists no `lint`, and `at-doc lint` reports errors as exit 5, which the general mechanism would pass on as a failure.
- The parent's `--config` path is not kept after parsing.
- The child's class path could exceed the Windows command-line limit.
- Which Findings are linted and approved: fresh drafts only, or also those approved in an earlier Run?
- A Failed Run leaves `run` in the Task, so a later `start` without `--run` writes the snapshot under a stale key.

## Resolution

> Amended by [Detailing reports in the requested format](TICKET-0092-detailing-reports-in-the-requested-forma.md): `at-doc lint` with errors returns its report as the response with exit 5, and `LocalCalls` hands that body to the caller without throwing; the adapter reads the issues from the body, no longer from a nested problem (item 6).

> Amended by [Snapshot keys and the end of a Run](TICKET-0063-snapshot-keys-and-the-end-of-a-run.md): the snapshot of item 4 also serves the retry diff of [Recovering from aborted Runs](TICKET-0013-recovering-from-aborted-runs.md) (item 10), so every Run's snapshot survives.

Proposed by the agent, decided by the human before T-0006 started. Amends [Handing at-task's Document reads to at-doc](TICKET-0035-handing-at-task-s-document-reads-to-at-d.md) (items 1, 4 and 5) and [Gaps in handing Document reads to at-doc](TICKET-0038-gaps-in-handing-document-reads-to-at-doc.md) (items 3, 4 and 5). No new term, no ADR.

1. **Layered `vars`**: `at-task` builds `vars` as a layered map. Looking up a key searches iteration, Task and Group first; the Brief is fetched only for a key none of them holds (or a key from the workspace config, which the Brief overrides). Group and Task vars are still rendered when the scope is built, against a view of the layers below instead of a copy, so a broken var fails as early as today. Listing the keys, `range` over `vars` or printing `vars` fetches the Brief; so does every command that returns a Task view with the merged `vars` (`show`, `create`, `update`, the transitions, `next` picking a Task), once per invocation. `list`, `lint`, `progress` and `ready` need no Brief. The template engine stays unchanged; it only calls `containsKey` and `get`.
2. **Prompt render**: `at-template render --task` copies the template data and so always fetches the Brief. That is accepted: one `at-doc` per Prompt, which almost always uses `vars` anyway. `tools/template`'s main code is not changed.
3. **Enrich revision**: the Task gets a field `enriched: {<Document ID>: <revision>}`, written by `start` from `find` and removed together with `started` and `lease-until` (by `finish`, a Failed Run and a release). `types/task.schema.json` declares it.
4. **Snapshot**: `checkEnriched` uses only `enriched`; a missing entry is a violation, as a missing snapshot is today. `start` still writes the snapshot to `runs/<key>/before/` as a copy for people; no Tool reads it back.
5. **Lint issues**: lint errors become ordinary violations (`<Handle>: <message>`) in the History line `failed run: …` and in the problem's `violations`. Warnings are ignored. No new Prompt section; showing the previous attempt in the Prompt is a separate Task.
6. **Port `lint`**: `Documents` also offers `lint(handles)`, returning the issues. The general mechanism in `tools/common` hands its caller the child's exit code and problem; the adapter reads exit 5 from `lint` as a result, not as a failure.
7. **`--config`**: `InvocationContext` offers `configFile()`, the absolute path of the parent's `--config` if one was given. The child gets it and the absolute Workspace root; its working directory is the parent's.
8. **Class path**: passed as `-cp` directly (`CreateProcess` allows 32K characters); no argfile, no `CLASSPATH` variable. A child that cannot start is exit 1.
9. **Which Findings**: every Finding that counts for an output (a fresh draft, or one approved in an earlier Run) is checked for its expected `kind` and linted; only those not yet approved are approved.
10. **Stale snapshot key**: not in T-0006; named in its finish summary for a later Task.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/039-at-doc-handover-refinements.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.609978200Z r1 agent:author — imported
