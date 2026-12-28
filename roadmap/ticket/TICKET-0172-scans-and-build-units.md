---
id: TICKET-01MAZBND11MVRMCXK08FZ0WGM6
handle: TICKET-0172
type: ticket
title: Scans and build units
status: resolved
revision: 3
created: 2026-12-28T22:17:16.581235039Z
updated: 2026-12-28T22:17:19.130328923Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY4EBBYKDJ75WG53DEG
    rel: amends
    handle: TICKET-0018
  - id: TICKET-01M9TAEJ4Y18639PGVR2MB9BGK
    rel: amends
    handle: TICKET-0155
  - id: TICKET-01M8EGSPY4ACMP9QQVJ64GYKDZ
    rel: amends
    handle: TICKET-0016
kind: grilling
gist: 'Scans and build units: roots `facts.roots` (default `legacy`), `facts.exclude`;
  Evidence Anchor hashes over bytes, binaries raw, directories none; `build-unit:<manifest
  path>` contains the files nearest to it; `depends-on` with `via`; `ingest` writes
  a new Scan; regex `rules[]` wait for P8.'
resolved: 2026-12-28T22:17:19.120835401Z
---
# Scans and build units

## Question

Raised in the Preflight of T-0131 (2026-12-28). [Source inventory facts](TICKET-0018-source-inventory-facts.md) and [prompt-runner and source-inventory in P6](TICKET-0155-prompt-runner-and-source-inventory-in-p6.md) fix the fact format, the storage and the built-in kinds, but leave open or contradict themselves on:

- where the scan roots are ("the Legacy Source root" is defined nowhere) and what a Scan leaves out;
- how a file that is not UTF-8 is hashed, since an Evidence Anchor's hash is defined on text, and which `hash` a directory carries;
- what identifies a build unit, which files it contains, and what `depends-on` means for a manifest that names both its modules and its dependencies;
- how `ingest` merges into a Scan that is immutable once written;
- the format of the `rules[]` of a regex Extractor, whose mechanism P6 is to build.

How do Scans and build units work in detail?

## Resolution

Decided with the human on 2026-12-28 in the Preflight of T-0131; built in T-0131, item 7 in T-0132. Amends [Source inventory facts](TICKET-0018-source-inventory-facts.md) (items 2, 4, 5, 6 and 7), [prompt-runner and source-inventory in P6](TICKET-0155-prompt-runner-and-source-inventory-in-p6.md) (items 8 and 9) and [Extensible frontmatter and references](TICKET-0016-extensible-frontmatter-and-references.md) (item 4).

1. **Scan roots**: `facts.roots` in the configuration, a list of directories relative to the Workspace root, default `[legacy]`. A repeatable `scan --root <dir>` replaces the list for one Scan. A root that is missing or lies outside the Workspace is a usage error (exit 2) naming the key.
2. **What a Scan leaves out**: always the Workspace's `.agent-tools/`, `facts/` and `runs/` and the directories of version control (`.git`, `.svn`, `.hg`). `facts.exclude` is a list of globs relative to the Workspace root, default `**/node_modules/**` and `**/target/**`; a configured list replaces the default. `.gitignore` is not read. Symbolic links are not followed; `scan` counts them in its result.
3. **Hashes**: an Evidence Anchor's hash is computed over bytes: CRLF becomes LF, then SHA-256. For valid UTF-8 the hashes stay what they were. A file with a NUL byte in its first 8000 bytes is binary: its raw bytes are hashed, it has no line count and the attribute `binary: true`. The code is in `common`, and the Document stores use it too, so an anchor into a file that is not UTF-8 works there as well. The `hash` of an entity is present exactly when its location is a file: a `directory` has none.
4. **A build unit** is identified by its manifest: `build-unit:<manifest path>`, with the manifest's `path` and `hash`. Its `name` is the one the manifest declares, else the name of its directory; `attrs` has `build-system`, `directory` and `version`, if declared.
5. **`contains`**: a build unit contains the files whose nearest directory upwards with a manifest is its own; when that directory has several manifests, each of their units contains them. A `directory` contains its direct children, files and directories.
6. **`depends-on`** has the attribute `via`: `module`, `parent`, `dependency`, `workspace`, `replace` or `project-reference`. It goes from the unit whose manifest names another to the one named, and its location is the line that names it. Several reasons between the same two units are one relation each.
7. **`ingest`** writes a new Scan: the Facts of the current one plus the ingested ones, with `based-on: <scan-id>` in its manifest, and makes it current. Ingesting from the same Extractor again replaces its earlier Facts. A new `scan` starts without ingested Facts, whose locations may no longer hold.
8. **Regex rules** wait for P8, whose first regex Extractors shape the format of `rules[]`. Until then a declaration with `rules` is refused, saying so.

## History

- 2026-12-28T22:17:16.533068187Z r1 agent:coder ticket create content — created
- 2026-12-28T22:17:17.852655249Z r2 agent:coder [open → claimed] claim lifecycle — claimed
- 2026-12-28T22:17:19.123681193Z r3 agent:coder [claimed → resolved] ticket resolve content — resolved
