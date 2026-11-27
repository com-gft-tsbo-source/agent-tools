---
id: TICKET-01M8EGSPYGMYVQBT8H3AESJQHZ
handle: TICKET-0089
type: ticket
title: Detailing group update revisions
status: resolved
revision: 1
created: 2026-11-27T12:48:31.696523900Z
updated: 2026-11-27T12:48:31.696523900Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYGB2AAEFW77YY3FN0F
    rel: depends-on
    handle: TICKET-0083
  - id: TICKET-01M8EGSPY16638QHX4D1S9DXSH
    rel: amends
    handle: TICKET-0011
  - id: TICKET-01M8EGSPY6XP6032AV7AVC3RTJ
    rel: amends
    handle: TICKET-0024
  - id: TICKET-01M8EGSPYGB2AAEFW77YY3FN0F
    rel: amends
    handle: TICKET-0083
kind: grilling
gist: 'T-0053: `group update` renders each member against the Group before and after
  and raises the revision of every changed one (any status) with "re-rendered by group
  update G-…"; the Group''s description raises nobody; making a member unrenderable
  is refused (exit 2, `unrenderable`); members written before the Group; `re-rendered`
  in the response.'
resolved: 2026-11-27T12:48:31.622344600Z
---
# Detailing group update revisions

## Question

Detailing T-0053, which builds item 11 of [Pinning what a ref was read at](TICKET-0083-pinning-what-a-ref-was-read-at.md): `group update` raises the revision of every member Task whose rendered definition changes. Today `group update` (`Planning.updateGroup`) writes only the Group file, never a member Task, and no History line. `RenderTask.render` takes the Group as an argument, so a member can be rendered against the Group before and after the update; the render data holds the Group's `vars`, `key` and `title`, `defaults` are copied into a Task only at `create`, and the Group's description is rendered only into the Prompt ([Group descriptions as templates](TICKET-0074-group-descriptions-as-templates.md)). Writes across several files are sequential loops without a transaction (`Redo`). Open: what is compared, whether the Group's description counts, which members, render failures, the order of the writes and a consistent abort, the response, the History entry, other sources of change, the outputs and the tests.

## Resolution

> Amended by [Group vars raise every member](TICKET-0090-group-vars-raise-every-member.md): item 1 stands, so a change of a Group var raises every member; the selective test of item 10 is a `--title` change raising only the members using `.group.title`.

Grilled with the human on 2026-11-25. Amends [Pinning what a ref was read at](TICKET-0083-pinning-what-a-ref-was-read-at.md) (item 11: `group update` refuses to make a member unrenderable), [Templated Task definitions](TICKET-0011-templated-task-definitions.md) (item 5: a missing variable caused by `group update` is refused there, not met later) and [Managing Groups](TICKET-0024-managing-groups.md) (`group update` reports the re-rendered members). No new term, no ADR.

1. **What is compared**: every member is rendered in memory against the Group before and after the update. Everything `RenderTask` produces counts: `vars`, the rendered fields (`display`, `review`, `template`, `labels`, `inputs`, `outputs`) and the body. The inputs are the same on both sides, so they cause no false difference; a change of the Group's `title` counts where a member uses `.group.title`. Comparing without the body was rejected: it misses a body that uses `.group.*`.
2. **The Group's description** is not part of a Task's rendered definition (074 item 1); changing it raises no member's revision. The Group's own revision records it. Raising every member would make every open review Pin in the Group stale on each edit of its text.
3. **Which members**: every member whose rendering changes, whatever its status, `done` and `cancelled` included; `show` renders them on read too.
4. **A render failure refuses the update** (exit 2): a member that renders before the update and would fail after it (ok → failed) refuses `group update`. A member that already fails before does not block, else one broken Task would block the edit that fixes it; if its error message changes, that counts as a change and raises its revision, as does failed → ok. Letting the next `next`/`start` raise the Blocker (011 item 5) was rejected for this case.
5. **The refusal** names all such members, not only the first: `group update G-0002 would make 2 Tasks unrenderable: T-0012: variable vars.table missing; T-0014: invalid review "x"`; the problem carries `unrenderable: [{handle, error}]`. Nothing is written.
6. **Order and a consistent abort**: every check runs before the first write: the Group's revision (exit 4), the description parses, the `--unset` entries, the render checks of item 4 and the diff. Then each changed member is written, re-read for its current revision first (as `Redo` does), and the Group last, with its revision check. The invariant is that **a Task's rendering never changes without its revision being raised**: an abort leaves at most revision raises without a change, which only turn Pins stale for nothing. A member that moved between read and write is retried once with a fresh read; any other failure aborts, and the error names the members already raised. Writing the Group first with a compensating write back was rejected (the invariant breaks in between, and the compensation can fail), and so was an all-or-nothing write in `DocumentStore` (a change to `common` beyond this case).
7. **The response** gains `re-rendered: [{handle, revision}]`, the members raised with their new revisions, in JSON and in `--format text|md`.
8. **The History entry** of each raised member: `- <instant> rN <author> — re-rendered by group update G-0002`, the author of the `group update`, without `from → to` and `run`. The Group itself still gets no History line.
9. **Accepted gap**: changes of Workspace config vars, the Brief and input Documents also change what a Task renders and raise no revision. No Tool writes the config or the Brief with a raise of its readers; input Documents carry their own revisions and Pins.
10. **Tests** in `GroupsCliTest.Definitions`, through CliHarness: a var change raises only the members using it, with the History line; a member not using it keeps its revision; a `--title` change raises a member using `.group.title`; a description change raises nobody; a `done` member is raised; `--unset` of a var a member uses is exit 2 with `unrenderable` and leaves the Group and every member unchanged; a member already unrenderable does not block; `re-rendered` in JSON and `--format md`; a stale Group revision is exit 4 and raises no member.
11. **Outputs** of T-0053: `tools/task/src/main/resources/openapi.yaml` (`group.update`: `re-rendered`, the exit-2 refusal, its description), `Planning.java` and `GroupsCliTest.java`, by `path`. `architecture/README.md` and `tools/CLAUDE.md` are updated where they describe `group update`; they are no outputs.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/089-detailing-group-update-revisions.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.622344600Z r1 agent:author — imported
