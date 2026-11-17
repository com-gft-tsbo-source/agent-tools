---
id: T-01M7MFYJF51D6A6G5AQ7PPSVKQ
handle: T-0020
type: task
title: Snapshot enrich targets under the current Run's key
status: open
revision: 1
created: 2026-11-17T10:13:27.161381400Z
updated: 2026-11-17T10:13:27.161381400Z
author: agent:meta
refs: []
group: p2
role: coder
template: work-on-task
review: human
outputs: []
rework: 0
attempts: 0
blockers: []
---
Outline, to be detailed. start copies each enrich target to runs/<key>/before/<Handle>.md, where the key is the --run given, else the Task's run field, else its Handle (Transitions.before). A Failed Run and raiseBlocker keep the run field (only a release removes it), so a later start without --run snapshots under the previous Run's key and then removes run. Since T-0006 no Tool reads the snapshot back, so the copy is only misplaced for people. Decide whether a Failed Run and a Blocker clear run as a release does, or whether start takes the key only from its own --run or the Handle; and whether old snapshots stay.

## History

- 2026-11-17T10:13:27.139660Z agent:meta — created
