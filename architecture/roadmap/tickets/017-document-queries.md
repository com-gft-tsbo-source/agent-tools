---
id: 17
title: Document queries
labels: [wayfinder:grilling]
status: open
assignee:
blocked_by: [16]
---

## Question

[Document identity and types](006-document-identity-and-types.md) gives `at-doc` retrieval by Document ID or Handle, by type and by link; "retrieval beyond id/type/link" is open for P2. Agents need to find their context without reading the whole store, and a later analysis-at-scale extension will ask questions such as "all Documents of sub-component X", "which Documents cover file Y" or "all rules with confidence `hypothesis`". How should `at-doc` query Documents?

- **Query by any frontmatter field**: equality, membership in lists, nested fields (e.g. `refs.rel`, fields added via [Extensible frontmatter and references](016-extensible-frontmatter-and-references.md)), combined with type, status and links. What does the query syntax look like on the CLI derived from OpenAPI ([OpenAPI to CLI mapping](004-openapi-cli-mapping.md))?
- **Evidence lookups**: find Documents whose evidence anchors match a path or glob, if anchors exist after the ticket above.
- **Full-text search** over Document bodies: in scope for P2 or later?
- **Index**: which fields does `.agent-tools/index/documents.json` hold so queries stay fast, and does it stay a cache that can be rebuilt (`reindex`)?
- **Agent Command**: which query, if any, is an Agent Command (`x-agent: true`) answering one question, and which stay general commands for humans?
- **Set generators**: can a query be used directly as a Set generator (JSON Lines items), or only through `command: at-doc …`?

Part of the map's "Spec/ADR tool and document store (P2)" area; the rest of that area (commands, spec/ADR templates, lint/validate) stays open there.
