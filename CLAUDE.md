# agent-tools

A small agentic framework for source-code **Transformations** (legacy migration, creation, documentation): deterministic Java 21 CLI **Tools** plus LLM **Agents**, with a human in the loop. State: **P0** and **P1** (P1a, P1b) are done and reviewed. The repo root is the framework's own Workspace: from **P2** on, the work is tracked as Tasks in `tasks/` (Group `p2`). Build first (`mvn verify`), then `dist/bin/at-task next` shows the next Task and `dist/bin/at-task list --group p2` the whole phase; record your work with the Agent Commands (`start`, `log`, `finish`, `blocker add`). Set `AGENT_TOOLS_COMMON_AUTHOR=agent:<role>` when you act as an Agent. Before working on code, read `tools/CLAUDE.md`: build, module and package layout, adding a Tool, tests.

## Vocabulary

Use the terms from `CONTEXT.md` exactly (Transformation, Workspace, Task List, Handle, Agent Command, …). When a new term is settled, add it there.

## Where truth lives

- Big picture and principles: `architecture/VISION.md`
- Repository layout and the list of Tools: `architecture/README.md`
- What to build in a phase, and its "done when": `architecture/roadmap/phase-N-*.md`
- Why something is designed the way it is, and its exact rules: the decision ticket in `architecture/roadmap/tickets/` (index: "Decisions so far" in `architecture/roadmap/map.md`) and the ADRs in `architecture/adr/`

The ticket or ADR is the single source of truth. Read it before implementing or changing behaviour it decides.

## Standing constraints

- Java OpenJDK 21, JDK first. External libraries only via the Whitelist (`WHITELIST.md`). Build: Maven + JUnit 5.
- Clean Architecture in every Tool (`domain` / `usecase` / `port` / `adapter.*`). Each Tool has an OpenAPI contract, and its CLI is derived from it (`architecture/adr/0002-cli-derived-from-openapi.md`).
- Templates: Go `text/template`, implemented in-house (`architecture/adr/0004-go-templates.md`).
- The product never uses git for its own operation. Developing it uses git normally.
- **Test Project isolation**: framework code, prompts and docs stay codebase-agnostic. `minijinja-cli` serves only to exercise the framework end to end; nothing specific to it enters the design.

## Changing a decision

Reopen the Wayfinder map (`/mattpocock-skills:wayfinder architecture/roadmap/map.md`) with a new ticket, rather than editing an existing resolution. Conventions for editing planning docs are in `architecture/CLAUDE.md`.

## Git workflow

Work branch off `main` → commits → PR to `main`. Create the PR with the `gh` CLI at `C:\Users\tsbo\Apps\gh\bin\gh.exe` (not on `PATH`): push the branch, write the body to a file in the scratchpad, then `& "C:\Users\tsbo\Apps\gh\bin\gh.exe" pr create --base main --title '…' --body-file <file>`. Check first with `gh pr list --head <branch>`, since the user may already have opened one.

## Environment gotchas (Windows)

- Run git through the PowerShell tool. The Bash tool's working-directory handling is unreliable on this machine.
- Run `mvn verify` through the Bash tool, with an absolute POM path: `mvn -q -f C:/Users/tsbo/Projects/agent-tools/pom.xml verify`. From the PowerShell tool, `bash` cannot start `/usr/bin/find` ("Permission denied"), so `SetsAndLoopsCliTest` fails and the build stops at `task`. The Bash tool then reports exit 1 with "claude-…-cwd: No such file or directory"; that message is harmless, the build's own exit code counts.
- Multi-line commit messages: write the message to a file in the scratchpad, then `git commit -F <file>`. PowerShell 5.1 splits multi-line `-m` arguments.
- Double quotes inside arguments to native programs (e.g. a `gh` title) must be escaped as `\"` in PowerShell 5.1, or the argument is split at the spaces.
- If `git add <dir>` fails with "unable to create temporary file", stage the files one by one.
- SSH pushes fail when the user's key isn't loaded ("Permission denied (publickey)"). Report it to the user, who will push.
