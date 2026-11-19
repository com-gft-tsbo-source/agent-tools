---
id: BRIEF-01M7TEXK78576S0SYSPDD14AAH
handle: BRIEF-0001
type: brief
title: agent-tools framework
status: approved
revision: 4
created: 2026-11-19T17:50:53.182105100Z
updated: 2026-11-19T17:58:47.834702000Z
author: agent:author
refs:
  - id: T-0008
    rel: derives-from
  - id: ADR-01M7MR02CRS3RWW840FFZH5F9G
    rel: depends-on
    name: adr1
  - id: ADR-01M7MR02CRYDMWBS7G4JAJT3ZY
    rel: depends-on
    name: adr2
  - id: ADR-01M7MR02CT4VN2ZBBEE666Z818
    rel: depends-on
    name: adr3
  - id: ADR-01M7MR02CTZF51KSHPNQKCX3MK
    rel: depends-on
    name: adr4
  - id: ADR-01M7MR02CTZT2258X22REBMZYJ
    rel: depends-on
    name: adr5
  - id: ADR-01M7MR02CTYGYD04HCNCK2QAZX
    rel: depends-on
    name: adr6
constraints:
  - Java OpenJDK 21, JDK first; external libraries only via WHITELIST.md, guarded
    by the Maven enforcer.
  - Maven and JUnit 5.
  - Clean Architecture in every Tool (domain / usecase / port / adapter.*).
  - Each Tool has an OpenAPI contract, and its CLI is derived from it at runtime (ADR-0002).
  - 'GNU motto: each Tool does one thing, well and comprehensively; a Tool may expose
    several Executables (ADR-0005); Tools call each other in-process through their
    contract (ADR-0006).'
  - 'One template language: Go text/template, implemented in-house (ADR-0004).'
  - The product never uses git for its own operation.
  - 'Test Project isolation: framework code, prompts and docs stay codebase-agnostic.'
target-architecture: given
goals:
  - 'A small, self-built agentic framework for source-code Transformations of three
    kinds: migration, creation, documentation.'
  - 'A human in the loop at every decisive step: the Brief, the target architecture,
    the Plan, Blockers, Reviews.'
  - Deterministic Tools do everything that can be decided without AI; Agents work
    through generic Prompt Templates, one per role × step.
  - 'Self-hosting: the framework is built with its own Tools and, from P3 on, with
    its own generic prompts.'
  - 'Shipped as the agent-tools Claude Code marketplace with two plugins: agent-tools-core
    (the Tools meant for outside use, at-roadmap among them, and the adapted skills,
    usable on their own) and agent-tools-framework (Prompt Templates, Types, Agents,
    commands).'
  - 'Analysis at scale for large legacy codebases: a fact base and evidence-backed
    models.'
  - 'End-to-end proof on the Test Project: a Migration, and a Documentation Transformation
    whose Documents feed a separate Creation.'
target-stack:
  - Java OpenJDK 21
  - Maven
  - JUnit 5
kind: creation
submitted:
  by: agent:author
  at: 2026-11-19T17:51:39.230371100Z
  revision: 3
approved:
  by: human:tsbo
  at: 2026-11-19T17:58:47.834702000Z
  revision: 4
---
## Purpose

agent-tools is a small, self-built agentic framework for source-code Transformations. Above all it migrates legacy code to a modern, re-architected codebase; it also creates new products from nothing (Creation) and documents existing code without changing it (Documentation). Each Transformation lives in its own Workspace and starts from a human-authored Brief like this one. The Transformation Plan derived from it is organised into Groups of Tasks, which Agents work through one Task at a time.

It serves two kinds of user. Humans write the Brief, own every decision, answer Blockers, approve Reviews and grant Parallel Mode. Agents, each one AI-CLI invocation on a rendered Prompt, play the roles Orchestrator, Meta-Agent, Analyst, Author, Coder and Reviewer. This Brief is the framework's own: kind `creation`, built in the repository that is also its Workspace. The source of the vision is [VISION.md](../../architecture/VISION.md).

## Target architecture

The architecture is given; it is not to be proposed again.

**Tools.** A Tool is a deterministic Java CLI program without AI. Low-level work is always done by Tools, and anything that can be decided deterministically is decided by a Tool. The Tools and their Executables:

- `task` (`at-task`): Tasks and Groups, dependencies, input and output checks, Blockers, Reviews, progress; `next` gives the first Ready Task in Planned Order.
- `template` (`at-template`): renders Prompt Templates into Prompts.
- `doc` (`at-doc`, the Agents' Executable for every Document Type; `at-spec` and `at-review`, Frontends for humans over specs and ADRs, and Review Reports): the Document store in `docs/<type>/` with its lifecycle, queries and checks.
- `prompt-runner` (`at-prompt-runner`): runs one Agent, or the Orchestrator's headless loop, through a pluggable AI-CLI adapter and records each Run.
- `workspace` (`at-workspace`): `init` and `status` of a Transformation Workspace.
- `facts` (`at-source-inventory`, `at-facts`): Scans of source trees into immutable, hashed Facts, and questions about the Fact Base.
- `roadmap` (`at-roadmap`): a Roadmap per effort, with a Map and decision tickets, kept apart from the Task List and the Document store.

**Inside a Tool.** Each Tool is one Maven module with Clean Architecture: `domain` and `usecase` at the core, `port` interfaces, `adapter.*` implementations; dependencies point inwards. Its OpenAPI contract (`openapi.yaml`) is the single description of its operations, and a generic dispatcher derives the CLI from it at runtime ([ADR-0002][adr2]). A Tool may expose several Executables, each a tag-selected subset of its contract ([ADR-0005][adr5]), and Tools call each other in-process through their contracts ([ADR-0006][adr6]). Tools share a `common` module for Documents, the contract loader and the CLI dispatcher. The Prompt Templates and Task definitions use Go `text/template`, implemented in-house ([ADR-0004][adr4]).

**Plugins.** The framework ships as the `agent-tools` Claude Code marketplace with two plugins: `agent-tools-core` holds the launchers of the Tools meant for outside use (`at-roadmap` among them), a skill explaining them and the adapted upstream skills, usable on their own; `agent-tools-framework` holds the Transformation framework itself, with its Prompt Templates, Types, Agents and commands.

**Workspace.** A Workspace is a directory marked by `.agent-tools/` (with `config.yaml`, Workspace overrides of prompts and types, and the gitignored indexes and logs). Documents live in `docs/<type>/`, Tasks and Groups in `tasks/`, Run records in `runs/`, Facts in `facts/`. The repository layout is described in [README.md](../../architecture/README.md).

## Principles

These shape every design decision; the constraints above are the hard ones among them.

- **Readable by default**: `--format md` is every Tool's readable output, derived generically from its JSON response.
- **Whole lists unless limited**: a list command returns all of it; `--limit` caps it, and only then `--offset` skips.
- **Named after the task**: an Executable offers only the operations its task needs and refuses work belonging to another. Agents use the generic Executable; humans get Frontends over subsets of it, and every check that matters is a rule of the type.
- **Agent-friendly CLIs**: Executables are prefixed `at-`, write JSON on stdout and RFC 9457 errors on stderr, and use a fixed exit-code table that tells "waiting for the human" (10) from "done" (11).
- **Agent Commands**: Agents get dedicated operations that each answer one question, marked `x-agent: true`; Prompt Templates use only those.
- **Stop the line**: a single open Blocker halts all processing until the human answers it ([ADR-0003][adr3]).
- **Outputs are a contract**: a Task's outputs name what it promises to a person or a follow-up Task, and are its success test.
- **State changes only through transitions**: Task states change only through commands that enforce their rules; "ready" and "blocked" are derived, never stored.
- **Generic prompts, project-specific Brief**: one Prompt Template per role × step, inputs named by role, supported Transformation kinds declared; everything project-specific lives in the Brief.
- **Facts are not Documents**: Tools extract Facts from source code into immutable, hashed Scans that Documents can cite through Evidence Anchors.
- **Plain files as storage**: Documents, Tasks included, are Markdown with frontmatter and a `revision` for optimistic concurrency; each Tool's JSON index is only a rebuildable cache.
- **Strict but extensible Documents**: type schemas reject unknown fields, yet built-in types can be extended by Type Extensions, never altered.
- **Two identities**: every Document has an internal Document ID that never changes and a short Handle for humans and Agents ([ADR-0001][adr1]).
- **Approved means frozen**: approved Documents are never edited, only superseded, so code traces to the exact spec it was built from.
- **Cheap to interrupt**: an aborted Run releases its Task without costing an attempt; failed Runs count towards a limit that raises a Blocker.
- **Large inputs in small Tasks**: Sets and Loops expand into small Instance Tasks whose structured Findings are merged by Tools.
- **Sequential by default**: Agents run one at a time; several only when the human grants Parallel Mode.
- **Local and self-built** over third-party applications; external libraries only as listed in [WHITELIST.md](../../WHITELIST.md).

## Out of scope

- Third-party applications as part of the product: no external workflow engines, trackers or services; the AI CLI is reached only through `at-prompt-runner`'s adapter.
- git in the product: the framework never uses git for its own operation. Developing the framework uses git normally.
- Anything specific to a Test Project: `minijinja-cli` only exercises the framework end to end, and nothing about it enters the framework's design, prompts or Tools.

<!-- Link definitions generated from refs and evidence; do not edit. -->
[adr1]: <../adr/ADR-0001-two-identities-per-document-internal-doc.md> "ADR-0001"
[adr2]: <../adr/ADR-0002-tool-clis-are-derived-at-runtime-from-th.md> "ADR-0002"
[adr3]: <../adr/ADR-0003-a-single-open-blocker-stops-all-processi.md> "ADR-0003"
[adr4]: <../adr/ADR-0004-go-text-template-as-the-single-template.md> "ADR-0004"
[adr5]: <../adr/ADR-0005-a-tool-may-expose-several-executables-ea.md> "ADR-0005"
[adr6]: <../adr/ADR-0006-tools-call-each-other-in-process-through.md> "ADR-0006"
