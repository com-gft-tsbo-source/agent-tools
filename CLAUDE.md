# agent-tools

A small agentic framework for source-code **Transformations** (legacy migration, creation, documentation): deterministic Java 21 CLI **Tools** plus LLM **Agents**, with a human in the loop. State: **P0**, **P1** (P1a, P1b), **P2** and **P2b** are done and reviewed. The repo root is the framework's own Workspace: from **P2** on, the work is tracked as Tasks in `tasks/`, one Group per phase (`p2` …). Build first (`mvn verify`), then `dist/bin/at-task next` shows the next Task and `dist/bin/at-task list --filter 'group = <phase>'` a whole phase; record your work with the Agent Commands (`start`, `log`, `finish`, `blocker add`). Set `AGENT_TOOLS_COMMON_AUTHOR=agent:<role>` when you act as an Agent.

**"Work on T-NNNN"** (or "Process T-NNNN", "Führe T-NNNN aus") means: `dist/bin/at-template render --task T-NNNN --format text` prints the Prompt of the Task's current Stage (its description, its Group's working rules, its inputs and outputs, the Agent Commands). While a Preflight is due, that is the Preflight Prompt: it checks the Task with you first and then goes on with the Task's own Prompt, included at its end, two Runs in one session. Follow that Prompt. It is complete by design: what it lacks belongs in the Task, its Group or the template, not in the human's request.

**What comes next** ([One next across Tasks and tickets](roadmap/ticket/TICKET-0117-one-next-across-tasks-and-tickets.md); by hand until `at-prompt-runner next` exists):

1. A ticket that concerns a not-done Task comes first: one an open Blocker names (`dist/bin/at-task next` lists them), or one an input glob of the Task matches while it is unresolved (`dist/bin/at-task show T-NNNN`, `dist/bin/at-roadmap ticket show`). Its own blockers come before it; a `grilling` or `prototype` ticket needs the human.
2. Else the Task `dist/bin/at-task next` hands out.
3. When the Task List is empty, the frontier of `MAP-0001` (`dist/bin/at-roadmap frontier MAP-0001`).
4. Last the Map itself: the human graduates fog into tickets, derives the next phase or reaches the Map.

**"Detail T-NNNN"** (or "Detailliere T-NNNN") prepares a Task so that "Work on T-NNNN" needs nothing else ([Complete Task Prompts](roadmap/ticket/TICKET-0032-complete-task-prompts.md)). It is Detailing, part of working the Task List, not deciding ([An uninterrupted Task List](roadmap/ticket/TICKET-0116-an-uninterrupted-task-list.md)). Act as `agent:meta`; change no code.

1. Read the Task (`dist/bin/at-task show T-NNNN`), the phase file of its Group and the tickets and code it touches. Render its Prompt with `dist/bin/at-template render --task T-NNNN --format text`.
2. List what the tickets leave open or what contradicts the code. Settle each point with the human before writing anything: invoke `agent-tools-core:grilling` with the Task as subject, purpose "detail" and the files of step 1 as its frame; decide nothing yourself. Give each point its level: **Task** (concerns this Task only), **detail** (concerns several Tasks of the Task List) or **decision** (changes a decision, fills a gap in one, or reaches beyond the Task List).
3. Record the decisions by level, with `at-roadmap` on `MAP-0001` (`ticket create`, `claim`, `ticket resolve` with its Resolution and `gist`; `architecture/CLAUDE.md` describes the conventions). Task-level points go into the Task only (step 4). Detail points go into one `grilling` ticket "Detailing …" that names the Tasks it details by Handle and carries no `amends` ref; the Tasks name it as an input. Decision points go into one `grilling` ticket with an `amends` ref to each ticket it amends. Leave the phase file untouched.
4. Update the Task with `dist/bin/at-task update` (body as a JSON file): a full description (scope, what to build on, the tests), named `inputs` (the phase file and the tickets by glob, Documents by Handle), and outputs naming what a person or a follow-up Task relies on (files by `path`, Documents, `enrich` targets; see [Outputs as a contract](roadmap/ticket/TICKET-0041-outputs-as-a-contract.md)). A description is rendered as a template, so it must not contain `{{`.
5. Render the Prompt again and check that it is complete. Then branch `<phase>/plan-<short-name>` off main (`<phase>` is the Task's Group, e.g. `p2b`), commit and open the PR. Before working on code, read `tools/CLAUDE.md`: build, module and package layout, adding a Tool, tests.

## Vocabulary

Use the terms from `CONTEXT.md` exactly (Transformation, Workspace, Task List, Handle, Agent Command, …). When a new term is settled, add it there.

## Where truth lives

- Big picture and principles: `architecture/VISION.md`
- Repository layout and the list of Tools: `architecture/README.md`
- What to build in a phase, and its "done when": `architecture/roadmap/phase-N-*.md`
- Why something is designed the way it is, and its exact rules: the decision ticket in `roadmap/ticket/` (index: "Decisions so far" of `MAP-0001`, read with `at-roadmap show MAP-0001`) and the ADRs in `docs/adr/`

The ticket or ADR is the single source of truth. Read it before implementing or changing behaviour it decides.

## Standing constraints

- Java OpenJDK 21, JDK first. External libraries only via the Whitelist (`WHITELIST.md`). Build: Maven + JUnit 5.
- Clean Architecture in every Tool (`domain` / `usecase` / `port` / `adapter.*`). Each Tool has an OpenAPI contract, and its CLI is derived from it (`docs/adr/ADR-0002-tool-clis-are-derived-at-runtime-from-th.md`).
- Templates: Go `text/template`, implemented in-house (`docs/adr/ADR-0004-go-text-template-as-the-single-template.md`).
- The product never uses git for its own operation. Developing it uses git normally.
- **Test Project isolation**: framework code, prompts and docs stay codebase-agnostic. `minijinja-cli` serves only to exercise the framework end to end; nothing specific to it enters the design.

## Changing a decision

Tend the Map (`/agent-tools-core:wayfinder MAP-0001`) and add a new ticket that amends the old one, rather than editing an existing resolution. Conventions for editing planning docs are in `architecture/CLAUDE.md`.

## Adapted upstream skills

`plugins/core/skills/` holds skills adapted from `mattpocock/skills` ([Adapted upstream skills](roadmap/ticket/TICKET-0062-adapted-upstream-skills.md)). Edit the adapted skill and record why in its `ADAPTATIONS.md`, then run `scripts/skills/refresh.sh` to regenerate its patch; never edit `upstream/` or `patches/` by hand. A new upstream release comes in with `scripts/skills/update.sh [<tag>]`. Activate the pre-commit hook that runs `scripts/skills/check.sh` once per clone: `git config core.hooksPath scripts/hooks`.

## Git workflow

Work branch off `main` → commits → PR to `main`. Create the PR with the `gh` CLI at `C:\Users\tsbo\Apps\gh\bin\gh.exe` (not on `PATH`): push the branch, write the body to a file in the scratchpad, then `& "C:\Users\tsbo\Apps\gh\bin\gh.exe" pr create --base main --title '…' --body-file <file>`. Check first with `gh pr list --head <branch>`, since the user may already have opened one.

## Environment gotchas (Windows)

- Run git through the PowerShell tool. The Bash tool's working-directory handling is unreliable on this machine.
- Run `mvn verify` through the Bash tool, with an absolute POM path: `mvn -q -f C:/Users/tsbo/Projects/agent-tools/pom.xml verify`. From the PowerShell tool, `bash` cannot start `/usr/bin/find` ("Permission denied"), so `SetsAndLoopsCliTest` fails and the build stops at `task`. The Bash tool then reports exit 1 with "claude-…-cwd: No such file or directory"; that message is harmless, the build's own exit code counts.
- Commit changes under `upstream/`, `patches/` or `plugins/core/` through the Bash tool (`git -C C:/Users/tsbo/Projects/agent-tools commit -F <file>`). The pre-commit hook runs `scripts/skills/check.sh`, which needs `find`: from the PowerShell tool it fails as above and blocks the commit. Never skip the hook. In the Bash tool `/tmp` is not writable, so first `export TMPDIR=<scratchpad>/tmp` for the hook and for every script in `scripts/skills/`.
- Multi-line commit messages: write the message to a file in the scratchpad, then `git commit -F <file>`. PowerShell 5.1 splits multi-line `-m` arguments.
- Double quotes inside arguments to native programs (e.g. a `gh` title) must be escaped as `\"` in PowerShell 5.1, or the argument is split at the spaces.
- If `git add <dir>` fails with "unable to create temporary file", stage the files one by one.
- SSH pushes fail when the user's key isn't loaded ("Permission denied (publickey)"). Report it to the user, who will push.

## Agent skills

### Issue tracker

Maps and tickets live in the Workspace's roadmap store (`roadmap/`), written only through `at-roadmap`. See `docs/agents/issue-tracker.md`.

### Domain docs

Single-context: one `CONTEXT.md` and `docs/adr/` at the repo root. See `docs/agents/domain.md`.
