---
id: 11
title: Templated Task definitions
labels: [wayfinder:grilling]
status: open
assignee:
blocked_by: [14]
---

## Question

Change request from the human: Task definitions themselves may use JMustache templates (e.g. `{{title}}` in the Task body). Which Task fields are rendered (body only, or also `title`, `inputs`/`outputs` globs, `labels`)? When does rendering happen: once at `create` (the file holds the result), or on read with the raw template stored? Which variables are available (the Task's own fields, named inputs, Transformation Brief values, Group variables — see [Group definitions and variables](014-group-definitions-and-variables.md) —, per-item data from iteration — see [Sets and iteration](012-sets-and-iteration.md))? How are self-references (`{{title}}` inside `title`) and missing variables handled, and how does this relate to Prompt Templates rendered by `at-template` ([Template tool syntax and features](008-template-tool.md))?
