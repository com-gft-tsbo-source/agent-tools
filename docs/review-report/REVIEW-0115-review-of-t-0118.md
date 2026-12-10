---
id: REVIEW-01M9FFFY04XGEA0CJFPZKFYBQY
handle: REVIEW-0115
type: review-report
title: Review of T-0118
status: approved
revision: 3
content-revision: 2
created: 2026-12-10T08:00:38.968835700Z
updated: 2026-12-10T08:05:19.038074500Z
author: human:tsbo
refs:
  - id: T-01M9D45QFAV1M0FHKZFE62NH61
    rel: reviews
    handle: T-0118
    revision: 7
verdict: approved
approved:
  by: human:tsbo
  at: 2026-12-10T08:05:19.038074500Z
  revision: 3
---
# Review of T-0118

## Summary

Handle findings as described below.

## Findings

1. **The phase file does not name TICKET-0153 or T-0112.** Source: Drift row 1. Proposed: **fix in P5b**, in the closing T-0119, which writes the phase file's Status line anyway: name 0153 under "Pins in refs" and deliverable 3, and T-0112 in the Group. Reason: the phase file is where a later reader looks for the decisions of P5b, and 0153 changes what the store stamps.
   Decision: As you proposed.
2. **`CONTEXT.md`'s Pin still says every ref to a draft carries one.** Source: Drift row 2. Proposed: **fix in P5b**, in T-0119: "carried by `reviews` refs and refs to a draft Document, except the refs of a tool-owned rel". Reason: TICKET-0153 item 1; a term that contradicts a decision misleads Agents.
   Decision: As you proposed.
3. **README's `doc`, `task` and `migrate` rows lag behind the code.** Source: Done when 8, Drift rows 3 and 4. Proposed: **fix in P5b**, in T-0119: give the `doc` row the Pin Contexts, `via` and the refusal of tool-owned refs, the `task` row the `lint` error for the legacy field, and the `migrate` row its exits. Reason: Done when 8 names the Tools table; P5 fixed its table drift the same way.
   Decision: As you proposed.
4. **Two contract texts lag behind.** The schema's `preflight-pin` description reads as today's behaviour, and the doc contract's `--ref` does not name the refused rels. Source: Drift rows 5 and 6. Proposed: **fix in P5b**, in the fix Task of finding 5. Reason: the contracts are the CLI's help; Done when 8 names them.
   Decision: As you proposed.
5. **Thin spots in the tests.**
   - `refine`'s refusal of `preflight-pin` lost its assertion in `$Writing#updateAndRefineRefuseThePin`, though the behaviour holds.
   - `create`'s refusal of `refs` and `preflight-validation` has no test.
   - No test removes an `input` ref by hand from a Task and runs `next` or `start`. Only the `common` test does it, plus the scratch Workspace.
   - No test makes an awaited ticket vanish.
   - The `$Agreement` fixture has no vanished match, own-Run change or vanished target. It compares the transitions only against the exits the old verdict implies.

   Source: Done when 2, 3 and 5. Proposed: **fix in P5b**, in one fix Task for `agent:coder` that adds these tests and the two texts of finding 4, plus finding 6. Reason: each is a few lines in existing test classes. The behaviour is right today, and the tests keep it right until `tools/migrate` is dropped.
   Decision: As you proposed.
6. **A raw U+FFFD in `FileText.java:80`.** Source: Drift row 8. Proposed: **fix in P5b**, in the fix Task of finding 5: write `'�'`. Reason: TICKET-0148's scans for damaged files would otherwise find the source of the Tool that detects them.
   Decision: As you proposed.
7. **`at-task reindex` takes a hand edit of a tool-owned ref as the Tool's own.** After `reindex` the hand-edit guard no longer refuses it, and an explicit `revision` on an `input` ref is kept (`DocumentStore.java:953`). In the scratch Workspace a removed `input` ref then made the Task stale ("new match") and sent it to `draft`. Source: Done when 4 and 5. Proposed: **accept**. Reason: `reindex` is the human's repair of the index and trusts the files by design. A removed ref ends in a new Preflight; only a deliberate hand edit plus `reindex` can raise a Pin.
   Decision: As you proposed.
8. **`at-roadmap ticket update --ref rel=X@n` replaces a ref whole, so a `pins.<context>` on it is lost** (`tools/roadmap/…/usecase/Writes.java:217`). Source: Done when 5. Proposed: **accept**. Reason: no Tool writes a Pin Context on a ticket's refs, and replacing a ref by naming it again is an explicit choice of the writer. When a second Pin Context appears (I1 to I7), its decision covers it.
   Decision: As you proposed.
9. **This Workspace's migration shows no verdict.** All 40 pinned Tasks were `done`, so before and after read "not checked (done)" for every one. The agreement on real data rests on the `$Agreement` test and on `LegacyStaleCheck` being the old check verbatim. Source: Done when 2 and 6. Proposed: **accept**. Reason: no open Task had a legacy Pin at the time of the migration (T-0117's inventory), so there was nothing to compare. Finding 5 strengthens the test instead.
   Decision: As you proposed.
10. **`--apply` refuses an existing report.** T-0117's instruction to give the dry run and `--apply` the same `--report` failed with exit 5, and the dry run's report was moved aside. A dry run that the guard would refuse also exits 5, which goes beyond TICKET-0152 item 3. Source: Done when 6, T-0117's History. Proposed: **accept** the behaviour as the contract states it; README names it (finding 3). Reason: the report is the backup, so `--apply` must never overwrite one. The Tool is dropped in a later phase, and no other Workspace is to be migrated before then.
   Decision: As you proposed.
11. **No test interrupts an `--apply` midway.** The second-run case is tested only after a guard refusal. Source: Done when 6. Proposed: **accept**. Reason: the report is written before the first Task (`MigratePreflightPins.java:85`), so the backup exists. Each Task is one write, and a second run picks up the Tasks that still have `preflight-pin`, as `#theGuardRefusesATaskAndASecondRunCompletesTheMigration` shows.
   Decision: As you proposed.
12. **PLAN-0002 has no Group `p5b`.** Its "Rolling wave" says it is superseded when a Group is added. Source: Drift row 7. Proposed: **fix in P5b**, in T-0119: supersede PLAN-0002 with a Group `p5b` between `p5` and `p6`, for the human to approve. Reason: the Plan states its own rule, and P6's Detailing (T-0110) reads the Plan.
   Decision: As you proposed.
13. **The remaining gaps stay open.** The finish-time observation race, the Run provenance of `at-doc` writes and the U+FFFD files are unchanged, as TICKET-0149 item 2 decides. Source: Done when 8. Proposed: **accept** for P5b. TICKET-0141 and TICKET-0148 are already in P6; the race is for I1 to I7 when they are charted. Reason: P5b changed where the Pins live, not what makes them stale.
   Decision: As you proposed.

## Requested changes

None.
