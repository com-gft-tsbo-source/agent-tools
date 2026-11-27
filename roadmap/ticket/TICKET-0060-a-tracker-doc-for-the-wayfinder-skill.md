---
id: TICKET-01M8EGSPYFT9J2BDBPT2S64PNG
handle: TICKET-0060
type: ticket
title: A tracker doc for the wayfinder skill
status: open
revision: 1
created: 2026-11-27T12:48:31.695019700Z
updated: 2026-11-27T12:48:31.695019700Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYFX2SFR0KW57AH75GE
    rel: depends-on
    handle: TICKET-0059
  - id: TICKET-01M8EGSPYF70MR71NS0GKYFP4Q
    rel: depends-on
    handle: TICKET-0062
kind: errand
driver: human
---
# A tracker doc for the wayfinder skill

## Question

The wayfinder skill finds its tracker through the "Wayfinding operations" section of a tracker doc (`setup-matt-pocock-skills/issue-tracker-*.md`). Write `issue-tracker-agent-tools.md` so the unchanged skill runs on `at-roadmap` in Claude Code before prompt-runner exists ([The Build Roadmap as Documents](TICKET-0047-the-build-roadmap-as-documents.md), item 16). Per [Adapted upstream skills](TICKET-0062-adapted-upstream-skills.md) it is part of the adapted `setup-matt-pocock-skills` in `plugins/core/skills/`, replacing the GitHub, GitLab and local tracker docs, and setup writes it into `docs/agents/issue-tracker.md`.

Map each operation onto `at-roadmap`: Map (`create`/`show`/`update`), Child ticket (`ticket create`, the label `wayfinder:<type>` to the ticket type, `task` to `errand`), Blocking (`ticket update --blocked-by`, second pass), Frontier (`frontier`), Claim (`claim --run`), Resolve (`resolve` with Resolution and `gist`; "append to Decisions so far" becomes "generated, skip"), Out of scope (`rule-out`).

Done when one wayfinder session charts a small test Roadmap and works one ticket of each type through it; record what in the skill's vocabulary did not fit. (Per [Detailing P2b](TICKET-0076-detailing-p2b.md) items 8 and 14: done in P2b by building the tracker doc in one Task and running the session in a scratch Workspace in the next, its report in `architecture/roadmap/reviews/`. Per [Detailing the wayfinder test chart](TICKET-0108-detailing-the-wayfinder-test-chart.md): "one wayfinder session" is one sitting of several Claude Code sessions, one per ticket.)

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/060-a-tracker-doc-for-the-wayfinder-skill.md
- 2026-11-27T12:48:31.616106300Z r1 agent:author — imported
