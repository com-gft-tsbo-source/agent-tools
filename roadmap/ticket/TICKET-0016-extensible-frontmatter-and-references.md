---
id: TICKET-01M8EGSPY4ACMP9QQVJ64GYKDZ
handle: TICKET-0016
type: ticket
title: Extensible frontmatter and references
status: resolved
revision: 1
created: 2026-11-27T12:48:31.684018300Z
updated: 2026-11-27T12:48:31.684018300Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY11F5JTGK7WBHRKN66
    rel: amends
    handle: TICKET-0006
kind: grilling
gist: closed type schemas plus additive Type Extensions; `rel` registry via `x-rels`
  per type; generic optional `evidence` anchors (path, lines, Tool-computed hash)
  with stale checks; shared `$defs/confidence`, no generic field.
resolved: 2026-11-27T12:48:31.603961400Z
---
# Extensible frontmatter and references

## Question

A later extension of the framework (source-only reconstruction of large legacy codebases: extracted facts, high-level models, mappings, business rules) needs Documents that carry claims about Legacy Source, each backed by evidence and a confidence. Legacy Source is not a Document, so today's `refs` cannot point at it, and [Document identity and types](TICKET-0006-document-identity-and-types.md) fixes a closed `rel` list. Which extension points should P1's Document handling build in now, so that this extension (and Workspace-defined types) needs no rework of `common`?

- **Additional frontmatter fields**: do per-type schemas reject unknown fields, allow them freely, or allow them only in a reserved namespace (e.g. `x-…` or an `ext:` map)? How does `lint` report them? Can a Workspace extend a built-in type's schema, given that Workspaces "may add types, not alter built-ins"?
- **Reference vocabulary**: does `rel` stay a closed list, become extensible per Workspace or per type, or get a reserved set for later (`evidence`, `maps-to`, …)? How does the Tool treat an unknown `rel`?
- **References to non-Documents**: how is a Legacy Source location written (path, line range, content hash)? As a new kind of entry in `refs` or as a separate field (e.g. `evidence: [{path, lines, hash}]`)? Does `lint` check that anchors still exist and match their hash, and what happens to an approved Document whose anchor went stale, given "approved means frozen"?
- **Confidence**: a generic optional field on every Document or claim (`observed | inferred | hypothesis`), or left to per-type schemas?
- Scope: decide only the extension points and their syntax. Which Document Types use them belongs to the later extension.

Affects P1 deliverables 2 (Document handling in `common`) and 5 (built-in type schemas); P0 is unaffected.

## Resolution

Terms added to `CONTEXT.md`: Type Extension, Evidence Anchor, Confidence. Amends [Document identity and types](TICKET-0006-document-identity-and-types.md) (closed `rel` list; "Workspaces may add types, not alter built-ins"). No ADR.

1. **Unknown frontmatter fields**: type schemas are closed. An undeclared top-level field is a `lint` error naming the type and the Type Extensions consulted. Extension fields stay flat at the top level, never under a namespace.
2. **Type Extensions**: a built-in type can be extended, never altered. A Type Extension adds **optional** fields (and `x-rels`, see 3) only; it may not redefine, loosen or make required a built-in field.
   - Files: `dist/types/<type>.schema.json` (built-in), `dist/types/<type>.ext-<name>.schema.json` (framework extensions); the same naming in `<ws>/.agent-tools/types/` for Workspace types and Workspace extensions.
   - Effective schema = built-in schema + all its extensions. Two extensions declaring the same field, or an extension touching a built-in field, is a **load error**: every `at-doc` command fails until it is fixed.
   - `validate` / `lint --json` can print the effective schema of a type, so Agents can see which fields exist.
   - Rule reworded: Workspaces may add types and extend built-ins, never alter them.
3. **Reference vocabulary**: a registry instead of a closed list.
   - The five built-in rels (`derives-from`, `implements`, `supersedes`, `reviews`, `depends-on`) are valid on every type and are the only rels with Tool semantics (e.g. `supersedes` drives the lifecycle).
   - Further rels are declared in a type schema or Type Extension: `x-rels: {<rel>: {description, targets?: [<type>, …]}}`. Such a rel is valid only on Documents of the declaring type and, if `targets` is given, only towards those types.
   - An undeclared rel, or a declared rel on the wrong source or target type, is a `lint` error. The core treats all rels generically as graph edges.
4. **Evidence**: a generic optional field on every Document, handled by `common` like `refs`; `refs` stays Documents-only.
   ```yaml
   evidence:
     - name: parse-loop          # optional; same namespace as refs names; body cites [text][parse-loop]
       path: legacy/src/parser.c # relative to the Workspace root
       lines: "10-42"            # optional; "42" or "10-42", 1-based, inclusive; absent = whole file
       hash: sha256:<hex>        # of the anchored lines (or file), LF-normalised; computed by the Tool
   ```
   - `path` covers Legacy Source and Target Source alike; a path pointing at a Document is a `lint` error (use `refs`).
   - Agents and humans give `path` and `lines`; the Tool fills a missing `hash` on write and checks a given one.
   - Each entry has exactly one target kind. Today: `path`. Reserved for later: `fact: <id>` ([Source inventory facts](TICKET-0018-source-inventory-facts.md)).
   - Tools generate the body's link definitions from `evidence` names as from `refs` names; lint checks every used name is declared.
5. **Stale anchors**: `lint` checks each anchor (file exists, range within the file, hash matches).
   - `draft`: a stale anchor is an error and blocks the transition to `review`. `at-doc reanchor <Handle>` re-hashes after a check and counts as a normal draft edit (`revision`++).
   - `review`, `approved`, `superseded`: a `stale-evidence` warning only; the Document stays frozen, the fix is a superseding Document. Nothing happens automatically.
   - Effects on Task readiness or automatic Blockers are left to the later analysis-at-scale extension.
6. **Confidence**: no generic field. `dist/types/` ships one shared definition `$defs/confidence` (`observed | inferred | hypothesis`) that type schemas reference when they need it, per Document or per claim.
7. **Scope**: only the extension points and their syntax are decided. Which Document Types use `evidence`, `confidence` or extra rels belongs to the later extension.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/016-extensible-frontmatter-and-references.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.603961400Z r1 agent:author — imported
