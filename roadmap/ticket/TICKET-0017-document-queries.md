---
id: TICKET-01M8EGSPY49VVH9Q5KEFKVMPXJ
handle: TICKET-0017
type: ticket
title: Document queries
status: resolved
revision: 1
created: 2026-11-27T12:48:31.684018300Z
updated: 2026-11-27T12:48:31.684018300Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY4ACMP9QQVJ64GYKDZ
    rel: depends-on
    handle: TICKET-0016
kind: grilling
gist: 'Agent Commands `at-doc find`/`show`; AND-ed `--where` dot-path filters (`=`,
  `!=`, `~`), one-step links both ways, `--covers` for evidence ranges, `--grep` bodies;
  superseded hidden by default; `json`/`jsonl` summaries; index holds full frontmatter;
  Sets use `command: at-doc find`.'
resolved: 2026-11-27T12:48:31.603961400Z
---
# Document queries

## Question

[Document identity and types](TICKET-0006-document-identity-and-types.md) gives `at-doc` retrieval by Document ID or Handle, by type and by link; "retrieval beyond id/type/link" is open for P2. Agents need to find their context without reading the whole store, and a later analysis-at-scale extension will ask questions such as "all Documents of sub-component X", "which Documents cover file Y" or "all rules with confidence `hypothesis`". How should `at-doc` query Documents?

- **Query by any frontmatter field**: equality, membership in lists, nested fields (e.g. `refs.rel`, fields added via [Extensible frontmatter and references](TICKET-0016-extensible-frontmatter-and-references.md)), combined with type, status and links. What does the query syntax look like on the CLI derived from OpenAPI ([OpenAPI to CLI mapping](TICKET-0004-openapi-to-cli-mapping.md))?
- **Evidence lookups**: find Documents whose evidence anchors match a path or glob, if anchors exist after the ticket above.
- **Full-text search** over Document bodies: in scope for P2 or later?
- **Index**: which fields does `.agent-tools/index/documents.json` hold so queries stay fast, and does it stay a cache that can be rebuilt (`reindex`)?
- **Agent Command**: which query, if any, is an Agent Command (`x-agent: true`) answering one question, and which stay general commands for humans?
- **Set generators**: can a query be used directly as a Set generator (JSON Lines items), or only through `command: at-doc …`?

Part of the map's "Spec/ADR tool and document store (P2)" area; the rest of that area (commands, spec/ADR templates, lint/validate) stays open there.

## Resolution

> Amended by [Output fields and Print Templates](TICKET-0050-output-fields-and-print-templates.md): `--fields` stays for JSON, takes Virtual Fields and dot paths, is checked like a filter field and comes to `at-spec list`; `find`, `list` and `show` take `--format fields:` and `--format print:`.

> Amended by [Filter Expressions](TICKET-0049-filter-expressions.md): `--filter '<expr>'` (and, or, not, parentheses; `= != ~ < <= > >=`, `exists()`) replaces `--status` and `--where`; `--type` becomes repeatable; `superseded` is shown only with `--all`. `--ref-to`, `--ref-from`, `--rel`, `--covers`, `--grep`, `--fields` stay.

> Amended by [Limiting list output](TICKET-0027-limiting-list-output.md): `list` has no default page size; both `find` and `list` return all matches unless `--limit n` is given, and `--offset m` (only with `--limit`) skips the first `m`.

No new terms, no ADR. Builds on [Document identity and types](TICKET-0006-document-identity-and-types.md) and [Extensible frontmatter and references](TICKET-0016-extensible-frontmatter-and-references.md).

1. **Operations**: `at-doc find` (filtered query) and `at-doc show` (one Document with body) are **Agent Commands** (`x-agent: true`); "which Documents match?" counts as one question. `list` (paged browsing) stays a general command for humans and takes the same filters.
2. **Filters** (query parameters, so plain flags under [OpenAPI to CLI mapping](TICKET-0004-openapi-to-cli-mapping.md)), all combined with AND, no OR (run two queries):
   - `--type <type>`; `--status <status>` (repeatable).
   - `--where <field><op><value>` (repeatable), operators `=`, `!=`, `~` (glob). Fields are dot paths into frontmatter (`refs.rel`, `evidence.path`, Type Extension fields). On a list, a condition matches if any element matches.
   - Fields are checked against the effective schema of `--type`; without `--type`, a field no type declares is a usage error (exit 2).
3. **Links**: `--ref-to <Handle> [--rel <rel>]` (Documents referencing it) and `--ref-from <Handle>` (Documents it references), one step only. Multi-step traversal is left to P7.
4. **Evidence**: `--covers <path|glob>[:<lines>]` matches Documents with an Evidence Anchor on a matching path whose line range overlaps; an anchor without `lines` covers the whole file. `find` matches stored anchors only and does not hash; staleness stays a `lint` check.
5. **Full text**: `--grep <regex>` scans the bodies of the Documents that passed all other filters; no full-text index. Ranked or semantic search is left to P7.
6. **Default status**: without `--status`, all statuses except `superseded`; an explicit `--status` replaces the default. Same for `list`.
7. **Result**: per match a summary `id`, `handle`, `type`, `title`, `status`, `path`; `--fields a,b` adds named frontmatter fields; no bodies (use `show`). Sorted by Handle; `--limit n` caps the result, `total` always reports the full count. `--format json` (default) gives `{total, documents: [...]}`, `--format jsonl` one summary per line.
8. **Index**: `.agent-tools/index/documents.json` holds the complete frontmatter of every Document plus path, size and mtime, so every filter except `--grep` runs on the index. It stays a cache: each `at-doc` call re-reads only files whose path, size or mtime changed; `reindex` rebuilds it fully.
9. **Set generators**: no new generator. A query becomes Set items through `command: at-doc find … --format jsonl`, since cross-Tool lookups go through the owning Tool; `at-task` never reads `at-doc`'s index.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/017-document-queries.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.603961400Z r1 agent:author — imported
