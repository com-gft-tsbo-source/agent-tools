# P2 — spec/ADR Tool + doc store

**Goal**: manage specs, ADRs and all other documents in a Workspace; validate document types and links.

**Scope (outline)**: `spec` Tool (create/list/supersede specs and ADRs), `doc` Tool (store; Agent Commands `find` and `show`: queries by type, status, `--where` on any frontmatter field, links in both directions, `--covers` for evidence, `--grep` on bodies, `json`/`jsonl` output, see [Document queries](tickets/017-document-queries.md); `list`; index with full frontmatter, refreshed incrementally; `lint`/`validate`, incl. printing a type's effective schema and the `stale-evidence` check; `reanchor` for drafts, see [Extensible frontmatter and references](tickets/016-extensible-frontmatter-and-references.md)). Generic `at-doc import <file|dir>` (validate against type schema, assign Document ID, keep Handle if free); import `architecture/adr/*` and hand-written specs into `docs/`; write the framework's Transformation Brief (from VISION.md) and its Transformation Plan (Groups = P2–P6) (see [Self-hosting Workspace](tickets/010-self-hosting-workspace.md)). Schema for `transformation-plan` and `brief` (with `kind`).

**To add detail**: resolve the map's remaining "Spec/ADR tool and document store" fog (commands, spec/ADR templates, lint/validate) once P1's document model is fixed. Built using the P1 Tools.
