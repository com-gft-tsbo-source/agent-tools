# agent-tools

A small agentic framework for source-code **Transformations** (legacy migration, creation, documentation): deterministic Java 21 CLI **Tools** plus LLM **Agents**, with a human in the loop. State: planning is complete; the next step is building **P0**. There is no code yet.

## Vocabulary

Use the terms from `CONTEXT.md` exactly (Transformation, Workspace, Task List, Handle, Agent Command, …). When a new term is settled, add it there.

## Where truth lives

- Big picture and principles: `architecture/VISION.md`
- Repository layout and the list of Tools: `architecture/README.md`
- What to build in a phase, and its "done when": `architecture/roadmap/phase-N-*.md`
- Why something is designed the way it is, and its exact rules: the decision ticket in `architecture/roadmap/tickets/` (index: "Decisions so far" in `architecture/roadmap/map.md`) and the ADRs in `architecture/adr/`

The ticket or ADR is the single source of truth. Read it before implementing or changing behaviour it decides.

## Standing constraints

- Java OpenJDK 21, JDK first. External libraries only via the Whitelist (`WHITELIST.md`, created in P0; proposal in the "Initial whitelist" ticket). Build: Maven + JUnit 5.
- Clean Architecture in every Tool (`domain` / `usecase` / `port` / `adapter.*`). Each Tool has an OpenAPI contract, and its CLI is derived from it (`architecture/adr/0002-cli-derived-from-openapi.md`).
- Templates: Go `text/template`, implemented in-house (`architecture/adr/0004-go-templates.md`).
- The product never uses git for its own operation. Developing it uses git normally.
- **Test Project isolation**: framework code, prompts and docs stay codebase-agnostic. `minijinja-cli` serves only to exercise the framework end to end; nothing specific to it enters the design.

## Changing a decision

Reopen the Wayfinder map (`/mattpocock-skills:wayfinder architecture/roadmap/map.md`) with a new ticket, rather than editing an existing resolution. Conventions for editing planning docs are in `architecture/CLAUDE.md`.

## Git workflow

Work branch off `main` → commits → PR to `main`. The `gh` CLI is not installed: push the branch and give the user `https://github.com/com-gft-tsbo-source/agent-tools/compare/main...<branch>`.

## Environment gotchas (Windows)

- Run git through the PowerShell tool. The Bash tool's working-directory handling is unreliable on this machine.
- Multi-line commit messages: write the message to a file in the scratchpad, then `git commit -F <file>`. PowerShell 5.1 splits multi-line `-m` arguments.
- If `git add <dir>` fails with "unable to create temporary file", stage the files one by one.
- SSH pushes fail when the user's key isn't loaded ("Permission denied (publickey)"). Report it to the user, who will push.
