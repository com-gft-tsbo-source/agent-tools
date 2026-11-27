---
id: T-01M8EA63Z7HF0KPP71JB49EZ7P
handle: T-0060
type: task
title: Keep the written record in step with the file
status: open
revision: 1
created: 2026-11-27T10:52:58.235081500Z
updated: 2026-11-27T10:52:58.235081500Z
author: agent:meta
refs:
  - id: T-01M841Q0G48G586BTY092HY2CY
    rel: depends-on
    handle: T-0046
group: p2b
role: coder
template: work-on-task
inputs:
  - name: this
    glob: architecture/roadmap/tickets/109-detailing-the-test-chart-follow-ups.md
  - name: report
    glob: architecture/roadmap/reviews/p2b-test-chart.md
  - name: contract
    glob: architecture/roadmap/tickets/059-the-roadmap-contract.md
  - name: claiming
    glob: architecture/roadmap/tickets/097-detailing-the-roadmap-claiming-commands.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
outputs:
  - path: tools/roadmap/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Fix findings 17 and 13 of the [P2b test chart](architecture/roadmap/reviews/p2b-test-chart.md) (input `report`), as [Detailing the test chart's follow-ups](architecture/roadmap/tickets/109-detailing-the-test-chart-follow-ups.md) items 2 and 11 decide (input `this`). The migration (T-0047) writes many Documents in a row and depends on this Task.

**The false hand edit (finding 17).** In the scratch Workspace `C:\Users\tsbo\Projects\p2b-test-chart`, `at-roadmap lint` reports TICKET-0004 as a hand edit of Tool fields (`revision (recorded '1')`), and every write to it is refused. The file is at r2 and its History says `r2 agent:wayfinder — updated blocked-by`. The index's frontmatter has revision 2, but the index's `written` record still has revision 1. Three `ticket update --blocked-by` calls for TICKET-0003, 0004 and 0005 ran one after another in one PowerShell process (08:42:35–39 UTC); the research subagent's first call came at 08:42:51. The same sequence in a fresh Workspace linted clean when the report was written.

- Read the evidence: the scratch Workspace's `.agent-tools/index/roadmap.json` and `roadmap/ticket/TICKET-0004-*.md`, and the History of TICKET-0003 to 0005. Neither copy nor change anything there: the human deletes the Workspace once this Task is approved.
- Find why `written` kept revision 1: the write record of `common`'s `DocumentStore`, the roadmap index, and how `ticket update` writes (`tools/roadmap`, the `--blocked-by` path, which replaces the whole set of `depends-on` refs). Consider the subagent's concurrent `claim`/`log` on TICKET-0001 and any write that rewrites several Documents.
- Reproduce it first, test-first through `CliHarness` in a scratch Workspace: a failing test that ends with a `written` record behind the file, then the fix in the layer that owns the record. If the cause is in `common`, `task` and `doc` must keep passing unchanged.
- Make `lint` and further writes agree with the file again for a Workspace already in that state, if the cause allows a safe repair (for instance through `reindex`); say in the finish summary what a user of an affected Workspace runs.
- If no reproduction is found after reading the evidence and the code, raise a Blocker with what you tried rather than guessing a fix.

**`release --help` (finding 13).** In `tools/roadmap/src/main/resources/openapi.yaml`, the summary of `release` ("Return a claimed ticket to open after its Run ended without resolving it.") and the description of its `reason` ("Why the Run ended.") speak of a Run that a Claude Code session does not have. Reword both without the Run, for instance "Return a claimed ticket to open when its work stopped without resolving it."; adjust any test that pins the text.

Run `mvn -q -f C:/Users/tsbo/Projects/agent-tools/pom.xml verify`; it must be green.

## History

- 2026-11-27T10:52:58.215080100Z r1 agent:meta — created
