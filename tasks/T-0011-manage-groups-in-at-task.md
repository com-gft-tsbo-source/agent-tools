---
id: T-01M77M2G7SZNA8RRXTG6FQNZ6G
handle: T-0011
type: task
title: Manage Groups in at-task
status: done
revision: 4
created: 2026-11-12T10:15:22.639766600Z
updated: 2026-11-12T11:06:50.157860400Z
author: agent:meta
refs: []
group: p2
role: meta
review: human
rework: 0
attempts: 0
blockers: []
---
Implement 'Managing Groups': group create (renamed from add), list, show, update with --var/--default/--unset (x-cli-map), disable/enable (status enabled|disabled), delete with --cleanup and --dry-run (Handles retired in .agent-tools/retired/), list nested by Group.

## History

- 2026-11-12T10:15:22.617581500Z agent:meta — created
- 2026-11-12T10:15:23.124144900Z agent:meta — started
- 2026-11-12T10:15:23.596981200Z agent:meta — finished: Implemented and tested (GroupsCliTest, CliTest map flags, DocumentStoreTest delete); mvn clean verify green: common 324, hello 9, task 51, template 5.; waiting for review
- 2026-11-12T11:06:50.157860400Z human:Thomas Brunko — approved in REVIEW-0002
