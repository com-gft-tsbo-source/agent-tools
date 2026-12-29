# agent-tools

A small agentic framework for source-code **Transformations** (legacy migration, creation, documentation): deterministic Java 21 CLI **Tools** plus LLM **Agents**, with a human in the loop. State: **P0**, **P1** (P1a, P1b), **P2**, **P2b**, **P3**, **P4**, **P5**, **P5b** and **P6** are done and reviewed. The repo root is the framework's own Workspace: from **P2** on, the work is tracked as Tasks in `tasks/`, one Group per phase (`p2` …). Build first (`mvn verify`), then `dist/bin/at-prompt-runner next` shows what comes next and `dist/bin/at-task list --filter 'group = <phase>'` a whole phase; record your work with the Agent Commands (`start`, `log`, `finish`, `refine`, `blocker add`; `consult`, `dialogue` and `resume` for a Dialogue with the human). Set `AGENT_TOOLS_COMMON_AUTHOR=agent:<role>` when you act as an Agent.

**"Work on T-NNNN"** (or "Process T-NNNN", "Führe T-NNNN aus") means: `dist/bin/at-template render --task T-NNNN --format text` prints the Prompt of the Task's current Stage (its description, its Group's working rules, its inputs and outputs, the Agent Commands). While a Preflight is due, that is the Preflight Prompt: it checks the Task with you first and then goes on with the Task's own Prompt, included at its end, two Runs in one session. For an `awaiting-human` Task it is `dialogue/consult`: a session, not a Run, that holds with the human the Dialogue a Run opened with `consult`, records it with `dialogue` and hands the Task back to its Stage with `resume`. Follow that Prompt. It is complete by design: what it lacks belongs in the Task, its Group or the template, not in the human's request.

**What comes next**: `dist/bin/at-prompt-runner next` shows the one next item over the Task List and the Roadmap, with the reason ([One next across Tasks and tickets](roadmap/ticket/TICKET-0117-one-next-across-tasks-and-tickets.md), [The order and the stops of at-prompt-runner next](roadmap/ticket/TICKET-0169-the-order-and-the-stops-of-at-prompt-run.md), [Interaction Modes in the Tools](roadmap/ticket/TICKET-0184-interaction-modes-in-the-tools.md) item 12); it starts and claims nothing. `--help` has the order and the stops. What to do with its answer:

- Exit 0, a Task: "Work on" it. A ticket is agent-driven: claim and work it. A Group (`kind: group`, once the Task List is empty) is the next one of the Transformation Plan to create, in one go, on a branch and PR of their own: `at-task group create` with the item's key and title, then its Task "Detail <key>" (`at-task create --group <key> --task-type group-detail --role meta --labels no-code`) with the Plan and the phase file the Plan links for that Group as inputs. `next` then hands out that Task.
- Exit 10, `waiting-for-human` lists what the human has to do: resolve a Blocker, decide a `grilling` or `prototype` ticket, review or approve a Task, "Work on" an `awaiting-human` Task to hold its Dialogue, supersede a Transformation Plan `next` cannot read ([A Transformation Plan next cannot read](roadmap/ticket/TICKET-0191-a-transformation-plan-next-cannot-read.md)). For a Map, the human graduates fog into tickets, derives the next phase or reaches the Map. The human may take a ticket earlier.
- Exit 14: a Task or ticket is being worked on. Exit 11: nothing is left.

**"Detail T-NNNN"** (or "Detailliere T-NNNN") prepares a Task so that "Work on T-NNNN" needs nothing else ([Complete Task Prompts](roadmap/ticket/TICKET-0032-complete-task-prompts.md)). It is Detailing, part of working the Task List, not deciding ([An uninterrupted Task List](roadmap/ticket/TICKET-0116-an-uninterrupted-task-list.md)). Detailing is the Task's Preflight, whose Prompt (`prompts/preflight-task.md`) is its one written procedure: it settles the open points with the human by level and records them in the Task (`refine`), in one ticket of kind `detail` (the Tasks in `tasks`, a `details` ref to each decision ticket it pins down) and in one `grilling` ticket with `amends`. "Work on T-NNNN" runs that Preflight anyway when a Task is due for one ([Enforcing Preflight and ticket waits in at-task](roadmap/ticket/TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) item 9), so "Detail T-NNNN" is optional: it runs the Preflight ahead of time, in a session and a PR of its own. Act as `agent:meta`; change no code.

1. For an `open` Task, ask the human to run `! dist/bin/at-task preflight T-NNNN --revision <n>`, which puts it into `draft`; a Task in `draft` is due already.
2. Branch `<phase>/plan-<short-name>` off main (`<phase>` is the Task's Group, e.g. `p3`).
3. Render the Preflight Prompt with `dist/bin/at-template render --task T-NNNN --format text` and follow it through the Preflight Run, `architecture/CLAUDE.md` giving the conventions for the tickets on `MAP-0001`. Stop after the Preflight Run and its approval: no Execute Run.
4. Render the Prompt again (now the Task's own) and check that it is complete. Commit and open the PR. Before working on code, read `tools/CLAUDE.md`: build, module and package layout, adding a Tool, tests.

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

`plugins/core/skills/` holds, besides `detailing`, skills adapted from `mattpocock/skills` ([Adapted upstream skills](roadmap/ticket/TICKET-0062-adapted-upstream-skills.md)). Edit the adapted skill and record why in its `ADAPTATIONS.md`, then run `scripts/skills/refresh.sh` to regenerate its patch; never edit `upstream/` or `patches/` by hand. A new upstream release comes in with `scripts/skills/update.sh [<tag>]`. Activate the pre-commit hook that runs `scripts/skills/check.sh` once per clone: `git config core.hooksPath scripts/hooks`.

`detailing` is the framework's own skill, not an adapted one: it has no upstream original, so it is not in `upstream/matt-pocock-skills/upstream.yaml`, has no patch and no `ADAPTATIONS.md`, and is edited directly. It takes its method from `grilling`, so check it when `grilling` changes.

## Git workflow

Work branch off `main` → commits → PR to `main`. Create the PR with the `gh` CLI at `C:\Users\tsbo\Apps\gh\bin\gh.exe` (not on `PATH`): push the branch, write the body to a file in the scratchpad, then `& "C:\Users\tsbo\Apps\gh\bin\gh.exe" pr create --base main --title '…' --body-file <file>`. Check first with `gh pr list --head <branch>`, since the user may already have opened one.

## Environment gotchas (Windows)

- Run git through the PowerShell tool. The Bash tool's working-directory handling is unreliable on this machine.
- Run `mvn verify` through the Bash tool, with an absolute POM path: `mvn -q -f C:/Users/tsbo/Projects/agent-tools/pom.xml verify`. From the PowerShell tool, `bash` cannot start `/usr/bin/find` ("Permission denied"), so `SetsAndLoopsCliTest` fails and the build stops at `task`. The Bash tool then reports exit 1 with "claude-…-cwd: No such file or directory"; that message is harmless, the build's own exit code counts.
- Commit changes under `upstream/`, `patches/` or `plugins/core/` through the Bash tool (`git -C C:/Users/tsbo/Projects/agent-tools commit -F <file>`). The pre-commit hook runs `scripts/skills/check.sh`, which needs `find`: from the PowerShell tool it fails as above and blocks the commit. Never skip the hook. In the Bash tool `/tmp` is not writable, so first `export TMPDIR=<scratchpad>/tmp` for the hook and for every script in `scripts/skills/`.
- The `dist/bin` launchers write the arguments into a file from `mktemp`. In the Bash tool the preset `TMPDIR` (`/c/…`) and `/tmp` are not writable, so every `dist/bin/at-*` call fails ("cannot create a temporary file") until `export TMPDIR=C:/<scratchpad>/tmp` (Windows form `C:/…`, the directory created first). From the PowerShell tool, `bash dist/bin/at-*` needs nothing.
- Multi-line commit messages: write the message to a file in the scratchpad, then `git commit -F <file>`. PowerShell 5.1 splits multi-line `-m` arguments.
- Double quotes inside arguments to native programs (e.g. a `gh` title) must be escaped as `\"` in PowerShell 5.1, or the argument is split at the spaces.
- If `git add <dir>` fails with "unable to create temporary file", stage the files one by one.
- SSH pushes fail when the user's key isn't loaded ("Permission denied (publickey)"). Report it to the user, who will push.

## Agent skills

### Issue tracker

Maps and tickets live in the Workspace's roadmap store (`roadmap/`), written only through `at-roadmap`. See `docs/agents/issue-tracker.md`.

### Domain docs

Single-context: one `CONTEXT.md` and `docs/adr/` at the repo root. See `docs/agents/domain.md`.
