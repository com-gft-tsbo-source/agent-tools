---
id: 16
title: Extensible frontmatter and references
labels: [wayfinder:grilling]
status: open
assignee:
blocked_by: []
---

## Question

A later extension of the framework (source-only reconstruction of large legacy codebases: extracted facts, high-level models, mappings, business rules) needs Documents that carry claims about Legacy Source, each backed by evidence and a confidence. Legacy Source is not a Document, so today's `refs` cannot point at it, and [Document identity and types](006-document-identity-and-types.md) fixes a closed `rel` list. Which extension points should P1's Document handling build in now, so that this extension (and Workspace-defined types) needs no rework of `common`?

- **Additional frontmatter fields**: do per-type schemas reject unknown fields, allow them freely, or allow them only in a reserved namespace (e.g. `x-…` or an `ext:` map)? How does `lint` report them? Can a Workspace extend a built-in type's schema, given that Workspaces "may add types, not alter built-ins"?
- **Reference vocabulary**: does `rel` stay a closed list, become extensible per Workspace or per type, or get a reserved set for later (`evidence`, `maps-to`, …)? How does the Tool treat an unknown `rel`?
- **References to non-Documents**: how is a Legacy Source location written (path, line range, content hash)? As a new kind of entry in `refs` or as a separate field (e.g. `evidence: [{path, lines, hash}]`)? Does `lint` check that anchors still exist and match their hash, and what happens to an approved Document whose anchor went stale, given "approved means frozen"?
- **Confidence**: a generic optional field on every Document or claim (`observed | inferred | hypothesis`), or left to per-type schemas?
- Scope: decide only the extension points and their syntax. Which Document Types use them belongs to the later extension.

Affects P1 deliverables 2 (Document handling in `common`) and 5 (built-in type schemas); P0 is unaffected.
