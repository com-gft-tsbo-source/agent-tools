---
id: TICKET-01M8EGSPYFT9J2BDBPT2S64PNG
handle: TICKET-0060
type: ticket
title: A tracker doc for the wayfinder skill
status: resolved
revision: 3
created: 2026-11-27T12:48:31.695019700Z
updated: 2026-12-01T14:03:18.359096300Z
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
gist: 'Done in P2b: T-0045 wrote the tracker doc `issue-tracker-agent-tools.md` mapping
  wayfinder onto `at-roadmap`, T-0046 test-charted it.'
resolved: 2026-12-01T14:03:18.348468800Z
---
# A tracker doc for the wayfinder skill

## Question

The wayfinder skill finds its tracker through the "Wayfinding operations" section of a tracker doc (`setup-matt-pocock-skills/issue-tracker-*.md`). Write `issue-tracker-agent-tools.md` so the unchanged skill runs on `at-roadmap` in Claude Code before prompt-runner exists ([The Build Roadmap as Documents](TICKET-0047-the-build-roadmap-as-documents.md), item 16). Per [Adapted upstream skills](TICKET-0062-adapted-upstream-skills.md) it is part of the adapted `setup-matt-pocock-skills` in `plugins/core/skills/`, replacing the GitHub, GitLab and local tracker docs, and setup writes it into `docs/agents/issue-tracker.md`.

Map each operation onto `at-roadmap`: Map (`create`/`show`/`update`), Child ticket (`ticket create`, the label `wayfinder:<type>` to the ticket type, `task` to `errand`), Blocking (`ticket update --blocked-by`, second pass), Frontier (`frontier`), Claim (`claim --run`), Resolve (`resolve` with Resolution and `gist`; "append to Decisions so far" becomes "generated, skip"), Out of scope (`rule-out`).

Done when one wayfinder session charts a small test Roadmap and works one ticket of each type through it; record what in the skill's vocabulary did not fit. (Per [Detailing P2b](TICKET-0076-detailing-p2b.md) items 8 and 14: done in P2b by building the tracker doc in one Task and running the session in a scratch Workspace in the next, its report in `architecture/roadmap/reviews/`. Per [Detailing the wayfinder test chart](TICKET-0108-detailing-the-wayfinder-test-chart.md): "one wayfinder session" is one sitting of several Claude Code sessions, one per ticket.)

## Resolution

Done in P2b, as [Detailing P2b](TICKET-0076-detailing-p2b.md) items 8 and 14 decide. T-0045 delivered the tracker doc `plugins/core/skills/setup-matt-pocock-skills/issue-tracker-agent-tools.md` in the adapted `setup-matt-pocock-skills`, mapping each wayfinding operation onto `at-roadmap`; setup writes it into `docs/agents/issue-tracker.md`. T-0046 ran the test chart, one sitting that charted a small Roadmap and worked one ticket of each type, its report in [P2b test chart](../../architecture/roadmap/reviews/p2b-test-chart.md); its follow-ups were fixed per [Detailing the test chart's follow-ups](TICKET-0109-detailing-the-test-chart-s-follow-ups.md). Resolved by T-0049 when closing P2b ([P2b review](../../architecture/roadmap/reviews/phase-2b-review.md), finding 1; [Detailing the P2b closing](TICKET-0118-detailing-the-p2b-closing.md) item 7).

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/060-a-tracker-doc-for-the-wayfinder-skill.md
- 2026-11-27T12:48:31.616106300Z r1 agent:author — imported
- 2026-12-01T14:03:17.253143200Z r2 agent:meta [open → claimed] — claimed
- 2026-12-01T14:03:18.353626500Z r3 agent:meta [claimed → resolved] — resolved
