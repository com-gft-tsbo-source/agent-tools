---
id: T-01MB6B3EKQABDJ1JNY27GZMWP0
handle: T-0181
type: task
title: 'at-reflexion: comparison and report'
status: draft
revision: 1
created: 2026-12-31T15:22:09.403658904Z
updated: 2026-12-31T15:22:09.403658904Z
author: agent:meta
refs:
  - id: T-01MB6B3BB608566BAKYC6DPX4W
    rel: depends-on
    handle: T-0180
group: p8
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-8-analysis-at-scale-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0214-*.md
  - name: t0211
    glob: roadmap/ticket/TICKET-0211-*.md
  - name: t0018
    glob: roadmap/ticket/TICKET-0018-*.md
  - name: t0016
    glob: roadmap/ticket/TICKET-0016-*.md
outputs:
  - path: tools/reflexion/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Build the Tool `reflexion` with the Executable `at-reflexion` as [Models, mappings and reflexion](roadmap/ticket/TICKET-0211-models-mappings-and-reflexion.md) items 6 to 9 decide (input `t0211`): it reads the Facts through `at-facts` and the Documents through `at-doc`, compares, and writes a `reflexion` Document with convergences, divergences (explained ones apart), absences, each with the Facts behind it, and the unmapped files inside `covers`. Add the module as `tools/CLAUDE.md` says under "Adding a Tool".

Tests: a fixture with all three verdicts, an explained divergence, a relation kind the model does not expect, a symbol that takes its file's element, an entity two mapping entries match, unmapped files in and outside `covers`, and a Target Source root beside the legacy one; the same inputs give the same report; a report cannot be revised. Test sources are small and made up for the purpose.

## History

- 2026-12-31T15:22:09.353228120Z r1 agent:meta create content — created
