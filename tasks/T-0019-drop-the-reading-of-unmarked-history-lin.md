---
id: T-01M7MD7YD1MAGXAX5XW46D5RSY
handle: T-0019
type: task
title: Drop the reading of unmarked History lines
status: done
revision: 5
created: 2026-11-17T09:26:08.562240Z
updated: 2026-11-19T17:20:06.178198000Z
author: agent:meta
refs:
  - id: T-01M7MAPFZPJ073H3WCTA5QQSF1
    rel: depends-on
group: p2
role: coder
template: work-on-task
review: human
outputs:
  - path: tools/CLAUDE.md
rework: 0
attempts: 0
blockers: []
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/067-dropping-unmarked-history-lines.md
  - name: outputs-contract
    glob: architecture/roadmap/tickets/041-outputs-as-a-contract.md
  - name: phase
    glob: architecture/roadmap/phase-2-specs-and-documents.md
  - name: tools-guide
    glob: tools/CLAUDE.md
  - name: history
    glob: tools/task/src/main/java/com/gft/tsbo/agenttools/task/domain/History.java
  - name: history-test
    glob: tools/task/src/test/java/com/gft/tsbo/agenttools/task/domain/HistoryTest.java
  - name: transitions
    glob: tools/task/src/main/java/com/gft/tsbo/agenttools/task/usecase/Transitions.java
vars:
  project: agent-tools
  kind: creation
  phase: P2
---
Remove the transitional rule by which History lines without a state-change marker count by their text. From now on only marked lines (`[from → to]` before the dash) are state changes. The decisions are in the `decision` input ([Dropping unmarked History lines](architecture/roadmap/tickets/067-dropping-unmarked-history-lines.md)), which amends item 12 of the `outputs-contract` input.

## Scope

1. **History** (input `history`): `changes` reads only marked lines. Remove `unmarked(...)`, the `marked` flag and the `else if (!marked)` branch; an unmarked line is a `log` or `update` line wherever it stands. `firstStart`, `finishedOnce` and `lastRunFailed` keep their meaning and read only markers. Remove the Javadoc sentences that describe the rule and announce its removal.
2. **Callers** (input `transitions`): `start`, `finish` and `requestReview` use `firstStart`, `finishedOnce` and `lastRunFailed`. They need no change; confirm that and leave them as they are.
3. **Old Histories**: do not touch them. The Tasks in `tasks/` whose History holds only unmarked start or finish lines are all done. Do not add markers, and do not edit any file in `tasks/` other than through the Agent Commands.
4. **Tools guide** (input `tools-guide`, the output): in the `task` Tool's paragraph, delete the parenthetical "lines without one count by their text only before the first marked line, a transitional rule". Nothing else in the guide changes.
5. **Other places**: search `tools/` and `CONTEXT.md` for further mentions of the rule ("unmarked", "by their text", "first marked line") and remove them. `CONTEXT.md`'s History entry already speaks only of markers. Closed tickets, Review Reports and done Tasks stay as they are.

## Tests

Test-first, in `HistoryTest` (input `history-test`):

- Invert `unmarkedLinesCountByTheirTextOnlyBeforeTheFirstMarkedLine` into a test that unmarked `— started`, `— finished` and `— failed run: …` lines count for nothing: no `firstStart`, `finishedOnce` false, `lastRunFailed` false, both alone and before a marked line. Name it for what it now checks. It is red until step 1 is done.
- Rewrite `theLastRunFailedWhenNoStartFollowsTheLastFailedRun` with marked lines (`[open → in-progress] — started`, `[in-progress → open] — failed run: …`) so it keeps checking the same behaviour.
- Search all tests under `tools/` for hand-written History lines without a marker that a test expects to count as a start, finish or failed Run. Convert them to marked lines. Name the files you changed in the finish summary, or say that there were none.

`mvn verify` is green.

## History

- 2026-11-17T09:26:08.541177500Z agent:meta — created
- 2026-11-19T17:09:40.682132500Z agent:meta — updated description, inputs, outputs, vars
- 2026-11-19T17:12:49.308549900Z agent:coder [open → in-progress] — started
- 2026-11-19T17:13:22.569988800Z agent:coder — HistoryTest: unmarked-line test inverted (anUnmarkedLineIsNoStateChange, red), lastRunFailed test rewritten with markers; History.changes reads only marked lines, unmarked() removed; tools/CLAUDE.md no longer mentions the rule. Transitions unchanged. No other test fixture relied on unmarked lines.
- 2026-11-19T17:14:13.066352800Z agent:coder [in-progress → in-review] — finished: History reads only marked lines (unmarked() and the transitional rule removed, tools/CLAUDE.md updated); beyond the output, review History.java and HistoryTest.java (anUnmarkedLineIsNoStateChange inverted, lastRunFailed test with markers); no other test fixture relied on unmarked lines (TaskCliTest only asserts a logged 'finished:' line), Transitions unchanged, old Histories untouched; mvn verify green.; waiting for review
- 2026-11-19T17:20:06.170577000Z human:tsbo [in-review → done] — approved in REVIEW-0027
