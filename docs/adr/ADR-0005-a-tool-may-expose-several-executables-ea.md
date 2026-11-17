---
id: ADR-01M7MR02CTZT2258X22REBMZYJ
handle: ADR-0005
type: adr
title: A Tool may expose several executables, each a tag-selected subset of its contract
status: approved
revision: 1
created: 2026-11-10T00:00:00.000000000Z
updated: 2026-11-17T12:34:04.826089000Z
author: human:Thomas Brunko
refs:
  - id: ADR-01M7MR02CRYDMWBS7G4JAJT3ZY
    rel: depends-on
---

# A Tool may expose several executables, each a tag-selected subset of its contract

A Tool is one Maven module with one `openapi.yaml`, but it may be exposed through several `at-` executables. Each operation carries standard OpenAPI `tags` naming the executables that offer it. The launcher passes its executable name to the generic dispatcher ([ADR 0002](ADR-0002-tool-clis-are-derived-at-runtime-from-th.md)), which exposes only the operations with that tag. The HTTP API and MCP adapters apply the same filter later, with one MCP server per executable. An operation may appear in several executables. Every operation must carry at least one executable tag, and the underlying Tool has no executable of its own.

We chose this for the Fact Base. One owner must keep the fact format, storage and Extractors consistent, yet producing a technical inventory (`at-source-inventory`) and asking questions of the facts (`at-facts`) are separate contexts for humans, Agents and Prompt Templates. Tag selection keeps one contract, so the executables cannot drift apart, and it needs no new `x-` extension.

## Considered Options

- **One Tool, one executable** (`at-source-inventory` owns everything): one owner, but the producing and querying contexts are mixed in one command surface.
- **Two Tools over one store** (`at-source-inventory` writes, `at-facts` reads): clear contexts, but two Tools touch one store. That breaks the rule that cross-Tool access goes through the owning Tool.
- **One contract file per executable**: each a copied subset of the core contract, which drifts. ADR 0002 exists to prevent that.

## Consequences

- "One Tool, one executable" no longer holds. The README's Tools table lists a Tool with all its executables.
- The startup contract checks add one rule: every operation carries at least one executable tag, and each tag names an executable the Tool declares.
- The mechanism is generic. For now only the `facts` Tool uses it; other candidates (e.g. `at-spec` over `at-doc`'s store) are decided case by case.
