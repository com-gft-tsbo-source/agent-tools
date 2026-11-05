---
id: 13
title: Recovering from aborted Runs
labels: [wayfinder:grilling]
status: open
assignee:
blocked_by: []
---

## Question

The [Task model](007-task-model.md) has no transition for a Run that ends abnormally (credits exhausted, timeout, crash, Ctrl-C), so the Task would stay `in-progress` forever. Which transition returns such a Task to `open` (e.g. `at-task release`), and who calls it (prompt-runner on abnormal exit, the Orchestrator, the human)? Is there an attempts counter and a limit that raises a Blocker? How is a stale `in-progress` Task detected when nobody called `release` (e.g. the machine went down)? What happens to partial outputs of the aborted Run, and how does this fit the Orchestrator's "retry once or raise a Blocker" judgement call ([Prompt inventory](009-prompt-inventory.md))?
