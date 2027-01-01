# agent-tools

A small agentic framework for source-code **Transformations** (legacy migration, creation, documentation): deterministic Java 21 CLI **Tools** plus LLM **Agents**, with a human in the loop. State: **P0**, **P1** (P1a, P1b), **P2**, **P2b**, **P3**, **P4**, **P5**, **P5b**, **P6**, **P6b** and **P7** are done and reviewed. The repo root is the framework's own Workspace: from **P2** on, the work is tracked as Tasks in `tasks/`, one Group per phase (`p2` …). Build first (`mvn verify`), then `dist/bin/at-prompt-runner next` shows what comes next and `dist/bin/at-task list --filter 'group = <phase>'` a whole phase; record your work with the Agent Commands (`start`, `log`, `finish`, `refine`, `blocker add`; `consult`, `dialogue` and `resume` for a Dialogue with the human). Set `AGENT_TOOLS_COMMON_AUTHOR=agent:<role>` when you act as an Agent.

**"Work on T-NNNN"** (or "Process T-NNNN", "Führe T-NNNN aus") means: `dist/bin/at-template render --task T-NNNN --format text` prints the Prompt of the Task's current Stage (its description, its Group's working rules, its inputs and outputs, the Agent Commands). While a Preflight is due, that is the Preflight Prompt: it checks the Task with you first and then goes on with the Task's own Prompt, included at its end, two Runs in one session. For an `awaiting-human` Task it is `dialogue/consult`: a session, not a Run, that holds with the human the Dialogue a Run opened with `consult`, records it with `dialogue` and hands the Task back to its Stage with `resume`. Follow that Prompt. It is complete by design: what it lacks belongs in the Task, its Group or the template, not in the human's request.

**The keywords**: the human chooses by keyword how much a Task or Group involves them, its Interaction Mode ([Interaction Modes](roadmap/ticket/TICKET-0183-interaction-modes.md) item 4):

| Keyword | Mode | What runs |
|---|---|---|
| "Work on T-NNNN" | `co-work` for the Task | the Task, with the human in its Preflight, approval and review |
| "Complete T-NNNN" | `automatic` for the Task | all its Stages without the human, the review by a second Agent |
| "Work on group `<key>`" | `supported` for the Group | the Group; the human takes part in its detailing, review and closing |
| "Complete group `<key>`" | `automatic` for the Group | the Group without the human |
| "Detail T-NNNN" | unchanged | only the Task's Preflight, ahead of time (below) |

- First compare the mode that applies (`interaction.mode` in `at-task show T-NNNN` or `at-task group show <key>`) with the keyword's. Only when they differ, run `dist/bin/at-task workmode <T-NNNN|key> <mode> --revision <n> --reason "<keyword>"`, `n` being the revision of the Task or Group. A `roadmap` Task stays `co-work` whatever the keyword: leave its mode alone and work it with the human.
- Only the human's own message is a keyword. A Task that `next` hands out, or that a subagent gets, is worked by its rendered Prompt in the mode that applies; never change a mode for it.
- "Complete" and the Group keywords are also the human's request for the subagents they need. Blockers reach the human in every mode.
- "Complete T-NNNN": render and follow the Prompt as for "Work on". Once the Task is `in-review`, a subagent with a fresh context reviews it, following the Prompt that `at-template render --task T-NNNN --format text` then prints (`review-task`); never review your own work. When it requests changes, work on the Task again and have a new subagent review it, until the Task is `done` or a Blocker stops it.

**Running a Group** ("Work on group `<key>`", "Complete group `<key>`"; [Interaction Modes](roadmap/ticket/TICKET-0183-interaction-modes.md) item 10): the main session works on the Group's branch ("Git workflow") and repeats `dist/bin/at-task next --group <key>` until it stops:

- Exit 0 with `action: approve`: run `at-task approve` at once, a formality without a new check. With `action: review`: a subagent with a fresh context reviews the Task, never the one that did the work.
- Exit 0 without `action`: `interaction.human` in `at-task show T-NNNN` says who takes part. `false`: a subagent with a fresh context works on the Task. `true`: work on it in the main session, stop where it needs the human's answer, approval or review, and go on with the loop once they have given it.
- Give a subagent the rendered Prompt to follow (`at-template render --task T-NNNN --format text`), not a keyword, and tell it to stay on the current branch, to commit nothing and to return after `finish` or its verdict.
- Exit 10: stop and tell the human what `waiting-for-human` lists: a Blocker, a ticket to triage, their step on a Task, or a Task of another Group this one waits for. Go on with the loop once that is done; in a new session the same keyword resumes the Group on its branch.
- Exit 14: a Task of the Group is being worked on elsewhere; stop and say so. Exit 11: the Group is finished; open its PR.
- If the Group does not exist yet, run `at-prompt-runner next`. When it shows this Group, create it as described under "Creating a Group", on the Group's branch, set the mode and start the loop. Otherwise create nothing and say why.

**What comes next**: `dist/bin/at-prompt-runner next` shows the one next item over the Task List and the Roadmap, with the reason ([One next across Tasks and tickets](roadmap/ticket/TICKET-0117-one-next-across-tasks-and-tickets.md), [The order and the stops of at-prompt-runner next](roadmap/ticket/TICKET-0169-the-order-and-the-stops-of-at-prompt-run.md), [Interaction Modes in the Tools](roadmap/ticket/TICKET-0184-interaction-modes-in-the-tools.md) item 12); it starts and claims nothing. `--help` has the order and the stops. What to do with its answer:

- Exit 0, a Task: render its Prompt and follow it, in the mode that applies. With `action: approve` run `at-task approve`; with `action: review` follow the rendered Prompt only if you did not do the work, else have a subagent with a fresh context review it. A ticket is agent-driven: claim and work it. A Group (`kind: group`, once the Task List is empty): create it, as below, on a branch and PR of its own; `next` then hands out its Detail Task.
- Exit 10, `waiting-for-human` lists what the human has to do: resolve a Blocker, triage an undecided ticket that amends what Tasks build on (its item names them in `triage`: `at-task triage <ticket> --waits <Task>` or `--not-waiting <Task> --reason "…"`, or decide the ticket; [Open tickets that amend a Task's inputs](roadmap/ticket/TICKET-0225-open-tickets-that-amend-a-task-s-inputs.md)), decide a `grilling` or `prototype` ticket, review or approve a Task, "Work on" an `awaiting-human` Task to hold its Dialogue, supersede a Transformation Plan `next` cannot read ([A Transformation Plan next cannot read](roadmap/ticket/TICKET-0191-a-transformation-plan-next-cannot-read.md)). For a Map, the human graduates fog into tickets, derives the next phase or reaches the Map. The human may take a ticket earlier.
- Exit 14: a Task or ticket is being worked on. Exit 11: nothing is left.

**Creating a Group** that `at-prompt-runner next` shows, in one go ([Interaction Modes](roadmap/ticket/TICKET-0183-interaction-modes.md) items 8 and 11):

1. `at-task group create --key <key> --title "<title>"` with the item's key and title. The Detail Task completes its description.
2. Its first Task, "Detail <key>": `at-task create --group <key> --title "Detail <key>" --task-type group-detail --role meta --template work-on-task --review human --labels no-code --body @<file>`. The body has the `inputs`, the Plan (`{"name": "plan", "id": "PLAN-NNNN"}`, the item's `plan`) and the phase file the Plan links for the Group (`{"name": "phase", "glob": "architecture/roadmap/phase-N-*.md"}`), the phase file as an output (`{"path": "…"}`), and a `description` modelled on [Detail P7](tasks/T-0136-detail-p7.md): derive the Group's Tasks from the phase file, with Deliverables and a "done when" list in it; complete the Group's working rules in its description; settle every open ticket the phase file gives to the Group; end with a `group-review` and a `group-close` Task; detail no other Group.

**"Detail T-NNNN"** (or "Detailliere T-NNNN") prepares a Task so that "Work on T-NNNN" needs nothing else ([Complete Task Prompts](roadmap/ticket/TICKET-0032-complete-task-prompts.md)). It is Detailing, part of working the Task List, not deciding ([An uninterrupted Task List](roadmap/ticket/TICKET-0116-an-uninterrupted-task-list.md)). Detailing is the Task's Preflight, whose Prompt (`prompts/preflight-task.md`) is its one written procedure: it settles the open points by level, with the human or, where the Interaction Mode is without them, on its own, and records them in the Task (`refine`), in one ticket of kind `detail` (the Tasks in `tasks`, a `details` ref to each decision ticket it pins down) and in one `grilling` ticket with `amends`. "Work on T-NNNN" runs that Preflight anyway when a Task is due for one ([Enforcing Preflight and ticket waits in at-task](roadmap/ticket/TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) item 9), so "Detail T-NNNN" is optional: it runs the Preflight ahead of time, in a session and a PR of its own. Act as `agent:meta`; change no code.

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

Work branch off `main` → commits → PR to `main`, which the human merges. The branch rule ([Interaction Modes](roadmap/ticket/TICKET-0183-interaction-modes.md) item 12):

- **A single Task** has its own branch and PR. With "Work on T-NNNN", commit and open the PR when the human has reviewed the Task and asks for it. With "Complete T-NNNN", commit, push and open the PR without asking once the reviewing Agent has approved.
- **A Group keyword** uses one branch, `<key>/group` off the current `main`, for the whole Group: one commit per Task, made by the main session once the Task is `done`, and one PR when `at-task next --group <key>` exits 11, earlier only when the human asks. When the loop stops before that, leave the changes of the unfinished Task uncommitted and tell the human the branch and what is needed.
- With "Complete" or a Group keyword, these rules come before what the Group's description (in every Task's Prompt under "Working in this Group") says about branch, commit, PR and stopping after `finish`.

Create the PR with the `gh` CLI at `C:\Users\tsbo\Apps\gh\bin\gh.exe` (not on `PATH`): push the branch, write the body to a file in the scratchpad, then `& "C:\Users\tsbo\Apps\gh\bin\gh.exe" pr create --base main --title '…' --body-file <file>`. Check first with `gh pr list --head <branch>`, since the user may already have opened one.

## Environment gotchas (Windows)

- Run git through the PowerShell tool. The Bash tool's working-directory handling is unreliable on this machine.
- Run `mvn verify` through the Bash tool, with an absolute POM path: `mvn -q -f C:/Users/tsbo/Projects/agent-tools/pom.xml verify`. From the PowerShell tool, `bash` cannot start `/usr/bin/find` ("Permission denied"), so `SetsAndLoopsCliTest` fails and the build stops at `task`. The Bash tool then reports exit 1 with "claude-…-cwd: No such file or directory"; that message is harmless, the build's own exit code counts.
- Commit changes under `upstream/`, `patches/` or `plugins/core/` through the Bash tool (`git -C C:/Users/tsbo/Projects/agent-tools commit -F <file>`). The pre-commit hook runs `scripts/skills/check.sh`, which needs `find`: from the PowerShell tool it fails as above and blocks the commit. Never skip the hook. In the Bash tool `/tmp` is not writable, so first `export TMPDIR=<scratchpad>/tmp` for the hook and for every script in `scripts/skills/`.
- The `dist/bin` launchers write the arguments into a file from `mktemp`. In the Bash tool the preset `TMPDIR` (`/c/…`) and `/tmp` are not writable; the launchers then take `$TEMP`, `$HOME` or `dist/` on their own, so a `dist/bin/at-*` call needs no `TMPDIR`. Only when none of them is writable does it fail ("cannot create a file for the arguments"): then `export TMPDIR=C:/<scratchpad>/tmp` (Windows form `C:/…`, the directory created first).
- From PowerShell, pass a body file through the `.cmd` launcher: `dist\bin\at-<name>.cmd … --body '@file.json'`. With `bash dist/bin/at-<name> … --body '@file.json'`, bash replaces an unquoted `@file.json` by the file's content before the launcher starts. In the Bash tool both `dist/bin/at-*` and `@file` work as they are.
- Multi-line commit messages: write the message to a file in the scratchpad, then `git commit -F <file>`. PowerShell 5.1 splits multi-line `-m` arguments.
- Double quotes inside arguments to native programs (e.g. a `gh` title) must be escaped as `\"` in PowerShell 5.1, or the argument is split at the spaces.
- If `git add <dir>` fails with "unable to create temporary file", stage the files one by one.
- SSH pushes fail when the user's key isn't loaded ("Permission denied (publickey)"). Report it to the user, who will push.

## Agent skills

### Issue tracker

Maps and tickets live in the Workspace's roadmap store (`roadmap/`), written only through `at-roadmap`. See `docs/agents/issue-tracker.md`.

### Domain docs

Single-context: one `CONTEXT.md` and `docs/adr/` at the repo root. See `docs/agents/domain.md`.
