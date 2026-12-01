---
id: TICKET-01M8RTY3EQWYAS6S44TQTE21HD
handle: TICKET-0118
type: ticket
title: Detailing the P2b closing
status: resolved
revision: 3
created: 2026-12-01T12:58:05.679134000Z
updated: 2026-12-01T12:58:43.568926700Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: grilling
gist: T-0063 fixes review findings 3 and 4 (import source relative to the Workspace,
  the review submit hint names `at-review submit`), T-0064 finding 6 (wayfinder work-through
  points to Tend's graduation rule); T-0049 resolves 0060, fixes README's rows, creates
  the finding-5 ticket for P3, gives 0094, 0102, 0103 to P3 and 0105 to P7 (no P8
  exists), fills the Decision lines and writes Status, State line and the Map entry.
resolved: 2026-12-01T12:58:43.563404700Z
---
# Detailing the P2b closing

## Question

Detailing T-0049 "Close P2b" after REVIEW-0061, the approved Review Report of T-0048 ("All as proposed. For finding 8: 0094, 0102, 0103 in P3, 0105 in P8."): which Tasks fix the findings the review leaves to P2b (1, 2, 3, 4, 6, 8, 18) and how; how finding 5 reaches P3 "through a new ticket"; where the deferrals and the open tickets go, given that no P8 exists; the form of the Decision lines, the Status line, the State line of CLAUDE.md and the closing entry on the Map; and what T-0049 can name as outputs, since a Task's outputs reach no Document of the roadmap store.

## Resolution

Decided by the human on 2026-12-01 while detailing T-0049, after REVIEW-0061, the approved Review Report of T-0048 ("All as proposed. For finding 8: 0094, 0102, 0103 in P3, 0105 in P8."). Follows [Reviewing a phase](TICKET-0070-reviewing-a-phase.md) item 7 and [Closing P2](TICKET-0073-closing-p2.md) without changing them. Details T-0063, T-0064 and T-0049, which name this ticket as their input `this`. No new term, no ADR; the phase file stays untouched, T-0049's Status line names the fixes.

1. **Outcomes as proposed**: fixed in P2b: findings 1, 2, 3, 4, 6, 8 and 18; deferred to P3: 5 (through a new ticket), 7 (the lint message naming `reindex` and the line in the tracker doc and `architecture/CLAUDE.md`; the local state is accepted), 9 and 12; accepted: 10, 11, 13–17 and 19–23.
2. **Who fixes what**: two new Tasks in Group `p2b`, after T-0048 and before T-0049, detailed by this ticket:
   - T-0063, "Fix the import source path and the review submit hint" (`coder`), findings 3 and 4 (item 3);
   - T-0064, "Confirm fog graduated while working through the Map" (`author`, `no-code`), finding 6 (item 4).
   T-0049 fixes findings 1, 2, 18 and 8 itself and depends on T-0048, T-0063 and T-0064.
3. **T-0063** (branch `p2b/review-fixes`): `at-wayfinder import` writes the source in the History line "imported from …" (of the Map and of each ticket, `ImportChart`) relative to the Workspace when the file lies in it, else absolute; a test in wayfinder's `ImportCliTest` runs the import with `--workspace` from outside the Workspace and checks both cases. The hard line break in `import --help` (`tools/wayfinder/src/main/resources/openapi.yaml`, "…NNN-slug.md" / "with id …") goes. The hint of `at-task review submit` on a draft report (`Transitions.java`) becomes "submit it first: at-review submit R --revision n", with a test in `TaskCliTest`; in `at-review create --help` (`tools/doc/src/main/resources/openapi.yaml`) "(as given)" becomes "pinned at the revision it read".
4. **T-0064** (branch `p2b/wayfinder-graduation`): step 5 of working through the map in wayfinder's `SKILL.md` gets one clause pointing to Tend's rule: graduating fog confirms each new ticket's type, blockers and question with the user. An entry in wayfinder's `ADAPTATIONS.md`, `scripts/skills/refresh.sh` regenerates `patches/wayfinder.patch`, `scripts/skills/check.sh` stays green.
5. **Finding 5's ticket**: T-0049 creates an open, unclaimed `grilling` ticket on MAP-0001, "Releasing an expired Lease over a hand edit", without blockers. Its question: `Claims.releaseExpired()` calls `releaseNow` without `refuseToolFieldEdits`, so `frontier`, `next`, `claim` and `recover` release an expired Lease over a hand edit of Tool fields, the gap [Detailing the written-record fix](TICKET-0110-detailing-the-written-record-fix.md) item 4 closed for `log` and `release`; should the automatic release refuse such a ticket, skip it or report it?
6. **The later phases**: `phase-3-analysis-and-authoring.md` gets a paragraph "**Deferred from the P2b review**" naming findings 5, 7, 9 and 12, each with what P3 does, in the style of P2b's "Deferred from the P2 review"; under its "To add detail" a linked point each for [A Group for open points](TICKET-0094-a-group-for-open-points.md), [Sources after create](TICKET-0102-sources-after-create.md), [A skill for Agents using the Tools](TICKET-0103-a-skill-for-agents-using-the-tools.md) and the ticket of item 5. [Contexts in the doc store](TICKET-0105-contexts-in-the-doc-store.md) goes under "To add detail" of `phase-7-analysis-at-scale.md`: the review said P8, which does not exist; P7 is the first phase likely to meet a Workspace with several contexts.
7. **Finding 1**: T-0049, as `agent:meta`, claims and resolves [A tracker doc for the wayfinder skill](TICKET-0060-a-tracker-doc-for-the-wayfinder-skill.md) with a Resolution naming T-0045, which delivered `issue-tracker-agent-tools.md`, and a gist.
8. **Findings 2 and 18**: T-0049 brings README's Tools table in line with `--help`: the `roadmap` row lists every command of `at-roadmap`, the `at-template` row names `render`, `which` and `lint`.
9. **The review file's Decision lines**, as 073 item 2: e.g. `Decision: fix in P2b, done in T-0063 ([Detailing the P2b closing](…)).`, `Decision: defer to P3 (its phase file).`, `Decision: accept.`; finding 7: accept the local state, the lint message and the doc line deferred to P3; finding 8: fix in P2b, in T-0049, 0094, 0102 and 0103 to P3, 0105 to P7 (the review said P8; there is none).
10. **The Status line** under P2b's goal, in the style of P2's: `**Status**: done. Reviewed by the human on 2026-12-01 ([P2b review](reviews/phase-2b-review.md)), all outcomes as proposed.`, then the fixed findings by number with links to this ticket, the deferrals to P3, and the accepted choices, each as a short phrase with its finding number.
11. **`CLAUDE.md`**: the State line names **P0**, **P1** (P1a, P1b), **P2** and **P2b** as done and reviewed; "one Group per phase (`p2` …)" stays. Nothing else changes; the line on `reindex` after a branch switch is finding 7's and goes to P3.
12. **The Map**: T-0049 logs the closing on MAP-0001 with `at-roadmap log`, in the style of P2's entry: `**2026-12-xx** P2b is closed: done and reviewed ([P2b review](…)); …`, naming where 0094, 0102, 0103, 0105 and the ticket of item 5 went and that 0060 is resolved.
13. **Checks, no code**: T-0049 runs `at-roadmap lint` first and `at-roadmap reindex` if it reports the written-record error (only the gitignored index changes); at the end `at-doc lint` and `at-roadmap lint` are clean and every relative link it wrote resolves. Branch `p2b/close-p2b`, one commit.
14. **Outputs of T-0049**, each by `path`: the P2b, P3 and P7 phase files, the review file, `CLAUDE.md` and `architecture/README.md`. MAP-0001, TICKET-0060 and the new ticket are named in the description only: a Task's outputs reach no Document of the roadmap store.

## History

- 2026-12-01T12:58:05.620348300Z r1 agent:meta — created
- 2026-12-01T12:58:42.143220400Z r2 agent:meta [open → claimed] — claimed
- 2026-12-01T12:58:43.568926700Z r3 agent:meta [claimed → resolved] — resolved
