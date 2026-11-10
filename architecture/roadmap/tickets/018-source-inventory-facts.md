---
id: 18
title: Source inventory facts
labels: [wayfinder:grilling]
status: open
assignee:
blocked_by: [16]
---

## Question

`at-source-inventory` (P3) scans a legacy codebase deterministically (files, languages, sizes, module graph). A later analysis-at-scale extension needs a richer fact base: entities (file, symbol, table, endpoint, configuration key, build unit) and relations between them (imports, calls, reads, writes, wires), extracted from the sources only, for codebases in any language. Which output format should P3 fix now, so that later extractors add facts instead of replacing the Tool?

- **Shape**: entities and relations as JSON Lines, with which mandatory fields (stable id, kind, name, location)? Open sets of entity and relation kinds, or a registered list?
- **Provenance**: does each fact record its extractor, path, line range and content hash? Is the location syntax the same as evidence anchors from [Extensible frontmatter and references](016-extensible-frontmatter-and-references.md)?
- **Storage**: where facts live in the Workspace (e.g. `<ws>/facts/`), given they are generated data and not Documents; how a scan is tied to a Legacy Source snapshot (hash per file and per scan) so drift becomes visible without git.
- **P3 content**: which facts the first version extracts (files, languages, sizes, module graph, build units, entry points?) and which wait for the extension. How language-specific extraction fits the Whitelist (lexical patterns, external extractor commands run as Command Tasks, or both) only needs a direction here.
- **Use**: how facts become Set items (`format: jsonl`) and Task inputs; whether the Tool offers a query operation now or later.
- **Chunks**: should very large files already be split into addressable chunks (function, paragraph, line ranges) in P3, or later?

Part of the map's "source-inventory (P3)" area. Deterministic narrowing (`search` for terms, ORM mappings, SQL) stays open there; size and token estimates stay deferred.
