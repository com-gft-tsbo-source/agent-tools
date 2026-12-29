---
id: T-01MB139307KR73E6A84YNDDKH8
handle: T-0142
type: task
title: 'Who decided: marks on tickets'
status: done
revision: 8
created: 2026-12-29T14:29:13.355808390Z
updated: 2026-12-29T17:51:40.291448890Z
author: agent:meta
refs:
  - id: T-01MB138ZAFKRFVN83NW08BSSNR
    rel: depends-on
    handle: T-0141
  - id: TICKET-01MB11TTR21NY39YYHSMY6AF4D
    rel: input
    handle: TICKET-0183
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB136VH736HVNZFVGG5B98CH
    rel: input
    handle: TICKET-0184
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB13708DT6HEVWF4RXSRSEJE
    rel: input
    handle: TICKET-0185
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01M8RFVY276DMGAE0M21N6MGQG
    rel: input
    handle: TICKET-0116
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB1CMEH9CXKY3E7EA1WAA84S
    rel: input
    handle: TICKET-0189
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB13708DT6HEVWF4RXSRSEJE
    rel: detailed-by
    handle: TICKET-0185
    pins:
      preflight:
        revision: 4
group: p6b
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-6b-interaction-modes.md
  - name: modes
    glob: roadmap/ticket/TICKET-0183-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0184-*.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0185-*.md
  - name: detail-kind
    glob: roadmap/ticket/TICKET-0116-*.md
  - name: resolve-check
    glob: roadmap/ticket/TICKET-0189-*.md
outputs:
  - path: types/ticket.schema.json
  - path: tools/roadmap/src/main/resources/openapi.yaml
  - path: architecture/README.md
  - path: docs/agents/issue-tracker.md
  - path: CONTEXT.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v2
---
Record on tickets who decided and in which kind of session (`decision` item 9). The rules are [Interaction Modes](roadmap/ticket/TICKET-0183-interaction-modes.md) (input `modes`), [Interaction Modes in the Tools](roadmap/ticket/TICKET-0184-interaction-modes-in-the-tools.md) (input `decision`) and [Marks checked when a Detail ticket is resolved](roadmap/ticket/TICKET-0189-marks-checked-when-a-detail-ticket-is-re.md) (input `resolve-check`); [Detailing P6b](roadmap/ticket/TICKET-0185-detailing-p6b.md) (input `detailing`) says what the Tasks around it do.

- `at-roadmap ticket resolve --session grilling|detailing` writes the field `session` of a Detail ticket and is refused on any other kind (exit 5). It is optional: a Detail ticket without it resolves as before and `lint` says nothing about its marks.
- `ticket resolve --decided-by agent` writes the field `decided-by` of a ticket of any kind but `detail`, whoever the author is, and is refused on a Detail ticket (exit 5). `agent` is the only value; any other is exit 2.
- **The mark rules** of a Detail ticket that has `session`: each top-level numbered item of its `## Resolution` ends in `[user]` or `[agent]`, the mark being the last thing of the item, its sub-bullets and further paragraphs included (`… [user]`, not `… [user].`); nested lists and lists in code blocks do not count as items. `[user]` does not fit `session: detailing`, and a Resolution without any numbered item breaks the rules too.
- `ticket resolve --session` refuses (exit 5, nothing written) a Resolution that breaks the mark rules, naming the items. `lint` warns by the same rules, one warning per ticket and rule that names the numbers of the items; older Detail tickets without the field are not reported.
- Both are Tool fields: a hand edit is an error in `lint` and blocks writes, `ticket update` does not take them, and `import-batch` may not set them. `lint` reports `session` on another kind and `decided-by` on a Detail ticket as errors. `ticket update --kind detail` refuses (exit 5) a resolved grilling ticket that has `decided-by`.
- `at-roadmap show` marks the ticket in Decisions so far, `- [title](link) (decided by the Agent): gist`; `ticket show` gives `decided-by` or `session` at the top level next to `driver`, only when set; `list --filter 'decided-by = agent'` finds it. `frontier` and `graph` stay as they are.
- `CONTEXT.md`: the term Decision Mark also covers the items of a Detail ticket and the Agent's own decision ticket.

Builds on the kind `detail` (input `detail-kind`) and on the Decision Mark of T-0141. Outside its scope: the Prompts and the skill `detailing` (T-0145). Tests: `CliHarness` tests for the fields, the refusals, the mark rules in `ticket resolve` and `lint`, the hand edits, `show`, `ticket show` (both also with `--format md`) and the filter. `types/ticket.schema.json`, the help texts, README's `roadmap` row, `docs/agents/issue-tracker.md` and the template it comes from in `plugins/core/skills/setup-matt-pocock-skills/` follow (with its `ADAPTATIONS.md` and `scripts/skills/refresh.sh`).

## History

- 2026-12-29T14:29:13.306463093Z r1 agent:meta create content — created
- 2026-12-29T17:10:47.497600159Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-29T17:13:09.633452366Z r3 agent:coder refine content {description, outputs, inputs} — refined
- 2026-12-29T17:13:12.231274116Z agent:coder log lifecycle — Preflight Q1 (accepted): --session optional; wrong kind exit 5; --decided-by takes only agent (else exit 2), on every kind but detail, whoever the author
- 2026-12-29T17:13:15.569283984Z agent:coder log lifecycle — Preflight Q2 (accepted): only top-level numbered items of the Resolution count, the mark is the last thing of the item, one warning names the items
- 2026-12-29T17:13:18.683036785Z agent:coder log lifecycle — Preflight Q3 (accepted): [user] under session detailing and a Resolution without numbered items break the mark rules
- 2026-12-29T17:13:21.826211299Z agent:coder log lifecycle — Preflight Q4 (accepted): ticket resolve --session refuses missing marks with exit 5; recorded in TICKET-0189, which amends TICKET-0184
- 2026-12-29T17:13:24.967680874Z agent:coder log lifecycle — Preflight Q5 (accepted): both are Tool fields, not set by import-batch; lint errors on the wrong kind; the migration to detail refuses decided-by
- 2026-12-29T17:13:28.142198273Z agent:coder log lifecycle — Preflight Q6 (accepted): "(decided by the Agent)" after the link in Decisions so far; ticket show has decided-by or session at the top level when set; frontier and graph unchanged
- 2026-12-29T17:13:31.367442572Z agent:coder log lifecycle — Preflight Q7 (accepted): Decision Mark in CONTEXT.md also covers tickets; CONTEXT.md is an output
- 2026-12-29T17:13:36.433712378Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Seven open points settled with the human: the refusals and the mark rules, their check in ticket resolve (TICKET-0189), the fields as Tool fields, how the marks are shown, and Decision Mark in CONTEXT.md; waiting for approval
- 2026-12-29T17:14:10.584019709Z r5 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-29T17:14:28.418531564Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-29T17:17:47.319673225Z agent:coder log lifecycle — Wrote the tests, then session and decided-by in at-roadmap (DecisionMarks, numberedItems in common), schema, help texts and docs; the roadmap tests are green
- 2026-12-29T17:42:33.367461050Z agent:coder log lifecycle — mvn verify green (main as baseline too; only a javadoc line wrapped since); resolve, show, ticket show, list, lint and the help checked with the built launcher, also as md
- 2026-12-29T17:42:38.642928119Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: at-roadmap ticket resolve takes --session (marks on each item of a Detail ticket, checked there and by lint) and --decided-by agent (shown in Decisions so far, ticket show and list). Look also at usecase/DecisionMarks.java, the new MarkdownParser.numberedItems in common, tools/CLAUDE.md, and the adapted tracker doc with its patch; waiting for review
- 2026-12-29T17:51:40.290844076Z r8 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0139
