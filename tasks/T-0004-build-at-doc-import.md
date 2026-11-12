---
id: T-01M75EDBCCSNPX4FMGYVZZPX23
handle: T-0004
type: task
title: Build import in at-doc and at-spec
status: done
revision: 8
created: 2026-11-11T13:57:57.788802200Z
updated: 2026-11-12T17:17:40.808138600Z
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
- 2026-11-12T15:11:36.543049100Z agent:coder — started
- 2026-11-12T15:11:37.068573900Z agent:coder — Decided with the human: import copies (deleting stays in T-0007); keeps title/status/author/created/refs/evidence/own fields, sets id, revision 1, updated, date-only created -> T00:00:00Z, given id/revision is a violation; a taken Handle is renumbered and reported, refs and relative body links follow; files without frontmatter/type reject the source (exit 5); only *.md directly in a directory.
- 2026-11-12T15:19:54.248724800Z agent:coder — finished: at-doc import and at-spec import over one use case (usecase.Imports, wired per Scope): file or *.md in a directory, all or none; foreign type exit 2 per file with the right Executable; no frontmatter/type, own id/revision, missing created/refs, unresolved refs and schema breaks exit 5 per file; Handles kept when free, else renumbered (reported), refs and relative body links follow (domain.RelativeLinks); date-only created -> T00:00:00Z; revision 1; source stays. common: DocumentStore.check/createAll/nextHandle/fileName, NewDocument.created. Tested in DocCliTest.Import (incl. lint+validate of imports, md output), RelativeLinksTest, DocumentStoreTest.CreatingSeveral; tried on copies of architecture/adr in a scratch Workspace (5 ADRs, lint/validate clean).; waiting for review
- 2026-11-12T17:17:40.808138600Z human:tsbo — approved in REVIEW-0008
