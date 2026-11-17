---
id: T-01M782ENH3H7RVJZPW4QG1ETRG
handle: T-0014
type: task
title: Name the Finding Kind's schema in Prompts
status: open
revision: 3
created: 2026-11-12T14:26:41.332120800Z
updated: 2026-11-17T09:39:05.389344900Z
author: agent:meta
refs:
  - id: T-01M75EDAYBT38V6RZFWDBQE0NS
    rel: depends-on
group: p2
role: coder
template: work-on-task
review: human
outputs:
  - path: prompts/work-on-task.md
rework: 0
attempts: 0
blockers: []
---
Prompt Templates whose output is a Finding of a kind tell the Agent to read that kind's schema with at-doc schema finding --kind <kind> and to check the Finding with at-doc validate before finish. Run at-template lint --dir prompts afterwards. See 'Checking Documents' and 'Structured Findings'.

## History

- 2026-11-12T14:26:41.315505200Z agent:meta — created
- 2026-11-17T09:25:36.432855300Z agent:meta — updated outputs
- 2026-11-17T09:39:05.389344900Z agent:meta — updated outputs
