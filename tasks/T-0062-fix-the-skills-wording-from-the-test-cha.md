---
id: T-01M8EA6ZPX19VRQR6NM2EFRGTH
handle: T-0062
type: task
title: Fix the skills' wording from the test chart
status: done
revision: 4
created: 2026-11-27T10:53:26.637960100Z
updated: 2026-11-27T12:22:12.122769500Z
author: agent:meta
refs:
  - id: T-01M8EA6761NVQAG94S4S09Y06P
    rel: depends-on
    handle: T-0061
group: p2b
role: author
template: work-on-task
labels:
  - no-code
inputs:
  - name: this
    glob: architecture/roadmap/tickets/112-detailing-the-skills-wording-fixes.md
  - name: followups
    glob: architecture/roadmap/tickets/109-detailing-the-test-chart-follow-ups.md
  - name: invocation
    glob: architecture/roadmap/tickets/111-detailing-the-wayfinder-invocation.md
  - name: report
    glob: architecture/roadmap/reviews/p2b-test-chart.md
  - name: adaptation
    glob: architecture/roadmap/tickets/107-detailing-the-setup-wayfinder-and-prototype-adaptation.md
  - name: grilling-adaptation
    glob: architecture/roadmap/tickets/106-detailing-the-grilling-adaptation.md
  - name: research-note
    glob: architecture/roadmap/tickets/101-detailing-the-research-note.md
  - name: skills-rule
    glob: architecture/roadmap/tickets/062-adapted-upstream-skills.md
  - name: adaptations
    glob: plugins/core/skills/*/ADAPTATIONS.md
  - name: upstream
    glob: upstream/matt-pocock-skills/skills/*/*/SKILL.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
outputs:
  - path: plugins/core/skills/wayfinder/SKILL.md
  - path: plugins/core/skills/grilling/SKILL.md
  - path: plugins/core/skills/research/SKILL.md
  - path: plugins/core/skills/prototype/SKILL.md
  - path: plugins/core/skills/setup-matt-pocock-skills/SKILL.md
  - path: plugins/core/skills/setup-matt-pocock-skills/issue-tracker-agent-tools.md
  - path: architecture/README.md
rework: 0
attempts: 0
blockers: []
---
Make the wording fixes of the [P2b test chart](architecture/roadmap/reviews/p2b-test-chart.md) (input `report`; its "Did not fit" quotes each sentence) as [Detailing the test chart's follow-ups](architecture/roadmap/tickets/109-detailing-the-test-chart-follow-ups.md) items 3, 4 and 7 to 10 decide (input `followups`). [Detailing the skills' wording fixes](architecture/roadmap/tickets/112-detailing-the-skills-wording-fixes.md) (input `this`) says where each fix goes, and it wins where the two differ. Build on wayfinder as T-0061 left it, with its three ways to be called ([Detailing the wayfinder invocation](architecture/roadmap/tickets/111-detailing-the-wayfinder-invocation.md), input `invocation`); do not reopen them. Each fix is a sentence or two. Keep the patches small and change only what a finding names. Read upstream's `SKILL.md` of each touched skill (input `upstream`) to know which sentences are upstream's; never edit it.

**Wayfinder** (`plugins/core/skills/wayfinder/SKILL.md`):

- Charting step 3: out-of-scope answers of steps 1 and 2 become Out of scope lines (`update --out-of-scope`), not only History (finding 4). These are decisions, not parked points; "Parked points" stays as it is.
- "In an agent-tools Workspace" (`agent:wayfinder` unless the session set an author) gets an exception: research subagents act as `agent:researcher` (112 item 3, finding 5).
- Research tickets: say what wayfinder writes into the research subagent's prompt: the ticket's Handle, that it is the research agent, `AGENT_TOOLS_COMMON_AUTHOR=agent:researcher` for every call, `at-roadmap` included, and no `log` (107 items 11 and 12, 112 item 3, finding 5).
- Handing over to grilling: a fourth bullet passes the author, the session's or `agent:wayfinder` (109 item 3, finding 7).
- Upstream's "Assets created while resolving a ticket are linked from the issue" gains one clause: by a path relative to the ticket's file (112 item 5, finding 8).
- The adapted "Logging and prototypes" sentence ("A prototype stays in the Workspace or a scratch directory, never on a branch") covers a task's files too: in the Workspace, or in a scratch directory on the human's word, asked before building, never on a branch. Upstream's Ticket Types stays unchanged (112 item 6, finding 11).
- Research tickets, closing message: in the message that ends the session, name each submitted Note with `at-doc approve <NOTE> --revision n`, and the research tickets whose subagent has not finished yet. Charting's "Stop" step stops with that closing message (109 item 4, 112 item 7, finding 16).

**Grilling** (`plugins/core/skills/grilling/SKILL.md`):

- "Starting a session" lists the author among what the caller passes, and Recording uses it before the session's `AGENT_TOOLS_COMMON_AUTHOR` and `agent:griller` (109 item 3, finding 7).
- Upstream's "a fact from the environment (filesystem, tools, etc.)" becomes a fact from the Workspace, found by a sub-agent with a fresh context window. Anything outside the Workspace (other projects, the user's home, installed toolchains) only with the user's consent (112 item 8, finding 14).

**Research** (`plugins/core/skills/research/SKILL.md`):

- The opening sentence ("Spin up a background agent …") gets a condition: when the prompt says it is the research agent (wayfinder's subagent), skip the background agent and research directly (112 item 4, finding 6).
- `agent:researcher` is set for every call, not only every `at-doc` call (112 item 3).

**Prototype** (`plugins/core/skills/prototype/SKILL.md`), rule 6: link the prototype by its path relative to the ticket's file, not the Workspace root (finding 8).

**Setup** (`plugins/core/skills/setup-matt-pocock-skills/SKILL.md`), finding 15 and 112 item 9:

- Step 2: never two sections in one message.
- Step 3: write nothing before the user has seen and accepted the draft (the `## Agent skills` block, `docs/agents/issue-tracker.md`, `docs/agents/domain.md`).
- Step 5: name which skills of `agent-tools-core` (`/agent-tools-core:<name>`) read these files, and no other skill. Give no list of names.

**Tracker doc** (`plugins/core/skills/setup-matt-pocock-skills/issue-tracker-agent-tools.md`):

- "Refer by name": the link is the ticket's `path` made relative to the file the text is written into. The example from a ticket to a ticket becomes `[Which store holds the cache](TICKET-0007-which-store-holds-the-cache.md)` (finding 8).
- Blocking and "Update a ticket" both name `--blocked-by` and say that it replaces the whole set (finding 9, 112 item 10).
- Conventions: `--body` files by a path relative to the Workspace (finding 18); Maps and tickets are read through `show` and `ticket show`, not by reading the file (finding 19).

**README** (`architecture/README.md`): a short paragraph "Installing `agent-tools-core`" right after the repository tree's code block. First `/plugin` → Add Marketplace with this repository's directory (user-wide), then install `agent-tools-core` "just for this folder" (local scope, `.claude/settings.local.json`). Do not name `extraKnownMarketplaces` (109 item 9, 112 item 11, finding 1).

**ADAPTATIONS.md** (input `adaptations`): add a new entry to each touched skill's `ADAPTATIONS.md` naming its finding, and the earlier entry it replaces where one contradicts it: prototype's Workspace-root link, grilling's and wayfinder's author, research's `at-doc`-only author. Leave old entries unchanged (112 item 12).

Regenerate the patches with `scripts/skills/refresh.sh` and run `scripts/skills/check.sh`, through the Bash tool with `TMPDIR` set to the scratchpad (CLAUDE.md, Environment gotchas). Never edit `upstream/` or `patches/` by hand. No test chart (109 item 12).

The finish summary lists each finding with the sentence that now covers it, and names each upstream sentence that changed. After finish, stop. Commit through the Bash tool, so the pre-commit hook runs, only when the human has reviewed the Task and asks for it (112 item 1).

## History

- 2026-11-27T10:53:26.620144800Z r1 agent:meta — created
- 2026-11-27T12:17:07.244774000Z r2 agent:meta — updated description, inputs
- 2026-11-27T12:19:00.420216500Z r3 agent:author [open → in-progress] — started
- 2026-11-27T12:22:00.285028400Z agent:author — Wayfinder: charting step 3 Out of scope lines, research subagent prompt (agent:researcher, no log, research agent), author handed to grilling, link base in the asset sentence, task files beside prototypes, closing message with at-doc approve.
- 2026-11-27T12:22:02.644381500Z agent:author — Grilling: caller's author first, facts from the Workspace only, outside with consent. Research: skips the background agent as the research agent, agent:researcher for every call. Prototype rule 6: relative to the ticket's file.
- 2026-11-27T12:22:05.419780300Z agent:author — Setup steps 2, 3 and 5 binding / agent-tools-core only; tracker doc: Refer by name relative to the file, --blocked-by replaces the set (open or claimed, per --help), --body path relative to the Workspace, read via show. README install paragraph after the tree.
- 2026-11-27T12:22:08.002961400Z agent:author — ADAPTATIONS.md entries added to five skills; refresh.sh regenerated five patches; check.sh: 6 skills consistent with upstream v1.3.2.
- 2026-11-27T12:22:12.122769500Z r4 agent:author [in-progress → done] — finished: Fixed the wording of findings 1, 4-9, 11, 14-16, 18 and 19: wayfinder (4: charting step 3 Out of scope lines; 5: research subagent prompt and agent:researcher exception; 7: author bullet in Handing over; 8: asset sentence relative to the ticket's file; 11: task files in Logging and prototypes; 16: closing message with at-doc approve, charting step 6), grilling (7: caller's author in Starting a session and Recording; 14: facts from the Workspace, outside with consent), research (6: skips the background agent as the research agent; 5: agent:researcher for every call), prototype rule 6 (8), setup steps 2, 3 and 5 (15), tracker doc (8: Refer by name; 9: --blocked-by in Blocking and Update a ticket; 18: --body path; 19: read via show), README install paragraph (1). Upstream sentences changed: wayfinder asset sentence and step 6, grilling's fact sentence, setup steps 2, 3 and 5, research's opening paragraph (one sentence added). Reviewers: the regenerated patches/*.patch and the new ADAPTATIONS.md entries; Update a ticket says --blocked-by works while open or claimed, as at-roadmap ticket update --help states.
