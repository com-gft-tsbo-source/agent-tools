---
id: T-01M8EA6ZPX19VRQR6NM2EFRGTH
handle: T-0062
type: task
title: Fix the skills' wording from the test chart
status: open
revision: 1
created: 2026-11-27T10:53:26.637960100Z
updated: 2026-11-27T10:53:26.637960100Z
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
    glob: architecture/roadmap/tickets/109-detailing-the-test-chart-follow-ups.md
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
Make the wording fixes of the [P2b test chart](architecture/roadmap/reviews/p2b-test-chart.md) (input `report`, "Did not fit" quotes each sentence) as [Detailing the test chart's follow-ups](architecture/roadmap/tickets/109-detailing-the-test-chart-follow-ups.md) items 3, 4 and 7 to 10 decide (input `this`). Build on wayfinder as T-0061 left it (its three ways to be called); do not reopen them. Each fix is a sentence or two; keep the patches small, change only what a finding names.

**Wayfinder** (`plugins/core/skills/wayfinder/SKILL.md`):

- Charting step 3: out-of-scope answers of steps 1 and 2 become Out of scope lines (`update --out-of-scope`), not only History (finding 4).
- Research tickets: the subagent's prompt sets `AGENT_TOOLS_COMMON_AUTHOR=agent:researcher` for every call, `at-roadmap` included, and the subagent does not log, as 107 items 11 and 12 decide (finding 5).
- Handing over to grilling: pass the author too, the session's or `agent:wayfinder` (109 item 3, finding 7).
- Ticket Types, Task: a `task`'s files go into the Workspace, or into a scratch directory on the human's word, as prototype rule 6 says for prototypes (finding 11).
- Resolutions link assets relative to the ticket's own file (109 item 7, finding 8).
- The closing message names `at-doc approve <NOTE> --revision n` for each Note awaiting approval (109 item 4, finding 16).

**Grilling** (`plugins/core/skills/grilling/SKILL.md`): "Starting a session" lists the author among what the caller may pass, and Recording uses it before the session's and `agent:griller` (finding 7). Facts come from the Workspace through a sub-agent with a fresh context; anything outside the Workspace (other projects, the user's home, installed toolchains) only with the user's consent (finding 14).

**Research** (`plugins/core/skills/research/SKILL.md`): when the skill runs as the research agent itself (a wayfinder subagent), it skips "Spin up a background agent" and does the research directly (finding 6).

**Prototype** (`plugins/core/skills/prototype/SKILL.md`), rule 6: link the prototype relative to the ticket's file, not the Workspace root (finding 8).

**Setup** (`plugins/core/skills/setup-matt-pocock-skills/SKILL.md`): step 3's drafts (the `## Agent skills` block, `docs/agents/issue-tracker.md`, `docs/agents/domain.md`) are shown before writing and step 2's "one section, one answer, then the next" is binding; the closing message names only the skills of `agent-tools-core` (finding 15).

**Tracker doc** (`plugins/core/skills/setup-matt-pocock-skills/issue-tracker-agent-tools.md`):

- "Refer by name": the link is relative to the file the text is written into; the example from a ticket to a ticket becomes `[Which store holds the cache](TICKET-0007-which-store-holds-the-cache.md)` (finding 8).
- "Update a ticket" names `--blocked-by` and says it replaces the whole set (finding 9).
- Conventions: `--body` files by a path relative to the Workspace (finding 18); Maps and tickets read through `show` and `ticket show`, not by reading the file (finding 19).

**README** (`architecture/README.md`, the `plugins/` lines or right below them): how `agent-tools-core` is installed: `/plugin` → Add Marketplace with this repository's directory (user-wide), then install `agent-tools-core` "just for this folder" (local scope, `.claude/settings.local.json`); no `extraKnownMarketplaces` (109 item 9, finding 1).

Add an entry to each touched skill's `ADAPTATIONS.md` naming the finding, regenerate the patches with `scripts/skills/refresh.sh` and run `scripts/skills/check.sh`, through the Bash tool with `TMPDIR` set to the scratchpad (CLAUDE.md, Environment gotchas); never edit `upstream/` or `patches/` by hand. Commit through the Bash tool so the pre-commit hook runs. No test chart (109 item 12). The finish summary lists each finding with the sentence that now covers it.

## History

- 2026-11-27T10:53:26.620144800Z r1 agent:meta — created
