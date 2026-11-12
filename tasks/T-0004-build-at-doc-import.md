---
id: T-01M75EDBCCSNPX4FMGYVZZPX23
handle: T-0004
type: task
title: Build import in at-doc and at-spec
status: open
revision: 5
created: 2026-11-11T13:57:57.788802200Z
updated: 2026-11-12T12:24:49.539734300Z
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
import <file|dir> in each Executable for its own types: validate against the type schema, assign Document ID and revision 1, keep the Handle if free; atomic, refuse a source holding a foreign type (exit 2, listing the files). See architecture/roadmap/phase-2-specs-and-documents.md and 'Spec/ADR tool and document store'.

## History

- 2026-11-11T13:57:57.768383200Z agent:meta — created
- 2026-11-12T09:19:56.086529100Z agent:meta — updated title, description
- 2026-11-12T11:27:08.489022300Z agent:meta — updated template
- 2026-11-12T11:28:11.580215700Z agent:meta — updated outputs
- 2026-11-12T12:24:49.539734300Z agent:coder — updated review
