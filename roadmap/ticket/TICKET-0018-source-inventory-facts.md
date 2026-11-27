---
id: TICKET-01M8EGSPY4EBBYKDJ75WG53DEG
handle: TICKET-0018
type: ticket
title: Source inventory facts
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
  - id: TICKET-01M8EGSPY19G1NDKP9Y44GX52Y
    rel: amends
    handle: TICKET-0004
kind: grilling
gist: one `facts` Tool exposed as `at-source-inventory` (P3) and `at-facts` (P7) via
  tag-selected operations ([ADR 0005](../../docs/adr/ADR-0005-a-tool-may-expose-several-executables-ea.md));
  entity/relation JSONL with `<kind>:<key>` ids, registered kinds, Evidence Anchor
  locations; immutable hashed Scans in `<ws>/facts/`; P3 extracts files, directories,
  build units; lexical and external Extractors; chunks later.
resolved: 2026-11-27T12:48:31.603961400Z
---
# Source inventory facts

## Question

`at-source-inventory` (P3) scans a legacy codebase deterministically (files, languages, sizes, module graph). A later analysis-at-scale extension needs a richer fact base: entities (file, symbol, table, endpoint, configuration key, build unit) and relations between them (imports, calls, reads, writes, wires), extracted from the sources only, for codebases in any language. Which output format should P3 fix now, so that later extractors add facts instead of replacing the Tool?

- **Shape**: entities and relations as JSON Lines, with which mandatory fields (stable id, kind, name, location)? Open sets of entity and relation kinds, or a registered list?
- **Provenance**: does each fact record its extractor, path, line range and content hash? Is the location syntax the same as evidence anchors from [Extensible frontmatter and references](TICKET-0016-extensible-frontmatter-and-references.md)?
- **Storage**: where facts live in the Workspace (e.g. `<ws>/facts/`), given they are generated data and not Documents; how a scan is tied to a Legacy Source snapshot (hash per file and per scan) so drift becomes visible without git.
- **P3 content**: which facts the first version extracts (files, languages, sizes, module graph, build units, entry points?) and which wait for the extension. How language-specific extraction fits the Whitelist (lexical patterns, external extractor commands run as Command Tasks, or both) only needs a direction here.
- **Use**: how facts become Set items (`format: jsonl`) and Task inputs; whether the Tool offers a query operation now or later.
- **Chunks**: should very large files already be split into addressable chunks (function, paragraph, line ranges) in P3, or later?

Part of the map's "source-inventory (P3)" area. Deterministic narrowing (`search` for terms, ORM mappings, SQL) stays open there; size and token estimates stay deferred.

## Resolution

Terms added to `CONTEXT.md`: Fact, Fact Base, Scan, Extractor; Tool sharpened (one or more executables). New [ADR 0005](../../docs/adr/ADR-0005-a-tool-may-expose-several-executables-ea.md). Amends [OpenAPI to CLI mapping](TICKET-0004-openapi-to-cli-mapping.md) (tag-selected executables). Builds on [Extensible frontmatter and references](TICKET-0016-extensible-frontmatter-and-references.md) and [Document queries](TICKET-0017-document-queries.md).

1. **One Tool, two executables** ([ADR 0005](../../docs/adr/ADR-0005-a-tool-may-expose-several-executables-ea.md)): the Tool `facts` (`tools/facts/`) owns the fact format, storage, kind registry and Extractors. It has no executable of its own; it is exposed as `at-source-inventory` (P3) and `at-facts` (P7), each a subset of its operations.
   - Operations carry standard OpenAPI `tags` naming the executables that expose them. The launcher passes its executable name, and the dispatcher offers only operations with that tag (subcommands, `--help`; later the HTTP API and one MCP server per executable). Every operation must carry at least one executable tag; the startup contract check enforces it.
   - The line runs by what an operation does: `at-source-inventory` produces Scans and the technical overview, `at-facts` asks questions of the Fact Base. Overlap is allowed.

   | Operation | `at-source-inventory` | `at-facts` | Phase |
   |---|---|---|---|
   | `scan`: run built-in Extractors over the scan roots, write a new Scan | ✔ | | P3 |
   | `ingest`: validate and merge an external Extractor's JSONL into a Scan | ✔ | | P3 (mechanism) |
   | `status`: drift, files on disk vs the current Scan's manifest | ✔ | | P3 |
   | `summary`: languages, sizes, build units | ✔ | | P3 |
   | `prune --keep n` | ✔ | | P3 |
   | `find`: entities by `--kind`, `--path` glob, `--where`; `--format json\|jsonl` (Agent Command) | ✔ | ✔ | P3 |
   | `kinds`: the effective kind registry | ✔ | ✔ | P3 |
   | `show <fact-id>`: one entity with its relations (Agent Command) | | ✔ | P7 |
   | `related` (relation traversal), `diff <scan> <scan>` | | ✔ | P7 |

   P3 builds the full underlying Tool; `at-facts` is first released in P7.
2. **Shape**: JSON Lines, two kinds of Fact.
   - Entity: `{id, kind, name, path, lines?, hash, extractor, attrs?}`.
   - Relation: `{kind, from, to, path?, lines?, hash?, extractor, attrs?}`; `from`/`to` are entity ids.
   - Ids are deterministic and readable, `<kind>:<key>` (e.g. `file:legacy/src/parser.c`, `symbol:legacy/src/parser.c#parse_loop`), so a rescan yields the same ids and diffs and `evidence: fact: <id>` keep working.
   - Kind-specific data goes into `attrs`, typed by the kind's declaration.
3. **Kinds**: a registry like `x-rels`. Built-in kinds plus kinds each Extractor declares (name, description, `attrs` schema; for relations the allowed `from`/`to` kinds). An undeclared kind, or a relation between kinds it does not allow, is an error when Facts are written. `chunk` is reserved as a built-in entity kind.
4. **Provenance**: the location uses the Evidence Anchor syntax exactly (`path` relative to the Workspace root, `lines: "10-42"`, `hash: sha256:<hex>` of the anchored range, LF-normalised), computed by the same code in `common`, so a Fact's location can be copied into a Document's `evidence` unchanged. `extractor` is `<name>@<version>`. A relation's location is where it occurs (e.g. the import line).
5. **Storage**:
   ```
   <ws>/facts/
     current                  # names the latest Scan
     scans/<scan-id>/         # ULID; immutable once written
       manifest.json          # roots, Extractors + versions, per-file sha256, scan hash, time
       entities.jsonl
       relations.jsonl
   ```
   - Facts are generated data, never Documents. A rescan writes a new Scan; changes are a diff between manifests, without git. `status` reports drift against the current manifest. All Scans are kept by default; `prune --keep n` removes old ones.
   - Scan roots are configurable, defaulting to the Legacy Source root; Target Source may be scanned too (P7 conformance checks).
6. **P3 content**: `file` (language, size, line count, hash), `directory`, `contains`; `build-unit` from a generic catalogue of manifest files (e.g. `pom.xml`, `package.json`, `Cargo.toml`, `go.mod`, `*.csproj`, `pyproject.toml`, `Makefile`), with `contains` (unit → file) and `depends-on` between units as the manifests declare it: a module graph at build-unit level, without per-language parsing. Imports, symbols, entry points, SQL and configuration wiring wait for P7's Extractors.
7. **Extractors (direction)**: both kinds. Built-in lexical Extractors are regex rules declared as data (JDK only). External Extractors are commands emitting fact JSONL, run as Command Tasks and merged with `ingest`; they stay outside the Whitelist because they are commands, not libraries. The Tool is the single writer: it validates against the kind registry and computes hashes.
8. **Use**: Facts become Set items through `command: at-source-inventory find … --format jsonl`, as with [Document queries](TICKET-0017-document-queries.md). `find` and `kinds` are the only P3 queries.
9. **Chunks**: not in P3. A chunk is an entity of kind `chunk` (path + lines + hash, `contains` from its file), so P7 adds it without a format change.
10. **Generic mechanism**: any Tool may expose several executables; only `facts` uses it now. Whether `at-spec` becomes an executable over `at-doc`'s Tool is left to the P2 fog.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/018-source-inventory-facts.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.605967000Z r1 agent:author — imported
