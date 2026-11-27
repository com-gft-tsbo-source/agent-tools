---
name: research
description: Investigate a question against high-trust primary sources and capture the findings as a Research Note through at-doc. Use when the user wants a topic researched, docs or API facts gathered, or reading legwork delegated to a background agent.
---

Spin up a **background agent** to do the research, so you keep working while it reads. Start it with a fresh context window. Pass it the question and, when the research decides a ticket, the ticket's Handle. When your prompt says you are the research agent (wayfinder's research subagent), you already are that background agent: skip spinning one up and do its job below directly.

It works in an agent-tools Workspace and calls `at-doc` from the `PATH` or the Workspace's `dist/bin`, with `AGENT_TOOLS_COMMON_AUTHOR=agent:researcher` set for every call, `at-roadmap` included. If there is no Workspace or no `at-doc`, it says so and stops; it writes no loose Markdown file instead.

Its job:

1. Investigate the question against **primary sources** (official docs, source code, specs, first-party APIs), not a secondary write-up of them. Follow every claim back to the source that owns it.
2. Write the findings as a Research Note. Put `question` (the question in one line) and `sources` (each with `url` or `path` relative to the Workspace root, `title`, and `accessed` as `YYYY-MM-DD`) under `fields` in a JSON file, then run `at-doc create --type research-note --title "…" --body @<file>`, adding `--ref derives-from=<ticket Handle>` when it was given a ticket. Fill in the body of the file it returns along the skeleton's comments: the question with its context, one bullet per finding citing its sources by number (`[1]`), optionally with `(confidence: observed|inferred|hypothesis)`, and the numbered sources.
3. Record the body with `at-doc revise <Handle> --revision <n>`, submit it with `at-doc submit <Handle> --revision <n>`, and report the Handle. Approving the Note is the human's.
