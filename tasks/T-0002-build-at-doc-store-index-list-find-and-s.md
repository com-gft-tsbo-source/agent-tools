---
id: T-01M75EDAEBMPR34DPKV7KMWMKQ
handle: T-0002
type: task
title: 'Build at-doc: store, index, list, find and show'
status: open
revision: 1
created: 2026-11-11T13:57:56.827797600Z
updated: 2026-11-11T13:57:56.827797600Z
author: agent:meta
refs:
  - rel: depends-on
    id: T-01M75ED9XBCKMG3J9JD04A61S3
group: p2
role: coder
rework: 0
attempts: 0
blockers: []
---
The doc Tool owns docs/<type>/ through DocumentStore with an index holding the full frontmatter, refreshed incrementally; list; Agent Commands find and show as decided in 'Document queries' (--where, links both ways, --covers, --grep, json/jsonl). See architecture/roadmap/phase-2-specs-and-documents.md and the tickets it links.

## History

- 2026-11-11T13:57:56.807410100Z agent:meta — created
