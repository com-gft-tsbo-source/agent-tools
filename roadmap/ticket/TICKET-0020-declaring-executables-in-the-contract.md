---
id: TICKET-01M8EGSPY43VTRCEXZF4SJT69W
handle: TICKET-0020
type: ticket
title: Declaring executables in the contract
status: resolved
revision: 1
created: 2026-11-27T12:48:31.684018300Z
updated: 2026-11-27T12:48:31.684018300Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY19G1NDKP9Y44GX52Y
    rel: depends-on
    handle: TICKET-0004
  - id: TICKET-01M8EGSPY114FAAGFYNH0W3WTX
    rel: depends-on
    handle: TICKET-0005
  - id: TICKET-01M8EGSPY4EBBYKDJ75WG53DEG
    rel: depends-on
    handle: TICKET-0018
  - id: TICKET-01M8EGSPY19G1NDKP9Y44GX52Y
    rel: amends
    handle: TICKET-0004
  - id: TICKET-01M8EGSPY114FAAGFYNH0W3WTX
    rel: amends
    handle: TICKET-0005
kind: errand
driver: human
gist: '`info.x-tool` = Tool name (artifactId, config section); executables = top-level
  `tags` named `at-<name>`; operation tags only name declared executables; launchers
  generated from them.'
resolved: 2026-11-27T12:48:31.605967000Z
---
# Declaring executables in the contract

## Question

[ADR 0005](../../docs/adr/ADR-0005-a-tool-may-expose-several-executables-ea.md) lets one Tool expose several executables, each tagged on the operations it offers, and requires that "each tag names an executable the Tool declares". It leaves open *where* a contract declares its executables. [CLI conventions](TICKET-0005-cli-conventions.md) item 8 and the mapping table in [OpenAPI to CLI mapping](TICKET-0004-openapi-to-cli-mapping.md) still say the executable name *is* `info.x-tool`, which cannot hold for a Tool with two executables (the `facts` Tool: `at-source-inventory`, `at-facts`). How does a contract name its Tool and declare its executables?

## Resolution

Found while building P0. Decided by the human at the P0 review.

1. **`info.x-tool` is the Tool name**: kebab-case, equal to the Maven artifactId and the Tool's configuration section (`hello`, `task`, `facts`). It is no longer the executable name.
2. **Executables are the top-level OpenAPI `tags`**. Each executable is one `tags` entry named `at-<kebab-name>`, and its `description` serves as the executable's help blurb. This is standard OpenAPI, so no new `x-` extension is needed. The two generic extensions stay `x-cli-name` and `x-cli-stream`.
3. **Operation `tags` may only name declared executables.** Every operation carries at least one, as ADR 0005 requires. Tags for any other grouping purpose are not allowed. Command grouping comes from the dot-separated `operationId`.
4. **The contract checks enforce this at startup.** They reject:
   - an `info.x-tool` that is not kebab-case;
   - a contract with no top-level tag;
   - a top-level tag not of the form `at-<kebab-name>`;
   - an operation without a tag, or with a tag that is not declared.
5. **Launchers are generated from the declared executables** of every Tool on the build's class path (the `assembly` module), so there is no hand-kept list of executables. `--version` reports both names: `{"executable": "at-hello", "tool": "hello", …}`.

Example (one executable):

```yaml
info:
  title: Demo Tool
  version: 1.0.0
  x-tool: hello
tags:
  - name: at-hello
    description: The demo executable.
paths:
  /greetings/{name}:
    get:
      operationId: greet
      tags: [at-hello]
```

For the `facts` Tool (P3/P7): `x-tool: facts`, `tags: [{name: at-source-inventory}, {name: at-facts}]`.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/020-declaring-executables.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.605967000Z r1 agent:author — imported
