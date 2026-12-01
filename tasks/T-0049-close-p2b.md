---
id: T-01M841Q68NHPP56HE967TG72HB
handle: T-0049
type: task
title: Close P2b
status: open
revision: 3
created: 2026-11-23T11:12:36.133850100Z
updated: 2026-12-01T12:58:26.236154700Z
author: agent:meta
refs:
  - id: T-01M841Q4AASJHCHGG6QWCC6QE9
    rel: depends-on
    handle: T-0048
  - id: T-01M8RTY9YZF3PPXXGBG8NGQTQ3
    rel: depends-on
    handle: T-0063
  - id: T-01M8RTYDF78Z5S52Z5BRYXTJ0B
    rel: depends-on
    handle: T-0064
group: p2b
role: meta
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: this
    glob: roadmap/ticket/TICKET-0118-*.md
  - name: method
    glob: roadmap/ticket/TICKET-0070-*.md
  - name: example
    glob: roadmap/ticket/TICKET-0073-*.md
  - name: review
    glob: architecture/roadmap/reviews/phase-2b-review.md
  - name: verdict
    id: REVIEW-0061
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
outputs:
  - path: architecture/roadmap/phase-2b-roadmap.md
  - path: architecture/roadmap/reviews/phase-2b-review.md
  - path: architecture/roadmap/phase-3-analysis-and-authoring.md
  - path: architecture/roadmap/phase-7-analysis-at-scale.md
  - path: CLAUDE.md
  - path: architecture/README.md
rework: 0
attempts: 0
blockers: []
---
Close P2b after the human's decision on the [P2b review](architecture/roadmap/reviews/phase-2b-review.md) (REVIEW-0061: "All as proposed. For finding 8: 0094, 0102, 0103 in P3, 0105 in P8."), as [Detailing the P2b closing](roadmap/ticket/TICKET-0118-detailing-the-p2b-closing.md) decides (input `this`), following [Reviewing a phase](roadmap/ticket/TICKET-0070-reviewing-a-phase.md) item 7 and [Closing P2](roadmap/ticket/TICKET-0073-closing-p2.md) (input `example`). T-0063 fixed findings 3 and 4, T-0064 finding 6. Act as `agent:meta` for every `at-roadmap` call.

1. **Index**: run `at-roadmap lint` first; if it reports the written-record error ("hand edit of Tool fields …"), run `at-roadmap reindex`, which changes only the gitignored index.
2. **Finding 1**: claim [A tracker doc for the wayfinder skill](roadmap/ticket/TICKET-0060-a-tracker-doc-for-the-wayfinder-skill.md) and resolve it with a Resolution naming T-0045, which delivered `plugins/core/skills/setup-matt-pocock-skills/issue-tracker-agent-tools.md`, and a gist.
3. **Findings 2 and 18**: in the Tools table of `architecture/README.md` the `roadmap` row lists every command `at-roadmap --help` shows, the `at-template` row names `render`, `which` and `lint`.
4. **Finding 5**: create an open `grilling` ticket on MAP-0001, "Releasing an expired Lease over a hand edit", without blockers and without claiming it, with the question of `this` item 5.
5. **Finding 8 and the deferrals**: in `architecture/roadmap/phase-3-analysis-and-authoring.md` add a paragraph "**Deferred from the P2b review**" ([P2b review](reviews/phase-2b-review.md), findings 5, 7, 9, 12), each with what P3 does, in the style of P2b's "Deferred from the P2 review"; under its "To add detail" a point with a link each for [A Group for open points](roadmap/ticket/TICKET-0094-a-group-for-open-points.md), [Sources after create](roadmap/ticket/TICKET-0102-sources-after-create.md), [A skill for Agents using the Tools](roadmap/ticket/TICKET-0103-a-skill-for-agents-using-the-tools.md) and the ticket of step 4. Under "To add detail" of `architecture/roadmap/phase-7-analysis-at-scale.md` a point for [Contexts in the doc store](roadmap/ticket/TICKET-0105-contexts-in-the-doc-store.md) (the review said P8, which does not exist).
6. **Decision lines**: fill each "Decision:" line of the review file as `this` item 9 says.
7. **Status line**: under the goal of `architecture/roadmap/phase-2b-roadmap.md`, as `this` item 10 says, in the style of the Status line of `phase-2-specs-and-documents.md`.
8. **`CLAUDE.md`**: the State line names **P0**, **P1** (P1a, P1b), **P2** and **P2b** as done and reviewed; nothing else changes.
9. **The Map**: log the closing on MAP-0001 with `at-roadmap log`, in the style of the P2 entry in its History: "**<date>** P2b is closed: done and reviewed ([P2b review](../../architecture/roadmap/reviews/phase-2b-review.md)); …", naming where 0094, 0102, 0103, 0105 and the ticket of step 4 went and that 0060 is resolved.
10. **Checks**: no code is built; check that every relative link you wrote resolves and that `at-doc lint` and `at-roadmap lint` on the repo Workspace are clean. Branch `p2b/close-p2b`, one commit.

MAP-0001, TICKET-0060 and the ticket of step 4 are not among the outputs: a Task's outputs reach no Document of the roadmap store.

## History

- 2026-11-23T11:12:36.114290700Z agent:meta — created
- 2026-11-27T13:18:39.266466900Z r2 agent:author — updated description, inputs
- 2026-12-01T12:58:26.236154700Z r3 agent:meta — updated depends-on, description, inputs, outputs
