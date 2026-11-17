---
id: T-01M7MWQPEEKFPXQWQF9ABTQ3SR
handle: T-0021
type: task
title: Filter expressions over scalar frontmatter fields
status: open
revision: 1
created: 2026-11-17T13:56:53.344840900Z
updated: 2026-11-17T13:56:53.344840900Z
author: agent:meta
refs: []
group: p2
role: coder
template: work-on-task
review: human
rework: 0
attempts: 0
blockers: []
---
Outline, to be detailed. Every command that returns Tasks, Groups or Documents (at-task, at-doc, at-spec, later at-review) filters by an expression over scalar frontmatter fields, in the manner of GNU find (tests combined with and, or, not and parentheses). It replaces the existing filter flags (--status, --group, --label, --where, --ref-to and the like). Settle the field model that B to E build on: which fields count as scalar, the virtual fields title and description, how fields are named. The Detail step also lists the Prompts, templates and docs that use the old flags.

## History

- 2026-11-17T13:56:53.324133300Z agent:meta — created
