---
id: T-01M906R10DA2KASEYKGKBGGAC3
handle: T-0096
type: task
title: Render a Prompt for a ticket
status: draft
revision: 1
created: 2026-12-04T09:39:10.503904700Z
updated: 2026-12-04T09:39:10.503904700Z
author: agent:meta
refs:
  - id: T-01M906QVMN3E91PEKN7VJJEEYH
    rel: depends-on
    handle: T-0095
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
rework: 0
attempts: 0
blockers: []
---
Build [Re-scoping P3 and P5 to the Roadmap](roadmap/ticket/TICKET-0061-re-scoping-p3-and-p5-to-the-roadmap.md) item 7 (input `rescope`), the Tool side: the ticket gets an optional field `template` (`at-roadmap ticket create` and `ticket update` set it; `types/ticket.schema.json`); `at-template render --ticket <Handle>` reads the ticket through at-roadmap's contract, never its file, and renders its `template`, else the default of its kind `ticket/<kind>` (`research`, `grilling`, `prototype`, `errand`; a Detail ticket has none and is refused, exit 5), through the usual search path. The ticket's fields, Question and Map are the template's data under `.ticket`; `which` and `lint` take `--ticket` too. The templates themselves come with P9.

Tests: render with a template from the test, by field and by kind default; the refusal for `detail`; a missing template (exit 3).

## History

- 2026-12-04T09:39:10.456921800Z r1 agent:meta create content — created
