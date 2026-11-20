---
id: 073
title: Closing P2
labels: [wayfinder:grilling]
status: closed
assignee: Thomas Brunko
blocked_by: [70, 71, 72]
---

## Question

Detailing T-0029: [Reviewing a phase](070-reviewing-a-phase.md) item 7 has the closing Task write the phase file's Status line, the "State:" line in `CLAUDE.md` and the map. Open: what the human decided on each finding of the [P2 review](../reviews/phase-2-review.md), whose "Decision:" lines are empty although [Fixing the P2 review findings](071-fixing-the-p2-review-findings.md) and [Fixing the P2 doc drift](072-fixing-the-p2-doc-drift.md) leave them to T-0029; which phases take the open tickets 055, 056 and 061 (findings 22, 23); the form of the Status line; what else in `CLAUDE.md` goes stale with P2; how the map, which has no section for phase state, records the closing; whether the Group `p2` changes; and how the Group's rules for code apply to a Task without code.

## Resolution

> Amended by [Group descriptions as templates](074-group-descriptions-as-templates.md): T-0029 carries the label `no-code`, so its Prompt no longer shows Group `p2`'s code rules, and its description no longer says they do not apply (item 8); T-0029 depends on T-0032, and the Status line also names that change as built before closing (item 4).

Decided by the human while detailing P2 Task T-0029. Amends [Reviewing a phase](070-reviewing-a-phase.md) (item 7). No new term, no ADR.

1. **Every finding as proposed**: REVIEW-0031, the approved Review Report of T-0010 ("As proposed."), takes the proposed outcome of all 23 findings. Fixed in P2: 1–4, 7, 8 (T-0030, 071), 11–13, 15, 16 (T-0031, 072), 22, 23 (T-0029, this ticket). Deferred to P2b: 17, 18, 21 (already in `phase-2b-roadmap.md`). Accepted: 5, 6, 9, 10, 14, 19, 20.
2. **The review file records the decisions**: T-0029 fills each "Decision:" line of `architecture/roadmap/reviews/phase-2-review.md`, naming the outcome and where it was settled, e.g. `Decision: fix in P2, done in T-0030 ([Fixing the P2 review findings](../tickets/071-fixing-the-p2-review-findings.md)).`, `Decision: defer to P2b (its phase file).`, `Decision: accept.` The review file is an output of the closing Task.
3. **The open tickets get a phase** (findings 22, 23), each a point under "To add detail" with a link:
   - [A Finding Executable](055-a-finding-executable.md) → P3: decide when the first Finding-specific operation is designed (the analyst Finding Kinds, the Quality-check `severity`); P7 can take it up again if P3 decides "not yet".
   - [Specialised Executables for Agents](056-specialised-executables-for-agents.md) → P4: decide on the measures of real prompt-runner Runs from P3.
   - [Re-scoping P3 and P5 to the Roadmap](061-re-scoping-p3-and-p5-to-the-roadmap.md) → P3, as the first point: resolve it before P3 is detailed, since it changes P3's Prompt Templates.
4. **The Status line** goes under the goal of `phase-2-specs-and-documents.md`, in the style of P1b's: `**Status**: done. Reviewed by the human on 2026-11-20` with a link to the [P2 review](../reviews/phase-2-review.md) ("all outcomes as proposed"), the fixed findings by number with links to 071, 072 and this ticket, the findings deferred to P2b, and the accepted choices, each written out as a short phrase with its finding number:
   - a Frontend given a Task Handle answers "No Document …", exit 3 (5);
   - `at-doc list --type task` reads store-wide and returns an empty result, exit 0; `--help` lists every type (6);
   - `import` is atomic in validation only; an I/O error midway can leave a partial import (9);
   - no CLI test refuses `at-doc create --type run`; `ScopeTest` covers the rule (10);
   - map lines keep the gist of a decision as taken; the "Amended by" notes live in the tickets (14);
   - `tools/hello` stays out of `architecture/README.md` (19);
   - `CONTEXT.md` "Dialogue" names `consult` and `awaiting-human` ahead of their phase (20).
5. **`CLAUDE.md`**: the "State:" line names **P0**, **P1** (P1a, P1b) and **P2** as done and reviewed. The next sentence names no Group that does not exist yet: the work is tracked as Tasks in `tasks/`, one Group per phase (`p2` …), and `dist/bin/at-task list --filter 'group = <phase>'` shows a whole phase.
6. **The map**: a dated note at the top, in the style of the "Reopened" notes: `> **2026-11-20** P2 is closed: done and reviewed ([P2 review](reviews/phase-2-review.md)); …`, naming the phases that took 055, 056 and 061. Destination, which describes the map as first charted, stays.
7. **The Group `p2` stays enabled**: closing a phase does not disable its Group.
8. **No code**: since nothing is built, the Group's test-first, CliHarness, `--format md` and `mvn verify` rules do not apply; the worker checks instead that every relative link it writes resolves and that `at-doc lint` on the repo Workspace stays clean. Branch `p2/close-p2`, one commit.
9. **Outputs of T-0029**: the P2 phase file, the review file, the P3 and P4 phase files, `CLAUDE.md` and `architecture/roadmap/map.md`, each by `path`.
