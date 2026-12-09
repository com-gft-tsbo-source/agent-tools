---
id: T-01M906R10DA2KASEYKGKBGGAC3
handle: T-0096
type: task
title: Render a Prompt for a ticket
status: done
revision: 9
created: 2026-12-04T09:39:10.503904700Z
updated: 2026-12-09T13:30:20.497205200Z
author: agent:meta
refs:
  - id: T-01M906QVMN3E91PEKN7VJJEEYH
    rel: depends-on
    handle: T-0095
  - id: TICKET-01M906V39HH12SPYGEXTP69KQV
    rel: input
    handle: TICKET-0139
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPYF8PBAKM6BPHWPWM4Y
    rel: input
    handle: TICKET-0061
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01M8S10AKQ4X70KABSW5C5P8NY
    rel: input
    handle: TICKET-0120
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M906V39HH12SPYGEXTP69KQV
    rel: detailed-by
    handle: TICKET-0139
    pins:
      preflight:
        revision: 3
group: p4
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-4-tool-fixes-and-ticket-prompts.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0139-*.md
  - name: rescope
    glob: roadmap/ticket/TICKET-0061-*.md
  - name: deciding
    glob: roadmap/ticket/TICKET-0120-*.md
outputs:
  - path: types/ticket.schema.json
  - path: tools/template/src/main/resources/openapi.yaml
  - path: tools/roadmap/src/main/resources/openapi.yaml
  - path: architecture/README.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v1
---
Build [Re-scoping P3 and P5 to the Roadmap](roadmap/ticket/TICKET-0061-re-scoping-p3-and-p5-to-the-roadmap.md) item 7 (input `rescope`), the Tool side: the ticket gets an optional field `template` (`at-roadmap ticket create` and `ticket update` set it; `types/ticket.schema.json`); `at-template render --ticket <Handle>` reads the ticket through at-roadmap's contract, never its file, and renders its `template`, else the default of its kind `ticket/<kind>` (`research`, `grilling`, `prototype`, `errand`; a Detail ticket has none and is refused, exit 5), through the usual search path. The ticket's fields, Question and Map are the template's data under `.ticket`; `which` and `lint` take `--ticket` too. The templates themselves come with P9.

Settled in the Preflight:

1. **Search path**: a ticket sets no placeholder; `{group}` and `{role}` have values only from `--group` and `--role`, as without `--task`, so entries holding an unset placeholder are skipped (`ticket/grilling` is found under `prompts/ticket/grilling.md` or `builtin:ticket/grilling.md`).
2. **The data**: `.ticket` holds the ticket's frontmatter as `ticket show` returns it, plus `driver` (the derived one of `ticket show`), `question` (the text of its `## Question` section) and `map` (`{handle, title}` of its part-of Map); not the Resolution or the History. `vars.*` as without `--task` (Workspace config and Brief), then `--var`, `--vars` and `--set` as usual.
3. **The field in at-roadmap**: `template` is refused on a Detail ticket (exit 5), like `driver` and `tasks` on the wrong kinds; `ticket update --template` only while the ticket is `open`, like `--kind`, and `--template ""` clears it; `import-batch` accepts it among its `fields`; at-roadmap does not check that the template exists, at-template reports that when rendering.
4. **Flags and errors**: `--ticket` with `--task` is a usage error (exit 2); `--stage` still needs `--task`; `--template` overrides the ticket's template as it does with `--task`; an unknown ticket is exit 3, passed on from at-roadmap; a Map Handle is exit 2; a ticket in any status renders.
5. **`lint --ticket <Handle>`** lints the one template `render --ticket` would choose (field or kind default); not with template arguments or `--dir` (exit 2); a Detail ticket is refused with exit 5 as in `render`.
6. **Outputs**: besides the schema and at-template's contract, at-roadmap's contract (`--template` on `ticket create` and `ticket update`) and the Tools table in `architecture/README.md`. No new term for `CONTEXT.md`.

Tests: render with a template from the test, by field and by kind default; the refusal for `detail`; a missing template (exit 3); `--ticket` with `--task` (exit 2); an unknown ticket (exit 3); `which` and `lint` with `--ticket`; at-roadmap: `template` on create, update (open only, cleared with `""`), import-batch, and its refusal on a Detail ticket.

## History

- 2026-12-04T09:39:10.456921800Z r1 agent:meta create content — created
- 2026-12-05T09:11:20.597739148Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-05T11:19:41.268118630Z r3 agent:coder refine content {description, outputs} — refined
- 2026-12-05T11:19:48.911577223Z agent:coder log lifecycle — Preflight Q1: a ticket sets no search path placeholder; {group}/{role} only from --group/--role
- 2026-12-05T11:19:51.083884709Z agent:coder log lifecycle — Preflight Q2: .ticket = ticket show frontmatter + driver + question + map {handle,title}; no Resolution/History; vars as without --task
- 2026-12-05T11:19:53.269326227Z agent:coder log lifecycle — Preflight Q3: template refused on Detail tickets (exit 5); ticket update --template only while open, "" clears; import-batch accepts it; existence not checked by at-roadmap
- 2026-12-05T11:19:55.429806740Z agent:coder log lifecycle — Preflight Q4: --ticket with --task exit 2; --stage needs --task; --template overrides; unknown ticket exit 3; Map Handle exit 2; any status renders
- 2026-12-05T11:19:57.583812237Z agent:coder log lifecycle — Preflight Q5: lint --ticket lints the one template render --ticket picks; not with arguments or --dir (exit 2); Detail refused exit 5
- 2026-12-05T11:19:59.727909814Z agent:coder log lifecycle — Preflight Q6: outputs add at-roadmap's openapi.yaml and architecture/README.md; no new CONTEXT.md term
- 2026-12-05T11:20:03.047643912Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight settled six open points with the human (search path placeholders, the .ticket data, the template field's rules in at-roadmap, flag combinations and exit codes, lint --ticket, two more outputs) and refined the description, tests and outputs.; waiting for approval
- 2026-12-05T15:03:35.339425302Z r5 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-05T15:03:42.805027707Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-05T15:05:36.429810631Z agent:coder log lifecycle — at-roadmap: ticket field template (schema, create, update open-only with "" clearing, import-batch, refused on Detail tickets via detailProblems); tests green
- 2026-12-05T15:12:13.677131509Z agent:coder log lifecycle — at-template: --ticket on render, which and lint through port Tickets (AtRoadmapTickets: ticket show + show), usecase TicketPrompts (template or ticket/<kind>, Detail refused, .ticket with driver, question, map); README Tools table and tools/CLAUDE.md updated; mvn verify green
- 2026-12-05T15:12:16.767867940Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: Ticket field template in at-roadmap (create, update open-only, import-batch, refused on Detail tickets) and at-template render/which/lint --ticket via at-roadmap's contract; reviewer: look also at template's new port/adapter/usecase (TicketPrompts.question parses ## Question outside fences), the Detail rule added to RoadmapPolicy.detailProblems (so lint flags it too), README and tools/CLAUDE.md, and note the new test files TicketPromptCliTest and TicketPromptsTest are hidden by the machine-wide /etc/gitexclude 'test/' and need git add -f.; waiting for review
- 2026-12-05T19:05:19.574000010Z r8 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0094
- 2026-12-09T13:30:20.497205200Z r9 human:tsbo migrate lifecycle — moved the Preflight Pin into the refs
