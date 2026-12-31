---
id: T-01MB645GKWM7XXJ33M7BGZHV72
handle: T-0170
type: task
title: Fix the file search beside a delete on Windows
status: done
revision: 8
created: 2026-12-31T13:20:56.960493306Z
updated: 2026-12-31T13:37:06.795241818Z
author: agent:meta
refs:
  - id: T-01MB5Y9M69Y4DE79P5GGX5E9FY
    rel: depends-on
    handle: T-0169
  - id: REVIEW-01MB4ZSJARM8R763MJ9RVWEQGN
    rel: input
    handle: REVIEW-0165
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: REVIEW-01MB61CJ6EHSG625D0Y214PZJM
    rel: input
    handle: REVIEW-0168
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: REVIEW-01MB629V8TJXN7YM9VGQQC7H3S
    rel: input
    handle: REVIEW-0169
    via:
      - glob
    pins:
      preflight:
        revision: 3
group: p7
role: coder
template: work-on-task
review: human
inputs:
  - name: review
    glob: architecture/roadmap/reviews/phase-7-review.md
  - name: reports
    glob: docs/review-report/REVIEW-{0165,0168,0169}-*.md
  - name: claude
    glob: '{CLAUDE.md,tools/CLAUDE.md}'
outputs:
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/adapter/system/NioTextFiles.java
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v2
---
Fix what the human's `mvn verify` on Windows found (finding 2 of the P7 review, input `review`): at `7eebc8f`, on 2026-12-31, with all modules tested, one test failed, `NioTextFilesTest#aSearchLeavesOutWhatIsDeletedMeanwhile`; everything else passed.

1. **Cause**: `NioTextFiles.glob` leaves out what vanishes during the search, but only on a `NoSuchFileException`. On Windows a directory whose delete is still pending answers with access denied: `java.nio.file.AccessDeniedException: …\\target\\a`, thrown from `WindowsDirectoryStream.<init>` through `FileTreeWalker.visit`, so in `visitFileFailed`; the whole search fails. The test is right, the product is wrong: in Parallel Mode an Agent's build deletes while another Run searches.
2. **Fix**: on an `AccessDeniedException` the search looks at the refused path again after a moment, a bounded number of times, as `NioTextFiles` already does for a refused replace. If it is gone, it is left out; if it can be read by then, its content is searched as usual and nothing is found twice; if it stays refused, the search fails as before, so that a directory that exists and cannot be read is never left out silently (REVIEW-0168 finding 3). Every place in the search where the refusal can arise is covered: the root, opening a directory, listing it, and the look at each found file (C2). The search waits only after a walk has closed its directories, at most 50 looks (C1). A search that meets no refusal does not get slower.
3. **Tests**, test-first and on Linux: the refusal that ends with the path gone, the one that ends with it readable, and the lasting one, through a seam that lets a test play Windows' answers and that replaces the pause (C3); the lasting one is not waited out in real time; `aSearchLeavesOutWhatIsDeletedMeanwhile` stays as it is.
4. **Done when** the full `mvn verify` is green on Linux. On Windows the human runs `NioTextFilesTest` on the commit of this Task; T-0168 needs that result.

## Clarifications

### C1 — 2026-12-31T13:23:15.013435164Z preflight [agent, detailing]

**Question**: At which moment and how often does the search look again at a refused path? [Task]

**Answer**: The walk only notes a refused path and goes on. When it is through and has closed every directory, the search pauses and walks the noted paths again; what is refused then is noted for the next look. There are at most 50 looks, the pauses growing from 10 ms to 100 ms, about 4.5 s in all; then the search fails with the refusal.

**Why**: A wait inside the walk would keep the parent directories open, and on Windows an open directory itself keeps a delete pending. A build that deletes and recreates the same directories may refuse several looks in a row, each for a new delete, so ten looks as for a replace are few; a refusal that lasts is rare, so a longer wait there costs little.

### C2 — 2026-12-31T13:23:17.335389025Z preflight [agent, detailing]

**Question**: Which places of the search look again, and what does a lasting refusal do in each? [Task]

**Answer**: All four: reading the root's attributes, opening a directory, listing it (the error arrives only after its entries), and the look at each found file after the walk. The same bound holds everywhere, and a lasting AccessDeniedException fails the search everywhere, so also for the root and for a found file that matches the glob, both of which were left out silently until now. The glob is matched before the look at the file, so a file nobody asked for fails nothing. Any other answer keeps its present meaning.

**Why**: Files.isDirectory and Files.isRegularFile answer false on a refusal, so a root or a file that is there again a moment later would be missing from the result; leaving it out silently is what REVIEW-0168 finding 3 warns of.

### C3 — 2026-12-31T13:23:19.626541951Z preflight [agent, detailing]

**Question**: How do the tests play the answers of Windows? [Task]

**Answer**: A package-private interface of NioTextFiles, passed to a package-private constructor like the Mover, with what the search asks the system: the walk, the attributes of a path, and the pause. A test wraps the real walk and refuses chosen paths; its pause changes the disk instead of waiting.

**Why**: Permissions on Linux play neither a pending delete nor an error in the middle of a listing and do not bind root; without a seam for the pause the lasting refusal would be waited out in real time.

## History

- 2026-12-31T13:20:56.907880061Z r1 agent:meta create content — created
- 2026-12-31T13:22:59.150761795Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-31T13:23:15.013435164Z agent:coder log lifecycle — decision C1 [agent, detailing]
- 2026-12-31T13:23:17.335389025Z agent:coder log lifecycle — decision C2 [agent, detailing]
- 2026-12-31T13:23:19.626541951Z agent:coder log lifecycle — decision C3 [agent, detailing]
- 2026-12-31T13:24:06.800655908Z r3 agent:coder refine content {description} — refined
- 2026-12-31T13:24:09.260736123Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: The Preflight settled when and how often the search looks again, at which places, and the seam of the tests (C1 to C3), and named them in the description.; waiting for approval
- 2026-12-31T13:24:11.078809373Z r5 agent:coder [awaiting-approval → open] approve lifecycle — approved
- 2026-12-31T13:24:17.809833475Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-31T13:25:04.617341342Z agent:coder log lifecycle — NioTextFiles.glob looks again at refused paths after each walk, at most 50 looks; 12 tests through the seam Disk, 10 of them red with a single look. TextFiles.glob says what a lasting refusal does.
- 2026-12-31T13:30:10.339651203Z agent:coder log lifecycle — Full mvn verify on Linux green after the last change: 2604 tests, none failed, 1 skipped, 298 s.
- 2026-12-31T13:30:14.076977944Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: The file search looks again at what refuses access, after the walk has closed its directories and at most 50 times, and fails only when the refusal lasts; look beyond the outputs at NioTextFilesTest (seam Disk), at the sentence in TextFiles.glob, and at C2: a root or matching file that stays refused now fails the search instead of being left out; Windows is still unproven, the human runs NioTextFilesTest there.; waiting for review
- 2026-12-31T13:37:06.793522928Z r8 agent:reviewer [in-review → done] review submit lifecycle — approved in REVIEW-0170
