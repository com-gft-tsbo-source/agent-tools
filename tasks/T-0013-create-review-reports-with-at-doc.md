---
id: T-01M782EN0CM5S367Q0X0WMPFTX
handle: T-0013
type: task
title: Create Review Reports with at-doc
status: done
revision: 5
created: 2026-11-12T14:26:40.794942700Z
updated: 2026-11-12T14:57:58.461634200Z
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
- 2026-11-12T14:33:58.941476500Z agent:coder — started
- 2026-11-12T14:45:15.253353100Z agent:coder — Decided with the human: create takes --type, --title, --ref <rel>=<Handle>[:<name>] and --field <key>=<value>; refs/evidence/structured fields via --body. review-report skeleton: # {{.title}}, Summary, Findings, Requested changes.
- 2026-11-12T14:45:15.960435600Z agent:coder — finished: at-doc create for at-doc's types: Drafts.create(Scope, NewDraft) writes a draft with identity, Handle, refs, fields and the body skeleton (<ws>/.agent-tools/types then dist/types, only {{.title}} filled) and returns {handle, id, type, title, status, revision, path}. Foreign or unknown type, reserved field or malformed --ref exit 2; unresolved refs or schema breaks exit 5, nothing written. Tests: DocCliTest.Create (lint and validate clean, md output), RefArgumentTest. mvn verify green.; waiting for review
- 2026-11-12T14:57:58.459811200Z human:tsbo — approved in REVIEW-0007
