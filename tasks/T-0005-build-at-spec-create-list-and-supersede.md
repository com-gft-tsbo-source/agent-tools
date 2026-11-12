---
id: T-01M75EDBXVBS4069041CR026AX
handle: T-0005
type: task
title: Build the write and lifecycle commands of at-doc and at-spec
status: open
revision: 5
created: 2026-11-11T13:57:58.349731600Z
updated: 2026-11-12T12:24:50.519101800Z
author: agent:meta
refs:
  - id: T-01M75EDAEBMPR34DPKV7KMWMKQ
    rel: depends-on
group: p2
role: coder
rework: 0
attempts: 0
blockers: []
template: work-on-task
outputs:
  - glob: tools/doc/**
  - glob: types/*.body.md
review: human
---
create with body skeletons (dist/types/<type>.body.md, overridable per Workspace, only the title substituted; adr and spec skeletons), revise (records hand edits as a new revision; every Tool write folds them in), submit, approve, rework, supersede (the old Document becomes superseded only when the new one is approved); each Executable writes only its own types and refuses the other's (exit 2). See architecture/roadmap/phase-2-specs-and-documents.md and 'Spec/ADR tool and document store'.

## History

- 2026-11-11T13:57:58.326787200Z agent:meta — created
- 2026-11-12T09:20:06.177986200Z agent:meta — updated title, description
- 2026-11-12T11:27:09.392482300Z agent:meta — updated template
- 2026-11-12T11:28:12.487357800Z agent:meta — updated outputs
- 2026-11-12T12:24:50.519101800Z agent:coder — updated review
