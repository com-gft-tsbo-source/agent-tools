---
id: T-01M782EN0CM5S367Q0X0WMPFTX
handle: T-0013
type: task
title: Create Review Reports with at-doc
status: open
revision: 2
created: 2026-11-12T14:26:40.794942700Z
updated: 2026-11-12T14:26:49.433902Z
author: agent:meta
refs:
  - id: T-01M75EDAYBT38V6RZFWDBQE0NS
    rel: depends-on
group: p2
role: coder
template: work-on-task
review: human
outputs:
  - glob: tools/doc/**
rework: 0
attempts: 0
blockers: []
order: 3.5
---
Pulled forward from deliverable 3 because hand-written Review Reports are error-prone: at-doc create for at-doc's types, used first for review-report. Writes identity, Handle, frontmatter (refs such as reviews -> the Task, verdict) and a body skeleton, returns the path; refuses another Executable's type (exit 2, naming it). Whether at-task review submit should create the report itself is decided when at-task hands its Document writes to at-doc (T-0006). See architecture/roadmap/phase-2-specs-and-documents.md and 'Spec/ADR tool and document store'.

## History

- 2026-11-12T14:26:40.780255Z agent:meta — created
- 2026-11-12T14:26:49.433902Z agent:meta — moved before T-0004
