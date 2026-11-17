# P2 — spec/ADR Tool + doc store

**Goal**: manage specs, ADRs and all other documents in a Workspace; validate document types and links.

Detailed by [Spec/ADR tool and document store](tickets/023-spec-adr-tool-and-document-store.md). Built using the P1 Tools; tracked as Tasks in Group `p2` of the repo Workspace.

## Deliverables

1. **`doc` Tool with two Executables** over one store (`docs/<type>/`, index `.agent-tools/index/documents.json`), tag-selected per [ADR 0005](../adr/0005-tool-with-several-executables.md):
   - `at-spec` writes `spec` and `adr`.
   - `at-doc` writes `brief`, `analysis`, `transformation-plan`, `review-report`, `finding`.
   - Each refuses to write the other's types (exit 2, with a hint naming the right Executable). `task`, `group`, `set`, `loop` stay with `at-task`, `run` with prompt-runner (P3).
2. **Reading** (`at-doc`, store-wide, all types incl. specs and ADRs): Agent Commands `find` and `show`, plus `list`, as decided in [Document queries](tickets/017-document-queries.md); index with the full frontmatter, refreshed incrementally; `reindex`. `at-spec` offers `show` and `list` for its own types.
3. **Writing** (both Executables, each for its own types):
   - `create` writes the file with identity, Handle, frontmatter and a body skeleton, and returns its `path`. Skeletons are static Markdown in `dist/types/<type>.body.md`, overridable in `<ws>/.agent-tools/types/`; only `{{.title}}` is filled in. `adr`: the house format (title, one paragraph context/decision/why, `## Considered Options`, `## Consequences`). `spec`: `## Purpose`, `## Scope`, `## Interface`, `## Behaviour`, `## Acceptance criteria`. Other types get a skeleton when they need one.
   - Drafts are edited directly in the file. `revise <Handle> --revision n` records hand edits as a new revision (validate, normalise Handles, fill hashes, regenerate link definitions, `revision`++); without hand edits it changes nothing. Every Tool write folds in pending hand edits the same way. The index records each Document's written state, so a hand edit of a Tool field (`id`, `handle`, `type`, `revision`, `created`, `author`, `status`, transition fields) refuses writes, and a hand edit of a frozen Document is a lint error ([Document lifecycle details](tickets/031-document-lifecycle-details.md)).
   - Lifecycle, each with `--revision`: `submit` (draft→review) and `approve` (draft or review→approved), both refused on the lint errors of the Document incl. stale evidence; `rework` (review→draft); `supersede <Handle>` on a draft, review or approved Document (new draft with a `supersedes` ref and the old body; one open successor at a time; the predecessor is frozen and becomes `superseded` only when the new one is approved; approving it flips the whole `supersedes` chain, see [Supersede chains and the written state](tickets/034-supersede-chains-and-written-state.md)). Transitions are recorded in `submitted`, `reworked`, `approved`, `superseded` (`{by, at, revision}`); `author` stays the creator. The doc Tool checks no roles; review gates stay with `at-task`.
   - `reanchor` for drafts ([Extensible frontmatter and references](tickets/016-extensible-frontmatter-and-references.md)).
   - Agent Commands: `create`, `revise`, `submit`, `reanchor` (plus `find`, `show`, `lint`, `validate`; see [Checking Documents](tickets/029-checking-documents.md)). `approve`, `rework`, `supersede` are not.
4. **Checking**: `validate <file|Handle>…` checks the effective schema only, also for files outside the store. `lint [<Handle>…]` (the whole Workspace without arguments) adds resolving refs, declared body link names, `stale-evidence`, unnormalised Handles, Finding Kinds ([Structured Findings](tickets/019-structured-findings.md)), duplicate Handles and evidence paths pointing at Documents; each issue has a severity, exit 5 on errors. `schema [<type>…] [--kind <name>]` prints effective schemas, all without a type; `--kind` narrows a Finding's items to its kind ([Checking Documents](tickets/029-checking-documents.md)). Store-wide in `at-doc`; `at-spec lint` for its own types.
5. **Import**: `import <file|dir>` in each Executable for its own types: validate against the type schema, assign Document ID and revision 1, keep the Handle if free. Atomic: a source holding a foreign type is refused as a whole (exit 2, listing the files).
6. **`at-task` through `at-doc`**: a port `Documents` in `at-task` whose adapter calls `at-doc` in-process through its contract (`find`, `show`, `lint`, `approve` for Findings; [In-process calls between Tools](tickets/040-in-process-calls-between-tools.md), [ADR 0006](../adr/0006-tools-call-each-other-through-their-contract.md)). `at-task` no longer reads `docs/` through `DocumentStore`: one lazy `find` per invocation, `show` for bodies, and `finish` lints the Run's Findings with `at-doc lint` before approving them ([Handing at-task's Document reads to at-doc](tickets/035-handing-document-reads-to-at-doc.md), [Gaps in handing Document reads to at-doc](tickets/038-at-doc-handover-gaps.md), [Refinements to handing Document reads to at-doc](tickets/039-at-doc-handover-refinements.md)). A render starts `at-doc` only when its template uses a `vars` key that only the Brief or the workspace config holds. `review submit` refuses a Review Report still in `draft` (exit 5) and never changes it; the reviewer runs `at-doc submit` first ([Submitting a Review Report](tickets/030-submitting-a-review-report.md)).
7. **Self-hosting content**: `at-spec import architecture/adr` moves the hand-written ADRs to `docs/adr/`, with the links in VISION, README and the phase files updated in the same change (closed tickets keep theirs); afterwards ADRs and specs are created only through `at-spec`. Schemas for `brief` (with `kind`) and `transformation-plan`. The framework's Transformation Brief (from VISION.md) and its Transformation Plan (Groups = P2–P6), see [Self-hosting Workspace](tickets/010-self-hosting-workspace.md).

## Done when

1. `at-spec` and `at-doc` exist as Executables of the `doc` Tool and pass the startup contract checks; each refuses writes of the other's types.
2. `find`, `show` and `list` behave as in Document queries; the index refreshes incrementally and `reindex` rebuilds it.
3. The write and lifecycle commands work in both Executables with `--revision`; hand edits are folded in; superseding flips the old Document only on approval.
4. `lint`, `validate`, `schema` and `reanchor` work, including the `stale-evidence` and Finding Kind checks.
5. `import` is atomic, keeps Handles and assigns revision 1.
6. `at-task` reads and approves Documents only through `at-doc`; `review submit` refuses a draft Review Report.
7. The ADRs live in `docs/adr/`, created and changed from now on only through `at-spec`.
8. The framework's Brief and Transformation Plan are approved in `docs/`.
9. `mvn verify` is green; README's Tools table lists the `doc` Tool with both Executables.
