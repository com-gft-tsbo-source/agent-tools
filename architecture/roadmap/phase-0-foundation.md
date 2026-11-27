# P0 — Foundation

**Goal**: a buildable, reviewable skeleton every Tool will stand on. Kept separate from P1 so the human can review the foundation before any Tool is built.

**Status**: done. Approved by the human at the P0 review on 2026-11-11, Whitelist included. The demo Tool `at-hello` (`tools/hello`) is kept as the dispatcher's end-to-end test fixture.

## Prerequisites

- OpenJDK 21 and Maven installed on the development machine (neither is on the PATH today).
- Human confirms the Whitelist proposed in [Initial whitelist](../../roadmap/ticket/TICKET-0002-initial-whitelist.md) as the first P0 review item.

## Decisions this phase builds on

- Layout: [architecture/README.md](../README.md#repository-layout) / [Repository layout](../../roadmap/ticket/TICKET-0001-repository-layout.md)
- Libraries: [Initial whitelist](../../roadmap/ticket/TICKET-0002-initial-whitelist.md)
- Dispatcher rules and contract checks: [OpenAPI to CLI mapping](../../roadmap/ticket/TICKET-0004-openapi-to-cli-mapping.md)
- Shared CLI behaviour: [CLI conventions](../../roadmap/ticket/TICKET-0005-cli-conventions.md)

## Deliverables

1. **Build skeleton**: parent `pom.xml` (Java 21, JUnit 5, `dependencyManagement` as the only place versions live), `WHITELIST.md` (runtime + test libraries, separate build-plugin list), maven-enforcer failing on anything unlisted, `.gitignore` (`dist/`, `workspaces/`, `target/`).
2. **`tools/common`**, organised as `domain / usecase / port / adapter.cli`:
   - Document I/O: split `---` frontmatter, parse with snakeyaml-engine, Markdown body via commonmark; JSON via gson behind a small interface.
   - OpenAPI contract loader (YAML or JSON, local `$ref` resolution) and **contract checks** (operationId form, flag collisions incl. reserved global flags, command-vs-group prefixes, non-JSON responses without `x-cli-stream`).
   - **Generic CLI dispatcher**: operationId → subcommand words, path params → positionals, query/header/body → flags, dotted flags at any depth, `--body '{json}'|@file|-`, `x-cli-name`, `x-cli-stream: ndjson`, generated `--help`, `--version`.
   - Shared conventions: JSON stdout + `--format text|md`, RFC 9457 errors on stderr, exit-code table, Workspace discovery (`--workspace` → `AGENT_TOOLS_WORKSPACE` → upward search for `.agent-tools/`), layered YAML config, `java.util.logging` to `<ws>/.agent-tools/logs/`.
3. **Launcher templates** in `bin/` (sh + cmd) and the **`dist/` assembly** (`bin/`, shared `lib/`, `prompts/`).
4. **`tools/CLAUDE.md`** for future sessions: build and test commands, module and package layout, test conventions. Link it from the root `CLAUDE.md`.
5. **A demo Tool** (e.g. `at-hello` with a two-operation contract) proving the dispatcher end to end; removed or kept as a fixture at P0 review.

## Done when

- `mvn verify` passes from a clean checkout; the enforcer rejects a deliberately unlisted dependency.
- `dist/bin/at-hello` works from both a POSIX shell and `cmd`/PowerShell: `--help`, a happy-path call, a usage error (exit 2, problem JSON on stderr), `--format text`.
- Contract checks reject a broken test contract with a clear message.
- Workspace discovery and config layering are covered by tests.
- The human has reviewed the foundation (and the `vision-alignment` / `clean-architecture` review raises no blocking finding) before P1 starts.
