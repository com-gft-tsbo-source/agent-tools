---
id: 060
title: A tracker doc for the wayfinder skill
labels: [wayfinder:task]
status: open
blocked_by: [59, 62]
---

## Question

The wayfinder skill finds its tracker through the "Wayfinding operations" section of a tracker doc (`setup-matt-pocock-skills/issue-tracker-*.md`). Write `issue-tracker-agent-tools.md` so the unchanged skill runs on `at-roadmap` in Claude Code before prompt-runner exists ([The Build Roadmap as Documents](047-the-build-roadmap-as-documents.md), item 16). Per [Adapted upstream skills](062-adapted-upstream-skills.md) it is part of the adapted `setup-matt-pocock-skills` in `plugins/core/skills/`, replacing the GitHub, GitLab and local tracker docs, and setup writes it into `docs/agents/issue-tracker.md`.

Map each operation onto `at-roadmap`: Map (`create`/`show`/`update`), Child ticket (`ticket create`, the label `wayfinder:<type>` to the ticket type, `task` to `errand`), Blocking (`ticket update --blocked-by`, second pass), Frontier (`frontier`), Claim (`claim --run`), Resolve (`resolve` with Resolution and `gist`; "append to Decisions so far" becomes "generated, skip"), Out of scope (`rule-out`).

Done when one wayfinder session charts a small test Roadmap and works one ticket of each type through it; record what in the skill's vocabulary did not fit. (Per [Detailing P2b](076-detailing-p2b.md) items 8 and 14: done in P2b by building the tracker doc in one Task and running the session in a scratch Workspace in the next, its report in `architecture/roadmap/reviews/`. Per [Detailing the wayfinder test chart](108-detailing-the-wayfinder-test-chart.md): "one wayfinder session" is one sitting of several Claude Code sessions, one per ticket.)
