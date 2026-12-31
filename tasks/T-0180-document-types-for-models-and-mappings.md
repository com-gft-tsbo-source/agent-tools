---
id: T-01MB6B3BB608566BAKYC6DPX4W
handle: T-0180
type: task
title: Document Types for models and mappings
status: draft
revision: 1
created: 2026-12-31T15:22:06.058124732Z
updated: 2026-12-31T15:22:06.058124732Z
author: agent:meta
refs:
  - id: T-01MB6B38BZF15YFZ09HQ5MBKV5
    rel: depends-on
    handle: T-0179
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
  - name: t0016
    glob: roadmap/ticket/TICKET-0016-*.md
  - name: t0006
    glob: roadmap/ticket/TICKET-0006-*.md
outputs:
  - path: types/model.schema.json
  - path: types/mapping.schema.json
  - path: types/reflexion.schema.json
  - path: types/view.schema.json
  - path: types/rule.schema.json
  - path: types/glossary.schema.json
rework: 0
attempts: 0
blockers: []
---
Add the Document Types `model`, `mapping`, `reflexion`, `view`, `rule` and `glossary` of [Models, mappings and reflexion](roadmap/ticket/TICKET-0211-models-mappings-and-reflexion.md) (input `t0211`, items 1 to 5, 8 and 9), with their Handle prefixes, rels, owners, Evidence Anchors, confidence and body skeletons, on the extension points of [Extensible frontmatter and references](roadmap/ticket/TICKET-0016-extensible-frontmatter-and-references.md) (input `t0016`). What the frontmatter alone can show is checked by `at-doc lint`: a relation or an `explained` entry that names an unknown element, a mapping that names an element its model lacks. The `reflexion` type is what the next Task writes: settle its fields with that in mind.

Tests: `create`, `revise`, `submit`, `lint` and `find` for each type; each lint error once; the skeletons are valid.

## History

- 2026-12-31T15:22:06.010047325Z r1 agent:meta create content — created
