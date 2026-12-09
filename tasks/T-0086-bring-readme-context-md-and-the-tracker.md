---
id: T-01M8Y59YJ9TMWPWXSS6RM8RN39
handle: T-0086
type: task
title: Bring README, CONTEXT.md and the tracker doc up to P3
status: done
revision: 9
created: 2026-12-03T14:35:31.815753300Z
updated: 2026-12-09T13:30:20.293609400Z
author: agent:meta
refs:
  - id: T-01M8S4EP5B25EPNHTNS1NMJ1H9
    rel: depends-on
    handle: T-0077
  - id: REVIEW-01M8Y4FG4TQA1JQPPSH35ADS0H
    rel: input
    handle: REVIEW-0079
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPYG09AYKC45B6VTXV1E
    rel: input
    handle: TICKET-0080
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M8RFVY276DMGAE0M21N6MGQG
    rel: input
    handle: TICKET-0116
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8S10AKQ4X70KABSW5C5P8NY
    rel: input
    handle: TICKET-0120
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8S45QKDXVXCCJXP4VT5YXMB
    rel: input
    handle: TICKET-0121
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8S45RKQ6PNEH39H1F1JJQRH
    rel: input
    handle: TICKET-0122
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8V0PQ676876YTC28W9EB2EA
    rel: input
    handle: TICKET-0123
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8VA9EMYT3VP2V8Q7FQGCX7D
    rel: input
    handle: TICKET-0124
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8VAA38WWN8HVR4JSZ4MMC0P
    rel: input
    handle: TICKET-0125
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01M8VDB1WR1DS06G7W62E55S3J
    rel: input
    handle: TICKET-0126
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8VFED6GV3QYFKPX4RN6T65F
    rel: input
    handle: TICKET-0127
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8VHZ0DH385B7BBTTJ9BJKZP
    rel: input
    handle: TICKET-0128
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01M8VM5J7HD1YW3AGV4VTZHJ6V
    rel: input
    handle: TICKET-0129
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01M8VPMYZP3PT3N4DHJEAHSDPJ
    rel: input
    handle: TICKET-0130
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8VPN4MQR3FE67KPW9H3ZMQH
    rel: input
    handle: TICKET-0131
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01M8XR0XEZQ8FSJNR4J1D6T85A
    rel: input
    handle: TICKET-0132
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8XZ02R85S1MYVEN836NK10P
    rel: input
    handle: TICKET-0135
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: ADR-01M8TWYB8VP65FGSC8XR83F7G9
    rel: input
    handle: ADR-0010
    via:
      - id
    pins:
      preflight:
        revision: 4
group: p3
role: meta
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: review
    glob: architecture/roadmap/reviews/phase-3-review.md
  - name: decisions
    glob: docs/review-report/REVIEW-0079-*.md
  - name: phase
    glob: architecture/roadmap/phase-3-preflight-and-waits.md
  - name: tickets
    glob: roadmap/ticket/TICKET-{0080,0116,0120,0121,0122,0123,0124,0125,0126,0127,0128,0129,0130,0131,0132,0135}-*.md
  - name: adr-stop
    id: ADR-0010
outputs:
  - path: architecture/README.md
  - path: CONTEXT.md
  - path: docs/agents/issue-tracker.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v1
---
Fix findings 1, 2 and 11 of the P3 review (input `review`), decided as proposed in REVIEW-0079 (input `decisions`). Change no code; read the commands from `dist/bin/at-<tool> --help` after `mvn verify`.

## Scope

1. **README's Tools table** (finding 1, Drift rows 1-2), `architecture/README.md`: the `task` row gains `preflight`, `refine`, `create --no-preflight`, `update --preflight none`, `--awaits` and the Stage in `list`, and loses `reopen-to` as a command (it is a Review Report field, set through `at-review create --field reopen-to=draft`); the `roadmap` row gains the kind `detail` with `--tasks`, "Details" in `show`, "Detailed by" in `ticket show` and `ticket update --kind detail`; the `review` row gains the approval on submit of [Faster approvals with at-review](roadmap/ticket/TICKET-0123-faster-approvals-with-at-review.md). Keep each row as terse as the others.
2. **`CONTEXT.md`** (finding 2, Drift rows 3-7):
   - Update eight entries: Preflight (the default for every Task with a prompt, only the human omits it; it names the Preflight Prompt), Detailing (it is the Task's Preflight), History (one line grammar for every store, with operation and class `content | lifecycle`), Ready Task (no unresolved ticket that concerns it), Blocker (it stops the line until the human triages it, ADR-0010), Agent Command (Prompt Templates may also hand a `! at-…` command to the human, TICKET-0130), Pin (the Preflight Pin is a frontmatter field) and Draft (`approve` releases only a Draft without a Preflight, which only the human creates; TICKET-0127, TICKET-0121).
   - Add six entries, as the human chose in this Task's Preflight (the P3 tickets said "No new term"): Preflight Pin, Preflight Run, Execute Run, Ticket wait (`awaits` and an input glob matching an unresolved ticket), Two-phase stop (ADR-0010; it names `next`'s `waiting-for-human` list) and Awaiting Approval (a Task state, like In Review). Preflight Prompt and `waiting-for-human` get no entry of their own.
   - Word every entry from the ticket or ADR that decides it (inputs `tickets`, `adr-stop`), in the entry format of the file (definition, `_Avoid_` line), each in the section where its neighbours stand.
3. **The tracker doc** (finding 11, Drift row 10), `docs/agents/issue-tracker.md` line 33: `ticket update` also takes `--map`, `--kind`, `--driver`, `--ref` and `--tasks`, and turns a resolved grilling ticket into a Detail ticket with `--kind detail --tasks` ([Detailing T-0076](roadmap/ticket/TICKET-0135-detailing-t-0076-migrating-resolved-tick.md)); one line.

Test: `at-doc lint` and `at-task lint` stay as clean as before; every command named in the README row exists in `--help`.

Findings 7, 10, 12 and 16 (`VISION.md`, `CLAUDE.md`, the phase file, the open tickets) belong to T-0078, not to this Task.

## History

- 2026-12-03T14:35:31.748032300Z r1 agent:meta create content — created
- 2026-12-03T15:10:08.141471800Z r2 agent:meta [draft → in-progress] start lifecycle — started
- 2026-12-04T07:53:21.649491200Z agent:meta log lifecycle — Preflight decision: CONTEXT.md gains entries Preflight Pin, Preflight Run, Execute Run, Ticket wait, Two-phase stop and Awaiting Approval (the P3 tickets said No new term; the human chose these); Preflight Prompt is named in Preflight, waiting-for-human in Two-phase stop or Ready Task, neither an entry of its own
- 2026-12-04T07:53:25.323450100Z agent:meta log lifecycle — Preflight decision: inputs gain TICKET-0122, 0125, 0126, 0131 in the tickets glob and ADR-0010 as input adr
- 2026-12-04T07:53:29.204303800Z agent:meta log lifecycle — Preflight decision: the Draft entry of CONTEXT.md is updated too (approve releases only a Draft without a Preflight), worded from TICKET-0127 and TICKET-0121
- 2026-12-04T07:54:04.612191700Z r3 agent:meta refine content {description, inputs} — refined
- 2026-12-04T07:54:10.174862300Z r4 agent:meta [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight: the human chose six new CONTEXT.md entries, Draft joins the updated entries, and ADR-0010 and TICKET-0122, 0125, 0126, 0131 became inputs; waiting for approval
- 2026-12-04T08:06:04.011218300Z r5 human:tsbo [awaiting-approval → open] approve lifecycle — approved
- 2026-12-04T08:06:20.683520300Z r6 agent:meta [open → in-progress] start lifecycle — started
- 2026-12-04T08:07:00.801622200Z agent:meta log lifecycle — README Tools table rows task, review, roadmap and the tracker doc's ticket update line brought up to P3
- 2026-12-04T08:08:27.596671900Z agent:meta log lifecycle — CONTEXT.md: eight entries updated (Pin, Detailing, Draft, History, Blocker, Agent Command, Ready Task, Preflight), six added (Ticket wait, Two-phase stop, Awaiting Approval, Preflight Pin, Preflight Run, Execute Run); lints clean, README commands checked against --help
- 2026-12-04T08:08:31.521192800Z r7 agent:meta [in-progress → in-review] finish lifecycle — finished: Brought README's task, review and roadmap rows, CONTEXT.md (eight entries updated, six added) and the tracker doc's ticket update line up to P3; a reviewer should check the wording of the six new CONTEXT.md entries against their tickets and the length of README's task row.; waiting for review
- 2026-12-04T08:13:38.505480600Z r8 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0082
- 2026-12-09T13:30:20.293609400Z r9 human:tsbo migrate lifecycle — moved the Preflight Pin into the refs
