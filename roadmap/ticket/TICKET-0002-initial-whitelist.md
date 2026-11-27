---
id: TICKET-01M8EGSPXZ2329BX4917QY7YVT
handle: TICKET-0002
type: ticket
title: Initial whitelist
status: resolved
revision: 1
created: 2026-11-27T12:48:31.679379300Z
updated: 2026-11-27T12:48:31.679379300Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: research
gist: recommend snakeyaml-engine + commonmark + gson (Jackson 3 as fallback); OpenAPI
  readable without a dedicated parser.
resolved: 2026-11-27T12:48:31.599930000Z
---
# Initial whitelist

## Question

Which popular, simple Java libraries for JSON, YAML (frontmatter) and Markdown fit our constraints (Java 21, minimal transitive dependencies, actively maintained, permissive license, small footprint), and what are their trade-offs? Also: is an OpenAPI 3 document parseable with just the chosen JSON/YAML library, or does it need a dedicated parser? Candidates to compare include Jackson, Gson, minimal-json/jakarta-json; SnakeYAML/SnakeYAML-Engine; commonmark-java/flexmark.

## Resolution

> Note: JMustache, added later by [Template tool syntax and features](TICKET-0008-template-tool-syntax-and-features.md), was removed again by [ADR 0004](../../docs/adr/ADR-0004-go-text-template-as-the-single-template.md) (Go templates implemented in-house). The runtime Whitelist proposal is back to snakeyaml-engine, commonmark, gson.

Findings: branch `research/initial-whitelist`, file `research/initial-whitelist.md` (local only; push pending SSH auth).

Recommended runtime Whitelist (4 jars, ~0.87 MB, Apache-2.0 / BSD-2-Clause):
- **YAML**: `org.snakeyaml:snakeyaml-engine:3.2` — zero deps, YAML 1.2 (avoids 1.1's `yes/no` booleans), safe by default.
- **Markdown**: `org.commonmark:commonmark:0.32.0` — zero deps. Split the `---` frontmatter ourselves and parse it with snakeyaml-engine (skip the frontmatter extension).
- **JSON**: `com.google.code.gson:gson:2.15.0` (+ `error_prone_annotations`) — small, but in maintenance mode. Fallback: Jackson 3 (`tools.jackson.core:jackson-databind`, ~2.7 MB) if P6 needs richer binding; keep JSON behind a small interface.
- Rejected: minimal-json (unmaintained), Parsson (EPL-2.0), flexmark (stale, 12 jars).

**OpenAPI 3**: no dedicated parser needed — JSON ⊂ YAML 1.2, so snakeyaml-engine loads either form into a Map/List tree; local `#/components/...` `$ref`s need ~20 lines of own code if contracts are self-contained. swagger-parser rejected (~15+ transitive artifacts).

Not verified by a Maven build (dependencies counted from POMs). Adoption onto the Whitelist is confirmed by the human in P0.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/002-initial-whitelist.md
- 2026-11-27T12:48:31.599930000Z r1 agent:author — imported
