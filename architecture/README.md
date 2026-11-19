# Architecture

See [VISION.md](VISION.md) for the big picture and [roadmap/](roadmap/map.md) for this repository's Roadmap.

## Repository layout

Decided in [Repository layout](roadmap/tickets/001-repository-layout.md).

```
agent-tools/
├── pom.xml                 parent POM: module list, dependencyManagement (only place versions live), enforcer
├── WHITELIST.md            allowed runtime + test libraries; separate list of Maven build plugins
├── CONTEXT.md              glossary
├── architecture/
│   ├── VISION.md
│   ├── README.md           this file
│   └── roadmap/            Roadmap: map, tickets, phase files
├── research/               research notes behind tickets and phases, <slug>.md (planning input, not decisions)
├── tools/
│   ├── CLAUDE.md           working notes for agents: build, adding a Tool, tests
│   ├── common/             shared module (its test-jar shares the CLI test harness)
│   └── <tool>/             one Maven module per Tool
│       ├── pom.xml
│       ├── src/main/java/com/gft/tsbo/agenttools/<tool>/{domain,usecase,port,adapter/cli}/
│       ├── src/main/resources/openapi.yaml
│       └── src/test/java/
├── prompts/<role>/<name>.md   Prompt Templates (content, not code)
├── types/                  Document Type schemas: document, defs, <type>, <type>.ext-<name>, finding.kind-<name>
├── .agent-tools/           marks the repo root as the framework's own Workspace (from end of P1)
│   ├── config.yaml         committed
│   ├── index/ · logs/      gitignored
├── docs/<type>/            the framework's Documents (from P2, via `at-doc` and its Frontends) — committed
│   └── adr/                framework ADRs, ADR-NNNN-slug.md, written through the doc Tool
├── tasks/                  the framework's Tasks (from end of P1) — committed
├── runs/                   Run records — gitignored
├── assembly/               last Maven module: assembles dist/ (launchers from the contracts' executable tags)
├── bin/                    launcher script templates (sh + cmd)
├── dist/                   assembled distribution — gitignored
│   ├── bin/                generated launchers (put on PATH)
│   ├── lib/                Tool jars + Whitelist jars, shared
│   ├── prompts/
│   └── types/
└── workspaces/             development Workspaces — gitignored
```

- Maven coordinates: groupId `com.gft.tsbo.agenttools`, artifactId = Tool name.
- Build output stays in each module's `target/`; `dist/` is assembled from it.
- Prompt Templates in `dist/prompts/` can be overridden per Workspace.
- The repo root is the framework's own Workspace (Transformation kind `creation`); `architecture/` stays the human-curated narrative and holds no Documents.
- The ADRs live in `docs/adr/` (since P2, imported from the former `architecture/adr/`) and are created and changed only through the doc Tool (Agents with `at-doc`, humans with `at-spec`).

## Tools

| Tool | Executable | Job | Phase |
|---|---|---|---|
| task | `at-task` | Tasks and Groups (create, disable/enable, delete), dependencies, input/output document checks, Blockers, Reviews, progress | P1 |
| template | `at-template` | Renders Prompt Templates into Prompts | P1 |
| doc | `at-doc` | Writing every Document of the store (`create`, `revise`, lifecycle, `reanchor`, `import`), plus store-wide reading and checking: `find`/`show`/`list` by any frontmatter field, link and evidence, `lint`/`validate`/`schema`, `reindex`, `graph`; the Agents' Executable | P2 |
| | `at-spec` | Frontend for humans: writing specs and ADRs: `create`, `revise`, lifecycle (`submit`, `approve`, `rework`, `supersede`), `reanchor`, `import`; `show`/`list`/`lint` of its own types | P2 |
| | `at-review` | Frontend for humans: writing Review Reports: `create --task --verdict`, `revise`, lifecycle, `reanchor`; `submit` also links the report to its Task through `at-task review submit`; `show`/`list`/`lint` of its own type | P2 |
| prompt-runner | `at-prompt-runner` | Runs one Agent (or the Orchestrator loop) via a pluggable AI-CLI adapter; records each Run | P3 |
| workspace | `at-workspace` | `init` / `status` of a Transformation Workspace | P3 |
| facts | `at-source-inventory` | Scans of source trees into Facts (files, languages, sizes, build units, module graph); drift, summary, `find` | P3 |
| | `at-facts` | Questions about the Fact Base: `find`, `show`, relation traversal, diff between Scans | P7 |

The `facts` Tool owns the Fact Base (`<ws>/facts/`, format per [Source inventory facts](roadmap/tickets/018-source-inventory-facts.md)) and is exposed through two executables, each a tag-selected subset of one contract ([ADR 0005](../docs/adr/ADR-0005-a-tool-may-expose-several-executables-ea.md)). The `doc` Tool does the same for the Document store in `docs/`; `at-doc` writes every type of the store, and its other executables are Frontends for humans over subsets of those types ([Spec/ADR tool and document store](roadmap/tickets/023-spec-adr-tool-and-document-store.md), [The review Executable](roadmap/tickets/053-the-review-executable.md), [Expressive Executables for humans](roadmap/tickets/054-expressive-executables-for-humans.md)).

Every Tool: one or more executables, shared `common` module, Clean Architecture (core → ports → adapters), OpenAPI contract from which the CLI is derived ([OpenAPI to CLI mapping](roadmap/tickets/004-openapi-cli-mapping.md)), shared behaviour per [CLI conventions](roadmap/tickets/005-cli-conventions.md).
