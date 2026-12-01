---
id: T-01M8RTYDF78Z5S52Z5BRYXTJ0B
handle: T-0064
type: task
title: Confirm fog graduated while working through the Map
status: open
revision: 1
created: 2026-12-01T12:58:15.929080100Z
updated: 2026-12-01T12:58:15.929080100Z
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

[Detailing the test chart's follow-ups](roadmap/ticket/TICKET-0109-detailing-the-test-chart-s-follow-ups.md) item 5 put the confirmation of graduated fog into Tend the map (step 3 of `plugins/core/skills/wayfinder/SKILL.md`: "Graduating fog confirms each new ticket's type, blockers and question with the user before creating it."), but step 5 of working through the map still says "graduate any fog the answer has made specifiable" without it. Add one clause to that step pointing to Tend's rule; do not repeat the rule.

As [Adapted upstream skills](roadmap/ticket/TICKET-0062-adapted-upstream-skills.md) decides: add an entry to `plugins/core/skills/wayfinder/ADAPTATIONS.md` saying why, run `scripts/skills/refresh.sh` to regenerate `patches/wayfinder.patch` (never edit it by hand) and check that `scripts/skills/check.sh` stays green. In the Bash tool `export TMPDIR=<scratchpad>/tmp` first; commit through the Bash tool, since the pre-commit hook runs `check.sh`. Branch `p2b/wayfinder-graduation`.

## History

- 2026-12-01T12:58:15.894527300Z r1 agent:meta — created
