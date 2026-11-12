---
id: T-01M75EDAYBT38V6RZFWDBQE0NS
handle: T-0003
type: task
title: Build lint, validate, schema and reanchor
status: open
revision: 2
created: 2026-11-11T13:57:57.341074200Z
updated: 2026-11-12T09:19:55.618590400Z
author: agent:meta
refs:
  - id: T-01M75EDAEBMPR34DPKV7KMWMKQ
    rel: depends-on
group: p2
role: coder
rework: 0
attempts: 0
blockers: []
---
at-doc validate (effective schema only, also for files outside the store), lint (all checks incl. stale-evidence and Finding Kinds, severity per issue, exit 5 on errors), schema <type>; at-spec lint for its own types; reanchor in both Executables for drafts of their own types. See architecture/roadmap/phase-2-specs-and-documents.md and 'Spec/ADR tool and document store'.

## History

- 2026-11-11T13:57:57.319711100Z agent:meta — created
- 2026-11-12T09:19:55.618590400Z agent:meta — updated title, description
