---
id: TICKET-01M8EGSPXZ98JQT143B6GH3JCA
handle: TICKET-0003
type: ticket
title: Headless AI CLI invocation
status: resolved
revision: 1
created: 2026-11-27T12:48:31.681243100Z
updated: 2026-11-27T12:48:31.681243100Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: research
gist: '`claude -p` + JSON output is runner-friendly; runner must own timeouts and
  check `is_error`; generic `AiCliAdapter`/`RunRequest`/`RunResult` shape proposed.'
resolved: 2026-11-27T12:48:31.599930000Z
---
# Headless AI CLI invocation

## Question

How is the `claude` CLI driven headless from another program: prompt via stdin vs argument, print mode, structured output formats (JSON/stream-JSON), exit codes, permission and tool allow-listing, working directory and file access scoping, session/continuation, model selection, token/cost reporting? Which of these concepts have equivalents in other AI CLIs (codex, gemini), so the prompt-runner's adapter interface can be shaped generically?

## Resolution

Findings: branch `research/headless-ai-cli`, file `research/headless-ai-cli.md` (local only; push pending SSH auth).

- `claude -p` + stdin, `--output-format json` → single object with `result`, `session_id`, `is_error`, `usage`, `total_cost_usd`. Detect failure via exit code **and** `is_error` (not `subtype`).
- Headless permissions: `--permission-mode`, `--tools`, `--allowedTools`/`--disallowedTools`; scoping via cwd + `--add-dir`; isolation via `--setting-sources`/`--settings`/`--strict-mcp-config` (`--bare` needs an API key).
- No CLI (claude, codex, gemini) has a wall-clock timeout → prompt-runner enforces it. Only claude reports USD cost; resumed sessions report cumulative cost.
- Proposed generic shape: `AiCliAdapter` (build command, parse output; no process handling), `RunRequest` (prompt, cwd, extra dirs, model, `AccessLevel` READ_ONLY|EDIT_FILES|FULL_AUTO, resume id, limits, timeout), `RunResult` (status, exit code, text, session id, tokens, optional cost, duration, raw streams), plus a capability set. The runner owns stdin, timeout and the Run record.
- Unverified: codex/gemini (docs only), codex exit codes, claude result values on max-turns/budget stops.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/003-headless-ai-cli.md
- 2026-11-27T12:48:31.599930000Z r1 agent:author — imported
