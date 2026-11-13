---
id: T-01M75EDBXVBS4069041CR026AX
handle: T-0005
type: task
title: Build the write and lifecycle commands of at-doc and at-spec
status: done
revision: 10
created: 2026-11-11T13:57:58.349731600Z
updated: 2026-11-13T10:54:52.836391100Z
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
  - name: phase
    glob: architecture/roadmap/phase-2-specs-and-documents.md
  - name: lifecycle
    glob: architecture/roadmap/tickets/031-document-lifecycle-details.md
  - name: chains
    glob: architecture/roadmap/tickets/034-supersede-chains-and-written-state.md
  - name: doc-tool
    glob: architecture/roadmap/tickets/023-spec-adr-tool-and-document-store.md
  - name: identity
    glob: architecture/roadmap/tickets/006-document-identity-and-types.md
  - name: refs-evidence
    glob: architecture/roadmap/tickets/016-extensible-frontmatter-and-references.md
  - name: checks
    glob: architecture/roadmap/tickets/029-checking-documents.md
  - name: review-report
    glob: architecture/roadmap/tickets/030-submitting-a-review-report.md
---
Build the write and lifecycle commands of at-doc and at-spec, each only for its own types (Scope.writes; another type is refused with exit 2, naming the right Executable). The inputs decide the rules: 'Document lifecycle details' settles what the older tickets leave open, and 'Supersede chains and the written state' settles what it leaves open in turn.

Scope:
- at-spec create (at-doc create exists since T-0013) with the skeletons types/adr.body.md (house format, as in architecture/adr: title, one paragraph each for context, decision and why, '## Considered Options', '## Consequences') and types/spec.body.md ('## Purpose', '## Scope', '## Interface', '## Behaviour', '## Acceptance criteria'). Only the title placeholder is filled in.
- revise, submit, approve, rework and supersede in both Executables. Each takes <document> and --revision (a stale one is a conflict, exit 4) and returns {handle, id, type, status, revision, path}. revise adds changed. supersede returns the new draft with supersedes, and approve adds superseded (the Handles it flipped). Agent Commands (x-agent): create, revise, submit, reanchor; not approve, rework, supersede.
- The written state: DocumentStore records the file hash and the Tool fields on every write, for every store (Tasks too), and keeps the record when refresh re-reads a changed file; after reindex it is gone. DocumentStore offers the comparison. Only the doc Tool's use cases and lint call it; at-task keeps its behaviour (T-0006 moves the approval of Findings to at-doc approve).
- The checks built on it: revise without a hand edit changes nothing; a hand edit of a Tool field refuses every write (exit 5); revise and reanchor only on a draft without an open successor; lint reports a hand edit of a frozen Document as an error. submit and approve are refused on the lint errors of the Document. A hand edit of a review Document therefore blocks approve until rework.
- Supersede chains: approving a Document flips every Document behind it in its supersedes chain that is not superseded yet, each with superseded.successor naming its direct successor, and folds their hand edits in. A Tool-field edit in any of them refuses the approve and nothing is written.
- The transition fields submitted, reworked, approved, superseded ({by, at, revision}, superseded also successor) in types/document.schema.json, as Tool fields.
- Every write folds pending hand edits in as revise does. Make reanchor follow the same rules.

Build on what exists: DocumentStore.update in common; Scope, Drafts, Checks and Imports in tools/doc. Write the use cases so that both Executables only wire them with their Scope. Name any change to tools/common in the finish summary.

Tests, test-first and end to end through CliHarness in a scratch Workspace, at least:
- an ADR through the whole lifecycle with at-spec: create, hand edit, revise, submit, rework, submit, approve; revise without a hand edit changes nothing
- a hand edit of status refused by the next write; a hand edit of an approved Document reported by lint; a hand edit of a review Document blocks approve
- submit and approve refused on stale-evidence; approve straight from draft
- a stale --revision
- supersede of an approved and of a draft Document: one open successor, the predecessor frozen, superseded only when the successor is approved, transition fields filled in
- a chain A, B, C: approving C flips A and B with their direct successors; a second supersede of A is refused while B or C is open; a Tool-field edit in A refuses the approve of C and writes nothing
- a hand edit kept across a refresh is still detected; after reindex the checks are skipped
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
- 2026-11-13T10:26:55.864358700Z agent:meta — updated inputs, outputs, description
- 2026-11-13T10:30:04.749760300Z agent:coder — started
- 2026-11-13T10:37:49.080164800Z agent:coder — Written state in DocumentStore (index entry 'written', kept across refresh, handEdit); Lifecycle use case (revise, submit, approve, rework, supersede) with chain flips; Writes guards shared with reanchor and lint; contract, skeletons, transition fields; LifecycleCliTest green
- 2026-11-13T10:40:44.249825700Z agent:coder — finished: Built revise, submit, approve, rework, supersede (with chain flips) and at-spec create in both Executables on the new written state (tools/common: DocumentIndex.Entry.written and Written, DocumentStore.TOOL_FIELDS, HandEdit and handEdit, recording in every write, kept across refresh); outside the outputs: the reindex-equality tests in tools/task (TaskCliTest, SetsAndLoopsCliTest) and DocumentStoreTest now ignore the written state, and tools/CLAUDE.md names Lifecycle and Writes; open: supersede copies evidence hashes as they are, so a predecessor with stale evidence cannot be superseded until the store's hash check is settled.; waiting for review
- 2026-11-13T10:47:08.827795900Z agent:coder — Human decided: supersede keeps copying Evidence Anchors with their hashes, so a stale one rejects the successor. Documented in the contract, named violations in the refusal, test aStaleAnchorIsCopiedWithItsHashAndRejectsTheSuccessor; mvn verify green.
- 2026-11-13T10:54:52.827245600Z human:tsbo — approved in REVIEW-0009
