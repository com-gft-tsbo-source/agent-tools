---
id: T-01M86XG030EQDD2S0Q2RF35TQT
handle: T-0051
type: task
title: Pin refs to what their writer read
status: open
revision: 2
created: 2026-11-24T13:56:29.430288000Z
updated: 2026-11-24T13:57:01.215872200Z
author: agent:meta
refs:
  - id: T-01M841PEEBKY3TWK0J8TB8SQZK
    rel: depends-on
    handle: T-0037
group: p2b
role: coder
template: work-on-task
review: human
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/083-pinning-what-a-ref-was-read-at.md
  - name: refs
    glob: architecture/roadmap/tickets/082-detailing-references-across-stores.md
  - name: lifecycle
    glob: architecture/roadmap/tickets/031-document-lifecycle-details.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
rework: 0
attempts: 0
blockers: []
order: 37.5
---
Build the Pins of [Pinning what a ref was read at](architecture/roadmap/tickets/083-pinning-what-a-ref-was-read-at.md), items 1-7, in common: a ref may carry revision; only reviews refs and refs to a draft Document are stamped on write; an explicit --ref rel=Handle@n; import stamps only explicit pins; revise never renews a pin; resolve answers revision and content-revision; a Document's content revision (not raised by transitions); writes refuse invalid pins (exit 5) and report stale ones as stale-pins; lint warns about stale pins of open Documents; old refs stay without a pin. Outline: to be detailed with 'Detail' before work starts.

## History

- 2026-11-24T13:56:29.408166300Z agent:meta — created
- 2026-11-24T13:57:01.215872200Z agent:meta — moved before T-0038
