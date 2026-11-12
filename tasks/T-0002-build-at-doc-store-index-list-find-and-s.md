---
id: T-01M75EDAEBMPR34DPKV7KMWMKQ
handle: T-0002
type: task
title: 'Build at-doc: store, index, list, find and show'
status: open
revision: 3
created: 2026-11-11T13:57:56.827797600Z
updated: 2026-11-12T10:15:24.553302800Z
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
The doc Tool with its two Executables at-doc and at-spec (ADR 0005, tag-selected); the store over docs/<type>/ with an index holding the full frontmatter, refreshed incrementally; reindex; at-doc list and the Agent Commands find and show across all Documents as decided in 'Document queries'; at-spec show and list for spec/adr. See architecture/roadmap/phase-2-specs-and-documents.md and 'Spec/ADR tool and document store'. Add --format jsonl to the dispatcher; at-task list then emits one Task per line with its group ('Managing Groups' item 7).

## History

- 2026-11-11T13:57:56.807410100Z agent:meta — created
- 2026-11-12T09:19:55.117286400Z agent:meta — updated description
- 2026-11-12T10:15:24.546002300Z agent:meta — updated description
