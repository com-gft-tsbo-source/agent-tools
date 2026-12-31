---
id: T-01MB6B2W9NNC68AYCAHBSAEBWR
handle: T-0175
type: task
title: Extractors for source languages
status: draft
revision: 1
created: 2026-12-31T15:21:50.649760294Z
updated: 2026-12-31T15:21:50.649760294Z
author: agent:meta
refs:
  - id: T-01MB6B2S7AWVNYVH0GMMQN4A49
    rel: depends-on
    handle: T-0174
group: p8
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-8-analysis-at-scale-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0214-*.md
  - name: t0210
    glob: roadmap/ticket/TICKET-0210-*.md
  - name: t0018
    glob: roadmap/ticket/TICKET-0018-*.md
outputs:
  - path: tools/facts/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Ship the regex Extractors for Java, Python, JavaScript/TypeScript and C/C++ of [Extractors and chunks](roadmap/ticket/TICKET-0210-extractors-and-chunks.md) item 1 (input `t0210`), on the rules the Task before built: `symbol` with `defines` from its file, and `imports`. `calls` is declared and stays empty (item 2). Settle in the Preflight which symbols count per language and how an import finds the file or symbol it names.

Tests: per language a fixture with the usual forms of declarations and imports, comments and strings that look like them included; what the rules knowingly miss is listed in the help. Test sources are small and made up for the purpose.

## History

- 2026-12-31T15:21:50.596367984Z r1 agent:meta create content — created
