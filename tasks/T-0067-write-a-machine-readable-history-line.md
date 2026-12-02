---
id: T-01M8S4B7C7562EG9WSFV48GY6Z
handle: T-0067
type: task
title: Write a machine-readable History line
status: done
revision: 6
created: 2026-12-01T15:42:32.861359400Z
updated: 2026-12-02T12:36:19.495581600Z
author: agent:meta
refs:
  - id: T-01M8V0R576VZK82GH3YVT5QYDH
    rel: depends-on
    handle: T-0080
  - id: T-01M8V0R7R65HJMF4GGWHJHY6W0
    rel: depends-on
    handle: T-0081
group: p3
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-3-preflight-and-waits.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0122-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0120-*.md
  - name: shared
    glob: roadmap/ticket/TICKET-0093-*.md
  - name: classes
    glob: roadmap/ticket/TICKET-0124-*.md
  - name: history-detail
    glob: roadmap/ticket/TICKET-0125-*.md
outputs:
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/domain/document/History.java
rework: 0
attempts: 0
blockers: []
---
Give the History line in `common` the fixed structure of [Enforcing Preflight and ticket waits in at-task](roadmap/ticket/TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) item 6, in the grammar of [Detailing P3](roadmap/ticket/TICKET-0122-detailing-p3.md) item 3, with the classes of [The class of the History operations 0120 leaves open](roadmap/ticket/TICKET-0124-the-class-of-the-history-operations-0120.md) and the parsing of [Detailing the History line](roadmap/ticket/TICKET-0125-detailing-the-history-line.md):

`- <instant> [r<rev>] <author> [run <Run>] [[<from> → <to>]] <operation> <content|lifecycle> [{<field>, …}] — <message>`

## What to build on

`History.java` writes `- <instant> [r<rev>] <author> [run <Run>] [<from> → <to>] — <text>` today. `History.changes` finds the transition by requiring the head (the part before ` — `) to end in `]`; a token after the transition breaks it, and with it all of `TaskHistory` (`firstStart`, `roundStart`, `finishedOnce`, `lastRunFailed`) and so finish's output checks, the `enriched` record at start and the review-request guard. `revisionOf` and `since` read only the second word and stay as they are. `task` writes through `TaskListContext.edited`/`change` (and `Lease.releaseLine` in `common`), `roadmap` calls `History.append` in each use case (`Maps`, `Tickets`, `Claims`, `Scoping`, `Imports`). doc, spec and wayfinder write no History; wayfinder hands `{at, text}` pairs to `import-batch`.

## Scope

1. **Parsing** (TICKET-0125): after the author, the Run and the transition, everything up to the token `content` or `lifecycle` is the operation (one or more words), then an optional `{…}`, then ` — ` and the message. A line is structured when it carries a class marker. Old lines are not migrated; an unmarked line counts as `content`. A message containing ` — `, `[a → b]`, `content` or `{x}` cannot fool the parser.
2. **The API**: `History` gets `record Entry(instant, revision, author, run, from, to, operation, kind, fields, text)` with `isContent()` (true for an unmarked line), `List<Entry> parsed(body)`, and a writer that takes an operation (name and class) and the fields in place of the bare-text `append`; no caller writes an unmarked line any more. `changes` and `TaskHistory` are built on `Entry` and keep their behaviour; `revisionOf`, `since`, `entries`, `description` and `withDescription` stay. T-0071 (the Preflight Pin) relies on `Entry.revision` and `Entry.isContent()`.
3. **No registry in `common`**: each Tool declares its operations as constants (name and class) and passes one to every line it writes.
4. **The operation names** are the command path as typed after the Tool's name: in `task` `create`, `update`, `start`, `log`, `finish`, `cancel`, `move`, `blocker add`, `blocker resolve`, `review request`, `review submit`, `release`, `recover`, `redo`, `group update`; in `roadmap` `create`, `update` (Maps), `ticket create`, `ticket update`, `claim`, `log`, `ticket resolve`, `release`, `recover`, `rule-out`, `ticket withdraw`, `reach`, `import`. Causes that are no command: `expire` (an expired Lease), `fail` (a Failed Run at finish), `expand` (a Loop expansion; the instances it creates are `create`), `produce` (a Set produced), `snapshot` (a Set snapshot appended); a failed Set production or Loop expansion is `fail` too. Operations added later in P3 (`approve`, `preflight`, `refine`, `redo --to`) are marked by their own Tasks the same way.
5. **The classes**: `lifecycle` for `start`, `finish`, `submit`, `claim`, `release`, `log`, `review submit`, `blocker add`, `blocker resolve`, `cancel`, `move`, `review request`, `recover`, `expire`, `fail`, `redo`, `expand`, `reach`; `content` for `create`, `update`, `ticket update`, a re-rendering `group update`, `ticket resolve`, `produce`, `snapshot`, `import`, `rule-out`, `ticket withdraw` (TICKET-0120 item 6 and TICKET-0124).
6. **`{fields}`**: the changed keys for `update`, Map `update` and `ticket update` (today's free text `updated description, inputs, …` goes away); the Group's changed keys (e.g. `{vars}`) on a member line of a re-rendering `group update`, whose message stays `re-rendered by group update G-NNNN`; no `{…}` on any other operation. Field names are `[a-z0-9-]+`. The message keeps reason, summary or answer; messages that only repeat the operation (`created`, `started`, `claimed`, `resolved`, `reached`, `imported`) stay as they are.
7. **Imports**: every line `import-batch` writes, the dated notes of a Map, `imported from <key>` and the final `imported`, is marked `import content`.

## Tests

- `HistoryTest`: writing every part (revision, Run, transition, a multi-word operation, with and without fields); parsing old marked lines, old log lines and imported lines; messages containing ` — `, `[a → b]`, `content` or `{x}`.
- `TaskHistoryTest` stays green unchanged.
- CLI tests through CliHarness in a scratch Workspace that each operation writes its marked line: in `task` `create`, `update` with `{fields}`, `start`, `log`, `finish`, `blocker add`, `review submit` and a re-rendering `group update`; in `roadmap` `ticket create`, `ticket update`, `claim`, `ticket resolve`, `log`, `rule-out` and `import-batch`; and `show --format md` of a Task and a ticket with marked History.

## History

- 2026-12-01T15:42:32.813787900Z r1 agent:meta — created
- 2026-12-02T09:18:29.669359000Z r2 agent:meta — updated depends-on
- 2026-12-02T12:05:50.581895900Z r3 agent:meta — updated inputs, outputs, description
- 2026-12-02T12:08:43.351396800Z r4 agent:coder [open → in-progress] — started
- 2026-12-02T12:29:22.684853100Z agent:coder log lifecycle — History line structured: Operation/Kind/Entry, parse/parsed in common; task and roadmap declare domain.Operations and pass one to every line; tests updated and added; mvn verify green.
- 2026-12-02T12:29:25.837507600Z r5 agent:coder [in-progress → in-review] finish lifecycle — finished: The History line carries operation, class and fields (History.Operation, Entry, parsed); task and roadmap mark every line through their domain.Operations; reviewer: look at the operation chosen for cases the ticket leaves implicit (Update Task's closing line and Loop snapshots are snapshot, instances cancelled by a failed expansion are fail, redo's releases are redo, recover vs expire), the {fields} of group update derived from the body keys with unset mapped to vars/defaults, and the work branch p3/history-line, which carries the unmerged detailing commit f6432a7.; waiting for review
- 2026-12-02T12:36:19.495581600Z r6 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0067
