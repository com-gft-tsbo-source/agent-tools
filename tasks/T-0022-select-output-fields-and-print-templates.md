---
id: T-01M7MWR0BWYXGEFSW6KXAKXCJA
handle: T-0022
type: task
title: Select output fields and print templates with --format
status: open
revision: 1
created: 2026-11-17T13:57:03.503794400Z
updated: 2026-11-17T13:57:03.503794400Z
author: agent:meta
refs:
  - id: T-01M7MWQPEEKFPXQWQF9ABTQ3SR
    rel: depends-on
group: p2
role: coder
template: work-on-task
review: human
rework: 0
attempts: 0
blockers: []
---
Outline, to be detailed. Every command that returns Tasks, Groups or Documents gets two more --format values: fields:<f1>,<f2>,... shows the chosen scalar frontmatter fields and virtual fields (title, description) as a table; print:<template> renders a Go text/template per object over the same fields, through the template engine (ADR-0004), called in-process (ADR-0006). Builds on the field model of T-0021. Consider whether a print template can come from stdin like at-template's (T-0026).

## History

- 2026-11-17T13:57:03.481456400Z agent:meta — created
