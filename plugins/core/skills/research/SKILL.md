---
name: research
description: Investigate a question against high-trust primary sources and capture the findings as a Research Note through at-doc. Use when the user wants a topic researched, docs or API facts gathered, or reading legwork delegated to a background agent.
---

Spin up a **background agent** to do the research, so you keep working while it reads. Start it with a fresh context window. Pass it the question and, when the research decides a ticket, the ticket's Handle. When your prompt says you are the research agent (wayfinder's research subagent), you already are that background agent: skip spinning one up and do its job below directly.

It works in an agent-tools Workspace and calls `at-doc` from the `PATH` or the Workspace's `dist/bin`, with `AGENT_TOOLS_COMMON_AUTHOR=agent:researcher` set for every call, `at-roadmap` included. If there is no Workspace or no `at-doc`, it says so and stops; it writes no loose Markdown file instead.

Its job:

1. Create the Research Note as soon as you have the question, before you know a source: put `question` (the question in one line) under `fields` in a JSON file, then run `at-doc create --type research-note --title "…" --body @<file>`, adding `--ref derives-from=<ticket Handle>` when it was given a ticket.
2. Investigate the question against **primary sources** (official docs, source code, specs, first-party APIs), not a secondary write-up of them. Follow every claim back to the source that owns it. Record each source as you find it: write it to a JSON file (`title`, `accessed` as `YYYY-MM-DD`, and `url` or `path` relative to the Workspace root) and run `at-doc item add <Handle> sources --body @<file> --revision <n>`. It prints the source's `number`; cite the source by it. `item replace <Handle> sources <number>` corrects one; the numbers never shift. The Tool writes the body's `## Sources` from the field; leave it alone.
3. Fill in the body of the Note's file along the skeleton's comments: the question with its context, and one bullet per finding citing its sources by number (`[1]`), optionally with `(confidence: observed|inferred|hypothesis)`.
4. Record the body with `at-doc revise <Handle> --revision <n>`, submit it with `at-doc submit <Handle> --revision <n>` (refused while the Note has no source), and report the Handle. Approving the Note is the human's.
