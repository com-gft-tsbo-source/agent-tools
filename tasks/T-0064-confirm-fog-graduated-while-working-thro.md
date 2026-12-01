---
id: T-01M8RTYDF78Z5S52Z5BRYXTJ0B
handle: T-0064
type: task
title: Confirm fog graduated while working through the Map
status: done
revision: 4
created: 2026-12-01T12:58:15.929080100Z
updated: 2026-12-01T13:55:04.072396600Z
author: agent:meta
refs:
  - id: T-01M841Q4AASJHCHGG6QWCC6QE9
    rel: depends-on
    handle: T-0048
group: p2b
role: author
template: work-on-task
labels:
  - no-code
inputs:
  - name: this
    glob: roadmap/ticket/TICKET-0118-*.md
  - name: review
    glob: architecture/roadmap/reviews/phase-2b-review.md
  - name: followups
    glob: roadmap/ticket/TICKET-0109-*.md
  - name: invocation
    glob: roadmap/ticket/TICKET-0111-*.md
  - name: skills-rule
    glob: roadmap/ticket/TICKET-0062-*.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
outputs:
  - path: plugins/core/skills/wayfinder/SKILL.md
  - path: plugins/core/skills/wayfinder/ADAPTATIONS.md
  - path: patches/wayfinder.patch
rework: 0
attempts: 0
blockers: []
---
Fix finding 6 of the [P2b review](architecture/roadmap/reviews/phase-2b-review.md), as [Detailing the P2b closing](roadmap/ticket/TICKET-0118-detailing-the-p2b-closing.md) item 4 decides (input `this`).

[Detailing the test chart's follow-ups](roadmap/ticket/TICKET-0109-detailing-the-test-chart-s-follow-ups.md) item 5 put the confirmation of graduated fog into Tend the map (step 3 of `plugins/core/skills/wayfinder/SKILL.md`: "Graduating fog confirms each new ticket's type, blockers and question with the user before creating it."), but step 5 of working through the map still says "graduate any fog the answer has made specifiable" without it. Add one clause to that step pointing to Tend's rule; do not repeat the rule. The step then reads (the new clause in bold, the rest unchanged):

> 5. Add newly-surfaced tickets (create-then-wire); graduate any fog the answer has made specifiable, **confirming each new ticket with the user as [Tend the map](#tend-the-map) step 3 says**, clearing each graduated patch from **Not yet specified** so it lives only as its new ticket. If the answer reveals …

Scope, as settled with the human while detailing:

- **Confirmation only.** The review's finding also mentions logging on the Map; add no logging rule. In a work-through session grilling logs on the ticket, and each new ticket records its own creation.
- **Graduation only.** The clause covers graduated fog, not the "newly-surfaced tickets" at the start of the step; Tend's rule covers only graduation, and TICKET-0118 decides no more.
- Change nothing else in `SKILL.md`; the anchor `#tend-the-map` is the heading "Tend the map".

As [Adapted upstream skills](roadmap/ticket/TICKET-0062-adapted-upstream-skills.md) decides: add a new section at the end of `plugins/core/skills/wayfinder/ADAPTATIONS.md`, "## Fixes from the P2b review (ticket 118 item 4)", with one bullet in the style of the sections above it: **Work-through step 5** confirms graduated fog by pointing to Tend's rule. Why: fog graduated in a work-through session went unconfirmed; ticket 109 item 5 covered only Tend (review finding 6). Run `scripts/skills/refresh.sh` to regenerate `patches/wayfinder.patch` (never edit it by hand) and check that `scripts/skills/check.sh` stays green. In the Bash tool `export TMPDIR=<scratchpad>/tmp` first; commit through the Bash tool, since the pre-commit hook runs `check.sh`. Branch `p2b/wayfinder-graduation`.

## History

- 2026-12-01T12:58:15.894527300Z r1 agent:meta — created
- 2026-12-01T13:52:44.251206400Z r2 agent:meta — updated description
- 2026-12-01T13:54:07.772231000Z r3 agent:author [open → in-progress] — started
- 2026-12-01T13:54:55.817366700Z agent:author — Added the Tend pointer to work-through step 5 and the ADAPTATIONS.md section (ticket 118 item 4); refresh.sh regenerated patches/wayfinder.patch only; check.sh green (6 skills consistent with upstream v1.3.2).
- 2026-12-01T13:55:04.070891800Z r4 agent:author [in-progress → done] — finished: Work-through step 5 of wayfinder's SKILL.md now points to Tend's graduation rule, with an ADAPTATIONS.md section and the regenerated patch; reviewers may look at the hunk reshuffle in patches/wayfinder.patch, since step 5 was upstream's line before.
