---
id: T-01M9D45GW57KJ52PKCJ2NJAJJ1
handle: T-0117
type: task
title: Migrate this Workspace
status: done
revision: 8
created: 2026-12-09T10:04:14.618637400Z
updated: 2026-12-09T13:37:14.573298100Z
author: agent:meta
refs:
  - id: T-01M9D45AF65Q6FZT3GM8KM9YPR
    rel: depends-on
    handle: T-0116
  - id: TICKET-01M9D471K4Q61CT1AFZA9CX5TH
    rel: input
    handle: TICKET-0151
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M9D0F32B1B71VQCPPBYDTHF9
    rel: input
    handle: TICKET-0149
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M9D419A2X2DXR1RZ3E3ECY9J
    rel: input
    handle: TICKET-0150
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M9D5ESK7P7CB4G7RJFS6STWT
    rel: input
    handle: TICKET-0152
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M9D471K4Q61CT1AFZA9CX5TH
    rel: detailed-by
    handle: TICKET-0151
    pins:
      preflight:
        revision: 3
group: p5b
role: meta
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: phase
    glob: architecture/roadmap/phase-5b-reference-native-preflight-pins.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0151-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0149-*.md
  - name: legacy
    glob: roadmap/ticket/TICKET-0150-*.md
  - name: baseline
    glob: architecture/roadmap/reviews/phase-5b-baseline.md
  - name: leftover-stage
    glob: roadmap/ticket/TICKET-0152-*.md
outputs:
  - path: architecture/roadmap/reviews/phase-5b-migration-report.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v1
---
Deliverable 5 of the phase file (input `phase`): this Workspace's Tasks are migrated with `at-migrate preflight-pins`, as [Detailing P5b](roadmap/ticket/TICKET-0151-detailing-p5b.md) (input `detailing`) pins down and [Migrating Tasks with a leftover stage](roadmap/ticket/TICKET-0152-migrating-tasks-with-a-leftover-stage.md) (input `leftover-stage`) amends. `at-migrate preflight-pins` is a human command, so you do not run it yourself:

1. Build first, `mvn verify` as CLAUDE.md says, so that `dist/bin/at-migrate` is the one of the current main, and log the commit it was built from.
2. Take the inventory again (TICKET-0152 item 4), from the frontmatter of every file in `tasks/`, checked with `at-task list --all --filter …`: the Tasks with `preflight-pin`, the Tasks with a pending Quality check, the files with U+FFFD (the errand [Replacement characters from another clone](roadmap/ticket/TICKET-0148-replacement-characters-from-another-clon.md), open, is named here only) and the Tasks with a leftover `stage` or `check-return`. Log it, with how it differs from the baseline's inventory (input `baseline`) and why.
3. Ask the human to run the dry run, `! dist/bin/at-migrate preflight-pins --report architecture/roadmap/reviews/phase-5b-migration-report.md`, and wait.
4. Check the report against the inventory of step 2: every Task with `preflight-pin` is in it, each verdict before and after, the conservative cases with their reason, the Tasks with a pending Quality check, the files with U+FFFD, and the normalisation of a leftover `stage` or `check-return` listed per Task (TICKET-0152 item 1). Name in a log entry what you checked. Anything unexpected, above all a Task the guard refused (TICKET-0152 items 2 and 3, exit 5), goes to the human by Blocker.
5. Ask the human to run `! dist/bin/at-migrate preflight-pins --apply --report architecture/roadmap/reviews/phase-5b-migration-report.md`, and wait. An exit 5 (a refused Task) is unexpected: Blocker.
6. Check that no Task keeps `preflight-pin` (`dist/bin/at-task lint`, a search of the frontmatter in `tasks/`), that only the owned fields changed, apart from the normalisation the report lists per Task (`git diff --stat tasks/` and a look at a few Tasks, among them one normalised and one with U+FFFD), and that `dist/bin/at-task next` still hands out what it did before. A second dry run changes nothing.

The report stays committed: it is the backup of the legacy blocks.

## History

- 2026-12-09T10:04:14.557952400Z r1 agent:meta create content — created
- 2026-12-09T12:55:58.085425400Z r2 agent:meta [draft → in-progress] start lifecycle — started
- 2026-12-09T12:57:31.693688500Z r3 agent:meta refine content {description, inputs} — refined
- 2026-12-09T12:57:35.093903000Z agent:meta log lifecycle — Preflight Q1 [Task]: TICKET-0152 becomes input leftover-stage; the inventory is taken again before the dry run and its difference from the baseline explained
- 2026-12-09T12:57:38.781319800Z agent:meta log lifecycle — Preflight Q2 [Task]: step 6 names the stage/check-return normalisation listed per Task as the one exception; a Task the guard refused (exit 5) is unexpected and goes to the human by Blocker
- 2026-12-09T12:57:42.616408500Z agent:meta log lifecycle — Preflight Q3 [Task]: build with mvn verify before the dry run and log the commit dist/bin/at-migrate was built from
- 2026-12-09T12:57:52.361544700Z r4 agent:meta [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight found TICKET-0152 missing: added it as input leftover-stage and rewrote the steps (build first, fresh inventory before the dry run, normalisation as the one exception, guard refusals as Blockers); waiting for approval
- 2026-12-09T12:59:36.557156700Z r5 human:tsbo [awaiting-approval → open] approve lifecycle — approved
- 2026-12-09T12:59:50.312551100Z r6 agent:meta [open → in-progress] start lifecycle — started
- 2026-12-09T13:07:29.656763400Z agent:meta log lifecycle — Step 1: mvn verify green at 8168c11 (main after T-0116, PR #226); dist/bin/at-migrate built from it
- 2026-12-09T13:07:37.090159400Z agent:meta log lifecycle — Step 2 inventory (frontmatter of 119 Task files): preflight-pin on 40 Tasks, all done: T-0073 to T-0079 except T-0080/T-0081, T-0082 to T-0109, T-0111 to T-0115; no pending Quality check (no quality-check block, stage = quality-check empty); leftover stage: execute on done T-0073 to T-0076 and T-0083, no check-return; U+FFFD in the same 6 files as the baseline (T-0099, T-0101, T-0102, TICKET-0102, -0142, -0145). Against the baseline (38): T-0113 is now done, T-0114 and T-0115 are added, their Preflights ran before T-0115's code; T-0116 and T-0117 carry the new form. lint: 40 errors (legacy preflight-pin), 5 warnings (leftover stage). next before: exit 14 busy, T-0117 running; T-0118, T-0119, T-0110 draft and waiting
- 2026-12-09T13:14:00.999050900Z agent:meta log lifecycle — Step 4 dry run checked: 40 Tasks planned, the same set as the inventory; 0 refused, 0 conservative; verdict before and after not checked (done) for all, all are done; no pending Quality check; U+FFFD files T-0099, T-0101, T-0102 listed, the three tickets untouched; normalisation stage execute removed listed for exactly T-0073 to T-0076 and T-0083; every legacy ref mapped (222 Pins, each at its legacy revision, none raised); matches map to input [glob], the rest by declarations (input [id], detailed-by alone on T-0098 for TICKET-0139); tasks/ unchanged by the dry run. Nothing unexpected
- 2026-12-09T13:17:42.691743800Z agent:meta log lifecycle — Step 5: --apply refused with exit 5 because the dry run's report already existed at the same path (--apply never overwrites a report); the dry-run report moved aside, as it backs up no write
- 2026-12-09T13:31:04.262175200Z agent:meta log lifecycle — Step 5: --apply migrated 40 Tasks, 0 refused, 0 conservative, exit 0; its report equals the dry run's apart from the run lines
- 2026-12-09T13:31:08.202763600Z agent:meta log lifecycle — Step 6: no frontmatter preflight-pin left in tasks/ (search: 0); at-task lint 0 errors 0 warnings (before 40 and 5); at-roadmap lint no issues; git diff tasks/: the 40 Tasks plus T-0117's own Run; removed lines only the preflight-pin blocks and stage: execute on T-0073 to T-0076 and T-0083, added only 257 refs (221 input, 36 detailed-by, each with its preflight Pin), preflight-validation {revision, policy v1}, the History line migrate, and the store's revision and updated; U+FFFD counts unchanged in T-0099 (3), T-0101 (3), T-0102 (1); looked at T-0083 (normalised) and T-0099; next: exit 14 busy with T-0117 running, as before
- 2026-12-09T13:32:03.694578800Z agent:meta log lifecycle — Second dry run (without --report, which a dry run would overwrite): 0 Tasks, nothing to change; the report stays committed as the backup
- 2026-12-09T13:32:10.380490500Z r7 agent:meta [in-progress → in-review] finish lifecycle — finished: Migrated this Workspace: 40 Tasks, 0 refused, 0 conservative, 222 Pins at their legacy revisions, stage execute removed on T-0073 to T-0076 and T-0083, lint clean, second dry run empty; reviewer: the Task told the human to run the dry run and --apply with the same --report, but --apply refuses an existing report (exit 5), so the dry run's report was moved aside, and a second dry run must go without --report or it overwrites the backup; also check the revision and updated changes in the 40 Tasks' diffs; waiting for review
- 2026-12-09T13:37:14.573298100Z r8 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0114
