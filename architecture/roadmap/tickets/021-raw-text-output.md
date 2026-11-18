---
id: 21
title: Raw text output of one response field
labels: [wayfinder:task]
status: closed
assignee: Thomas Brunko
blocked_by: [4, 8]
---

## Question

[Template tool syntax and features](008-template-tool.md) item 6 says `at-template render` returns JSON `{prompt, template, variables-used, warnings}`, and `--format text` emits the raw Prompt for piping. The dispatcher derives text and Markdown output generically from the whole JSON response ([OpenAPI to CLI mapping](004-openapi-cli-mapping.md)), so it would print `prompt: …` with every other field. How does a contract say that one response field *is* the text form?

## Resolution

> Amended by [The Task graph](051-the-task-graph.md): `x-cli-fence: <language>` next to `x-cli-text` fences the raw output with `--format md` (`at-task graph` prints ```` ```mermaid ````); `--format text` stays bare.

Found while building P1a. Decided by the human.

1. **New operation extension `x-cli-text: <property>`**: with `--format text` or `--format md`, the CLI prints only that top-level property of the response body, raw, followed by a newline when it lacks one. JSON output is unchanged.
2. The contract check rejects an `x-cli-text` that is not a property of the operation's `200` JSON response schema, or that is set on a streaming operation.
3. The generic extensions are now `x-cli-name`, `x-cli-stream` and `x-cli-text`.
