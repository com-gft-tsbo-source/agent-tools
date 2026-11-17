---
id: ADR-01M7MR02CRYDMWBS7G4JAJT3ZY
handle: ADR-0002
type: adr
title: Tool CLIs are derived at runtime from the OpenAPI contract
status: approved
revision: 1
created: 2026-11-05T00:00:00.000000000Z
updated: 2026-11-17T12:34:04.826089000Z
author: human:Thomas Brunko
refs: []
---

# Tool CLIs are derived at runtime from the OpenAPI contract

No Tool has hand-written CLI code. A generic dispatcher in `common` reads the Tool's `openapi.yaml` when the Tool starts and derives everything from it: subcommands (dot-separated kebab `operationId`s), positionals (path parameters), flags (query, header and body fields, with dotted flags at any depth), `--help`, and exit codes (from a fixed status table). We chose this because the same contract must later drive the HTTP API and the MCP adapter. Deriving the CLI is the only way the three adapters can never drift apart, and it means a new operation needs no CLI code at all.

## Considered Options

- **Hand-written CLI, contract-tested**: more freedom per command, but every operation is written twice, and drift only shows up when the tests catch it.
- **Code generation at build time**: the same rules, but it adds a generator to the build and generated sources to review.

## Consequences

- The mapping rules are the same for every Tool. Only two generic extensions exist: `x-cli-name` (rename a flag) and `x-cli-stream: ndjson` (long-running operations). Anything else that "needs a special case" is a contract design problem.
- The contract checks run when a Tool starts (`operationId` form, flag collisions incl. reserved global flags, group prefixes, non-JSON responses). A broken contract means a broken Tool.
- The rules and the prototype are in [OpenAPI to CLI mapping](../../architecture/roadmap/tickets/004-openapi-cli-mapping.md), and the shared behaviour in [CLI conventions](../../architecture/roadmap/tickets/005-cli-conventions.md).
