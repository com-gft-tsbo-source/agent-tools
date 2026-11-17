---
id: T-01M7MWR48G04BABJF8XPP8TQKY
handle: T-0026
type: task
title: Read templates from stdin and override template variables in at-template
status: open
revision: 1
created: 2026-11-17T13:57:07.490774300Z
updated: 2026-11-17T13:57:07.490774300Z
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
Outline, to be detailed. at-template render accepts the template on stdin, and overrides the values that --task supplies (task.*, group.*, inputs.*) with key=value under the full path, applied after --task and --vars, as --var already does for vars.*.

## History

- 2026-11-17T13:57:07.468798700Z agent:meta — created
