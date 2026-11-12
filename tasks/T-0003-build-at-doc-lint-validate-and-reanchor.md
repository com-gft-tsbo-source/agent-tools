---
id: T-01M75EDAYBT38V6RZFWDBQE0NS
handle: T-0003
type: task
title: Build lint, validate, schema and reanchor
status: open
revision: 5
created: 2026-11-11T13:57:57.341074200Z
updated: 2026-11-12T12:24:48.553724600Z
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
review: human
---
at-doc validate (effective schema only, also for files outside the store), lint (all checks incl. stale-evidence and Finding Kinds, severity per issue, exit 5 on errors), schema <type>; at-spec lint for its own types; reanchor in both Executables for drafts of their own types. See architecture/roadmap/phase-2-specs-and-documents.md and 'Spec/ADR tool and document store'.

## History

- 2026-11-11T13:57:57.319711100Z agent:meta — created
- 2026-11-12T09:19:55.618590400Z agent:meta — updated title, description
- 2026-11-12T11:27:07.565274300Z agent:meta — updated template
- 2026-11-12T11:28:10.618644500Z agent:meta — updated outputs
- 2026-11-12T12:24:48.549650800Z agent:coder — updated review
