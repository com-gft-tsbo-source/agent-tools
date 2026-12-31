---
id: TICKET-01MB6VNCDW66QB185DBTNPMSST
handle: TICKET-0216
type: ticket
title: Detailing the rules of Extractors
status: resolved
revision: 3
created: 2026-12-31T20:11:34.208958465Z
updated: 2026-12-31T20:11:36.432457384Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01MB6B0E0SBSA9S3X6GXPQJHK7
    rel: details
    handle: TICKET-0210
kind: detail
tasks:
  - T-0174
  - T-0175
  - T-0176
gist: 'The rules of an Extractor: what they emit, `ignore` regions, matching over
  the whole file, `signature` in the id where a language overloads, the first match
  of an id winning'
resolved: 2026-12-31T20:11:36.427676177Z
session: grilling
---
# Detailing the rules of Extractors

## Question

What a rule of an Extractor emits, how it avoids comments and strings, what its regex runs over, how entities with the same name are told apart, and what happens when the same id is found again.

## Resolution

Grilled with the human on 2026-12-31 in the Preflight of T-0174 (its Clarifications C2 to C4 and C8 to C10). Pins down items 3 and 4 of [Extractors and chunks](TICKET-0210-extractors-and-chunks.md) without amending them.

1. **What a rule emits**: an `entity`, a `relation` or both. Placeholders are `${group}` for a named group and `${file.path}` and `${file.name}` for the file; the key defaults to `${file.path}#${name}`. An end of a relation is `file` (the file being read), `entity` (the one the rule emits) or `{kind, name}`, looked up after all rules have run. An attribute whose group did not match is left out; without a name or key the match yields nothing. [agent]
2. **Comments and strings**: an Extractor lists `ignore` regexes, each with a file selection. A match that starts inside such a region is dropped. A rule switches this off with `"ignore": false`, e.g. to find SQL inside strings. [agent]
3. **Matching and location**: the regex runs over the whole text of the file, `^` and `$` matching at every line; other flags go into the regex. The location is the lines of the match without whitespace at its edges. Binary files are skipped. [agent]
4. **Name and signature**: `name` is the plain name, which `{kind, name}` looks up. The signature is an attribute `signature`, filled from a named group with whitespace reduced to single spaces. In languages with overloading (Java, C++, TypeScript) it is also part of the id, e.g. `symbol:src/Parser.java#parse(String text, int depth)`, always and not only when a second overload exists; elsewhere (Python, JavaScript, C) the id stays `path#name`. A changed parameter changes the id. A relation to an overloaded name is ambiguous; an external Extractor names the id. [user]
5. **Other kinds**: an `endpoint` has the HTTP method and the path in its name, e.g. `GET /orders/{id}`; `table`, `config-key` and `entry-point` need nothing beyond the name. [agent]
6. **The same id found again** is one entity, with the location and attributes of the first match by path, then line; between Extractors the shipped ones come first, then the Workspace's by name. Every relation is kept with its own place. [agent]

## History

- 2026-12-31T20:11:34.143198885Z r1 agent:coder ticket create content — created
- 2026-12-31T20:11:35.308830908Z r2 agent:coder [open → claimed] claim lifecycle — claimed
- 2026-12-31T20:11:36.428056531Z r3 agent:coder [claimed → resolved] ticket resolve content — resolved
