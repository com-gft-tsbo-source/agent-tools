---
id: T-01MB46T7DYCP3GEV28P3DKR9P6
handle: T-0158
type: task
title: Inputs recorded at start
status: done
revision: 8
created: 2026-12-30T19:28:43.969718970Z
updated: 2026-12-30T23:13:33.370148658Z
author: agent:meta
refs:
  - id: T-01MB46T3SS97SPHT6QSP9BJ14W
    rel: depends-on
    handle: T-0157
  - id: TICKET-01MB46R1CSCJVAQSMBC2B4ZFAR
    rel: input
    handle: TICKET-0198
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01MB0FH93TA6ECR3C9RH7B41X9
    rel: input
    handle: TICKET-0176
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MAKSQVGSTN5QVAZKFEW2NC8P
    rel: input
    handle: TICKET-0161
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M902NHVQPGNPR7HS5NX0W1M2
    rel: input
    handle: TICKET-0137
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M9D0F32B1B71VQCPPBYDTHF9
    rel: input
    handle: TICKET-0149
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MAKQYMBFARZTQG5Y63M3FSK5
    rel: input
    handle: TICKET-0160
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB4JN34WEZ1MZPCJ1XY8201E
    rel: input
    handle: TICKET-0199
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB46R1CSCJVAQSMBC2B4ZFAR
    rel: detailed-by
    handle: TICKET-0198
    pins:
      preflight:
        revision: 4
group: p7
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-7-orchestration-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0198-*.md
  - name: t0176
    glob: roadmap/ticket/TICKET-0176-*.md
  - name: t0161
    glob: roadmap/ticket/TICKET-0161-*.md
  - name: t0137
    glob: roadmap/ticket/TICKET-0137-*.md
  - name: t0149
    glob: roadmap/ticket/TICKET-0149-*.md
  - name: t0160
    glob: roadmap/ticket/TICKET-0160-*.md
  - name: t0199
    glob: roadmap/ticket/TICKET-0199-*.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
  - path: types/task.schema.json
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v2
---
Build [TICKET-0176](roadmap/ticket/TICKET-0176-an-input-that-changes-during-its-task-s.md) (input `t0176`) and [TICKET-0161](roadmap/ticket/TICKET-0161-a-new-glob-match-created-by-a-task-s-own.md) (input `t0161`) on the Preflight Pin of [TICKET-0149](roadmap/ticket/TICKET-0149-reference-native-preflight-pins.md), [TICKET-0137](roadmap/ticket/TICKET-0137-a-task-s-own-writes-and-its-preflight-pi.md) and [TICKET-0160](roadmap/ticket/TICKET-0160-a-history-for-at-doc-s-documents.md): `start` records the revisions of all inputs and the matches of the input globs; a Preflight's `finish` pins those; an Execute Run's `finish` names the inputs changed since its `start` in the History; a new match created by one of the Task's own Runs joins the Pin, a vanished one makes it stale.

Tests: an input changed by somebody else during the Preflight leads to a new Preflight at the next `start`, and `finish` still succeeds; changes and new matches of the own Run do not; a vanished match does; the Execute Run's History line names exactly the changed inputs; Tasks started before this change still finish.

[TICKET-0199](roadmap/ticket/TICKET-0199-inputs-a-preflight-adds-creates-or-loses.md) (input `t0199`) fills their gaps: inputs a `refine` adds, targets that are gone at `finish`, what counts as created by an own Run. The record is the Task field `inputs-at-start` (`types/task.schema.json`), written by every `start` and gone when the Run ends; it covers what the Preflight Pin covers (`PreflightPins`), and the stale check and the Execute Run's report share one comparison.

Further tests: an input added by `refine` needs no second Preflight, a change after that `refine` does; an observed target deleted during the Preflight leaves the Task without a Preflight Validation Record and `finish` succeeds; a match created by an own Run and changed by somebody else is stale; the record is gone after `finish`, `release` and a Blocker; the History line still ends in `; Quality check due`. Update `CONTEXT.md` (Preflight Pin), `tools/CLAUDE.md` and `architecture/README.md` where they describe the Pin.

## Clarifications

### C1 — 2026-12-30T22:55:17.623090280Z preflight [agent, detailing]

**Question**: Where does start keep what it observed, and for how long? [Task]

**Answer**: In a new field of the Task, inputs-at-start: {revisions: {<Handle>: <revision>}, matches: [<Handle>], details: [<Handle>]}, written by every start (Preflight, Execute, Quality check) and removed whenever the Run ends, as run-mode is.

**Why**: TICKET-0176 item 1 wants it for every Run, and the refs hold the Pin of the last Preflight, which an Execute Run must not overwrite. A field in the Task needs no file in runs/, which is gitignored and absent without a Run.

### C2 — 2026-12-30T22:55:20.629154613Z preflight [agent, detailing]

**Question**: Which inputs does start record? [Task]

**Answer**: What the Preflight Pin holds today: the Documents the id inputs name, the Documents and tickets the input globs match, the tickets the Task awaits and the Detail tickets naming it. Plain files, Tasks and from inputs stay outside.

**Why**: Only Documents and tickets have a revision, and the Pin is written from this record, so both must cover the same targets.

### C3 — 2026-12-30T22:55:23.649653349Z preflight [agent, detailing]

**Question**: What does finish pin for an input that a refine of the same Preflight adds or removes? [decision]

**Answer**: refine records what the changed inputs and awaits newly select, at its revision at that moment, and drops the glob matches they no longer select. A target that changed vars render anew for an id input is pinned as it is at finish.

**Why**: start cannot have observed it. Leaving it out would send every Task whose Preflight adds an input, as its Prompt asks, to a second Preflight; pinning it as it is at finish would hide a change between refine and finish.

### C4 — 2026-12-30T22:55:26.648752669Z preflight [agent, detailing]

**Question**: What does finish write when an observed target is gone at the end of the Preflight, or has an older revision than observed? [decision]

**Answer**: The Preflight Pins it can write, but no Preflight Validation Record, and the History line of finish names the targets. The Task then counts as having no Pin and takes a new Preflight. A match that only left the glob keeps its Pin, so it is found as a vanished match.

**Why**: The store refuses a new Pin on a missing target or above its revision, and finish may not be refused for a change (TICKET-0176 item 2). TICKET-0149 item 15 treats what cannot be mapped the same way.

### C5 — 2026-12-30T22:55:29.530861882Z preflight [agent, detailing]

**Question**: How is a match created by an own Run told, and at which revision does it join the Pin? [decision]

**Answer**: Its first History line is the one of revision 1 and carries a run of the Task's own Runs. It joins at its current revision when all content changes since are the Task's own, otherwise at revision 1, so that the foreign change makes the Pin stale. A Detail ticket naming the Task that the Preflight's own Run created is pinned too; one an Execute Run creates still counts as new, unless an input glob matches it.

**Why**: A Document from before TICKET-0160 has a first line that is not its creation. TICKET-0161 exempts the creation, not later changes by others, and speaks of glob matches only.

### C6 — 2026-12-30T22:55:32.439606482Z preflight [agent, detailing]

**Question**: What does the Execute Run's finish name, and how? [Task]

**Answer**: Every change since start that would make a Preflight Pin stale, compared under policy v2 and in the same words (<Handle> r3→r4, new match, vanished match, new Detail ticket, vanished), without the changes of the Task's own Runs, between the summary and the ending of its History line: '; inputs changed since the start: …'. A Failed Run and the finish of a Quality check name nothing.

**Why**: One comparison for the stale check and the report keeps both the same. The ending '; Quality check due' must stay last, since TaskHistory reads it, and TICKET-0176 item 3 names only the Execute Run.

### C7 — 2026-12-30T22:55:35.432504479Z preflight [agent, detailing]

**Question**: What happens to a Run started before this change, and does the policy of the Validation Record change? [Task]

**Answer**: Without the record finish pins the state it finds, as before, and names nothing. The policy stays v2.

**Why**: The Task asks that such Runs still finish. The Pins are read as before; the new rule for own matches only makes fewer Pins stale, for v1 records too.

## History

- 2026-12-30T19:28:43.923862356Z r1 agent:meta create content — created
- 2026-12-30T22:51:58.213328883Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-30T22:55:17.623090280Z agent:coder log lifecycle — decision C1 [agent, detailing]
- 2026-12-30T22:55:20.629154613Z agent:coder log lifecycle — decision C2 [agent, detailing]
- 2026-12-30T22:55:23.649653349Z agent:coder log lifecycle — decision C3 [agent, detailing]
- 2026-12-30T22:55:26.648752669Z agent:coder log lifecycle — decision C4 [agent, detailing]
- 2026-12-30T22:55:29.530861882Z agent:coder log lifecycle — decision C5 [agent, detailing]
- 2026-12-30T22:55:32.439606482Z agent:coder log lifecycle — decision C6 [agent, detailing]
- 2026-12-30T22:55:35.432504479Z agent:coder log lifecycle — decision C7 [agent, detailing]
- 2026-12-30T22:55:41.973903049Z agent:coder log lifecycle — recorded in TICKET-0199: C3, C4, C5
- 2026-12-30T22:55:59.828350195Z r3 agent:coder refine content {description, outputs, inputs} — refined
- 2026-12-30T22:56:04.271493880Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: The Preflight settled the record's form and place, and the gaps on refined, lost and own inputs (TICKET-0199); waiting for approval
- 2026-12-30T22:56:06.849249092Z r5 agent:coder [awaiting-approval → open] approve lifecycle — approved
- 2026-12-30T22:56:18.348206952Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-30T22:58:54.233696749Z agent:coder log lifecycle — Implemented the record at start (ObservedInputs), the pinning and the comparison in PreflightPins, contract and docs; tests next
- 2026-12-30T23:02:40.387251506Z agent:coder log lifecycle — Tests in InputsAtStartCliTest; all tests of the module task pass; full mvn verify next
- 2026-12-30T23:06:36.722152619Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: start records the inputs in inputs-at-start, a Preflight pins that record, an Execute Run's finish names what changed since, and matches created by own Runs join the Pin. Reviewer: see also PreflightPins, ObservedInputs, InputsAtStartCliTest and TICKET-0199, decided by the Agent (refined, lost and own inputs); full mvn verify green, 2345 tests; waiting for review
- 2026-12-30T23:13:33.368437005Z r8 agent:reviewer [in-review → done] review submit lifecycle — approved in REVIEW-0156
