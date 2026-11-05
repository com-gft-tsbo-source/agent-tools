---
id: 1
title: Repository layout
labels: [wayfinder:grilling]
status: closed
assignee: Thomas Brunko
blocked_by: []
---

## Question

What is the directory layout of the framework repository: Maven module structure (`common`, one module per Tool), where Java sources and tests go, where build artefacts land, where Prompt Templates, OpenAPI contracts, launcher scripts, the Whitelist and architecture docs live, and where a development Workspace (gitignored) sits? Outcome goes into `architecture/README.md`.

## Resolution

Layout recorded in [architecture/README.md](../../README.md#repository-layout). Decisions:

1. Tool modules grouped under `tools/` (`tools/common`, `tools/task`, …).
2. OpenAPI contract per module at `src/main/resources/openapi.yaml`, packaged in the jar.
3. Prompt Templates are content: top-level `prompts/<role>/<name>.md`, shipped to `dist/prompts/`, overridable per Workspace.
4. Maven builds to per-module `target/`; a distribution step assembles gitignored `dist/` with `bin/` (launchers), `lib/` (Tool + Whitelist jars, shared), `prompts/`. No fat jars.
5. Launchers: POSIX `sh` + `.cmd` per Tool, generated from one template at build time; sources in `bin/`.
6. groupId `com.gft.tsbo.agenttools`; artifactIds = Tool names; packages `com.gft.tsbo.agenttools.<tool>.{domain,usecase,port,adapter.cli}` (later `adapter.http`, `adapter.mcp`).
7. `WHITELIST.md` at root covers runtime + test libraries, with a separate list of Maven build plugins. Versions only in the parent POM's `dependencyManagement`; maven-enforcer fails the build on anything unlisted.
8. Framework ADRs in `architecture/adr/NNNN-slug.md`.

Addition from the human: the framework is developed with its own Tools. Specs and ADRs written by hand now are transferred into the spec/ADR Tool once it exists (P2) → new ticket [Self-hosting Workspace](010-self-hosting-workspace.md).
