---
id: T-01MB432EVXR3T4A6AHH9A6H8XW
handle: T-0155
type: task
title: Fix the test failure on Windows
status: done
revision: 12
created: 2026-12-30T18:23:19.425630565Z
updated: 2026-12-30T18:40:48.902653057Z
author: agent:meta
refs:
  - id: T-01MB139V141TZHFG80PT80JEQA
    rel: depends-on
    handle: T-0148
group: p6b
role: coder
template: work-on-task
review: human
inputs:
  - name: review
    glob: architecture/roadmap/reviews/phase-6b-review.md
  - name: claude
    glob: '{CLAUDE.md,tools/CLAUDE.md}'
outputs: []
rework: 0
attempts: 0
blockers: []
order: 148.75
preflight-validation:
  revision: 9
  policy: v2
---
Fix what the human's `mvn verify` on Windows found, as finding 11 of the P6b review (input `review`) proposes: at `8971a7e` it failed in `RunTaskTest#aCommandRunsInTheShellWithoutAPromptAndIsFinished`, and Maven stopped there, before eight modules were tested.

1. **Cause**: the test expects a Command Task's script as it is written, but builds its `ExecAdapter` with `ShellFinder.system()`. On Windows `ShellFinder` quotes the script for the shell since T-0137, which is right; the test is wrong.
2. **Fix**: the test uses a `ShellFinder` for Linux on every machine, as `ExecAdapterTest` does. The quoting on Windows stays covered by `ShellFinderTest`. The product does not change.
3. **Done when** the test fails before the fix and passes after it with `-Dos.name=Windows` in the test JVMs' `argLine`, and the full `mvn verify` is green on Linux and, run by the human with all modules tested, on Windows.

## History

- 2026-12-30T18:23:19.361983620Z r1 agent:meta create content — created
- 2026-12-30T18:23:21.268411465Z r2 agent:meta move lifecycle — moved before T-0149
- 2026-12-30T18:23:59.071128116Z r3 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-30T18:24:00.569882257Z agent:coder log lifecycle — Preflight: nothing found; checked finding 11 of the review, ShellFinder, ExecAdapter and every test that uses a ShellFinder, and the open tickets
- 2026-12-30T18:24:03.579911099Z r4 agent:coder [in-progress → open] finish lifecycle — finished the Preflight: The Preflight found nothing to settle and changed nothing
- 2026-12-30T18:24:06.559138181Z r5 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-30T18:24:07.933774888Z agent:coder log lifecycle — RunTaskTest uses a ShellFinder for Linux (ae73669, pushed before this Task was created so that the human could test it): with -Dos.name=Windows it failed before and passes now, as on Linux; the human reports mvn verify green on Windows
- 2026-12-30T18:31:58.099790113Z agent:coder log lifecycle — mvn verify on Linux at ae73669: exit 0, all modules
- 2026-12-30T18:32:00.724987639Z r6 agent:coder [in-progress → open] fail lifecycle — failed run: The output tools/prompt-runner/src/test/java/com/gft/tsbo/agenttools/promptrunner/usecase/RunTaskTest.java has not changed since the Task's first start.
- 2026-12-30T18:34:46.383622346Z r7 agent:meta [open → draft] update content {outputs} — updated
- 2026-12-30T18:34:48.173450106Z agent:coder log lifecycle — The human agreed to drop RunTaskTest.java from the outputs, as in T-0028: it was changed in ae73669, before the first start
- 2026-12-30T18:35:01.497695977Z r8 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-30T18:35:02.912138297Z agent:coder log lifecycle — Preflight: nothing found; checked the Task without its output, the review's finding 11 and the diff of ae73669
- 2026-12-30T18:35:05.883046348Z r9 agent:coder [in-progress → open] finish lifecycle — finished the Preflight: The Preflight found nothing to settle and changed nothing
- 2026-12-30T18:35:08.980452852Z r10 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-30T18:35:11.008460600Z r11 agent:coder [in-progress → in-review] finish lifecycle — finished: RunTaskTest builds its ExecAdapter with a ShellFinder for Linux on every machine, so it passes on Windows too; the product is unchanged. mvn verify is green on Linux at ae73669 (2300 tests, 1 skipped) and, as the human reports, on Windows. For the review: the change is the one line of ae73669, already pushed; the Task names no output, since that commit is older than its first start.; waiting for review
- 2026-12-30T18:40:48.902206000Z r12 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0151
