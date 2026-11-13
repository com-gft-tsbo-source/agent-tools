---
id: T-01M75EDBXVBS4069041CR026AX
handle: T-0005
type: task
title: Build the write and lifecycle commands of at-doc and at-spec
status: open
revision: 6
created: 2026-11-11T13:57:58.349731600Z
updated: 2026-11-13T08:36:34.003631300Z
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
  - glob: tools/common/**
  - glob: types/*.body.md
  - glob: types/document.schema.json
review: human
inputs:
  - glob: architecture/roadmap/phase-2-specs-and-documents.md
    name: phase
  - glob: architecture/roadmap/tickets/031-document-lifecycle-details.md
    name: lifecycle
  - glob: architecture/roadmap/tickets/023-spec-adr-tool-and-document-store.md
    name: doc-tool
  - glob: architecture/roadmap/tickets/006-document-identity-and-types.md
    name: identity
  - glob: architecture/roadmap/tickets/016-extensible-frontmatter-and-references.md
    name: refs-evidence
  - glob: architecture/roadmap/tickets/029-checking-documents.md
    name: checks
  - glob: architecture/roadmap/tickets/030-submitting-a-review-report.md
    name: review-report
---
Build the write and lifecycle commands of at-doc and at-spec, each only for its own types (Scope.writes; another type is refused with exit 2, naming the right Executable). The inputs decide the rules; 'Document lifecycle details' settles every point the others leave open.

Scope:
- at-spec create (at-doc create exists since T-0013) with the skeletons types/adr.body.md (house format: title, one paragraph each for context, decision and why, '## Considered Options', '## Consequences') and types/spec.body.md ('## Purpose', '## Scope', '## Interface', '## Behaviour', '## Acceptance criteria'); only the title placeholder is filled in.
- revise, submit, approve, rework and supersede in both Executables, all with --revision (a stale one is a conflict, exit 4). Agent Commands (x-agent): create, revise, submit, reanchor; not approve, rework, supersede.
- The written state in the index (file hash and Tool fields, recorded by every Tool write in DocumentStore), the checks built on it in revise, every other write and lint, and the transition fields submitted, reworked, approved, superseded in types/document.schema.json.
- Every write folds pending hand edits in as revise does; make reanchor follow the same rules.

Build on what exists: DocumentStore.update in common; Scope, Drafts, Checks and Imports in tools/doc. Write the use cases so that both Executables only wire them with their Scope. Name any change to tools/common in the finish summary.

Tests, test-first and end to end through CliHarness in a scratch Workspace, at least:
- an ADR through the whole lifecycle with at-spec: create, hand edit, revise, submit, rework, submit, approve; revise without a hand edit changes nothing
- a hand edit of status refused by the next write; a hand edit of an approved Document reported by lint
- submit and approve refused on stale-evidence; approve straight from draft
- a stale --revision
- supersede of an approved and of a draft Document: one open successor, the predecessor frozen, superseded only when the successor is approved, transition fields filled in
- another Executable's type refused in both directions
- a Review Report with at-doc create, then submit
Every Document a test writes passes at-doc lint and at-doc validate. Check the --format md output of every new command.

## History

- 2026-11-11T13:57:58.326787200Z agent:meta — created
- 2026-11-12T09:20:06.177986200Z agent:meta — updated title, description
- 2026-11-12T11:27:09.392482300Z agent:meta — updated template
- 2026-11-12T11:28:12.487357800Z agent:meta — updated outputs
- 2026-11-12T12:24:50.519101800Z agent:coder — updated review
- 2026-11-13T08:36:34.001626600Z agent:meta — updated inputs, outputs, description
