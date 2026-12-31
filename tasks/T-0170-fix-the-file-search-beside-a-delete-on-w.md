---
id: T-01MB645GKWM7XXJ33M7BGZHV72
handle: T-0170
type: task
title: Fix the file search beside a delete on Windows
status: draft
revision: 1
created: 2026-12-31T13:20:56.960493306Z
updated: 2026-12-31T13:20:56.960493306Z
author: agent:meta
refs:
  - id: T-01MB5Y9M69Y4DE79P5GGX5E9FY
    rel: depends-on
    handle: T-0169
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
---
Fix what the human's `mvn verify` on Windows found (finding 2 of the P7 review, input `review`): at `7eebc8f`, on 2026-12-31, with all modules tested, one test failed, `NioTextFilesTest#aSearchLeavesOutWhatIsDeletedMeanwhile`; everything else passed.

1. **Cause**: `NioTextFiles.glob` leaves out what vanishes during the search, but only on a `NoSuchFileException`. On Windows a directory whose delete is still pending answers with access denied: `java.nio.file.AccessDeniedException: …\\target\\a`, thrown from `WindowsDirectoryStream.<init>` through `FileTreeWalker.visit`, so in `visitFileFailed`; the whole search fails. The test is right, the product is wrong: in Parallel Mode an Agent's build deletes while another Run searches.
2. **Fix**: on an `AccessDeniedException` the search looks at the refused path again after a moment, a bounded number of times, as `NioTextFiles` already does for a refused replace. If it is gone, it is left out; if it can be read by then, its content is searched as usual and nothing is found twice; if it stays refused, the search fails as before, so that a directory that exists and cannot be read is never left out silently (REVIEW-0168 finding 3). Every place in the search where the refusal can arise is covered. A search that meets no refusal does not get slower.
3. **Tests**, test-first and on Linux: the refusal that ends with the path gone, the one that ends with it readable, and the lasting one, through a seam that lets a test play Windows' answers; `aSearchLeavesOutWhatIsDeletedMeanwhile` stays as it is.
4. **Done when** the full `mvn verify` is green on Linux. On Windows the human runs `NioTextFilesTest` on the commit of this Task; T-0168 needs that result.

## History

- 2026-12-31T13:20:56.907880061Z r1 agent:meta create content — created
