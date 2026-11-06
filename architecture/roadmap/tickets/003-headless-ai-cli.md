---
id: 3
title: Headless AI CLI invocation
labels: [wayfinder:research]
status: closed
assignee:
blocked_by: []
---

## Question

How is the `claude` CLI driven headless from another program: prompt via stdin vs argument, print mode, structured output formats (JSON/stream-JSON), exit codes, permission and tool allow-listing, working directory and file access scoping, session/continuation, model selection, token/cost reporting? Which of these concepts have equivalents in other AI CLIs (codex, gemini), so the prompt-runner's adapter interface can be shaped generically?

## Resolution

Findings: branch `research/headless-ai-cli`, file `research/headless-ai-cli.md` (local only; push pending SSH auth).

- `claude -p` + stdin, `--output-format json` → single object with `result`, `session_id`, `is_error`, `usage`, `total_cost_usd`. Detect failure via exit code **and** `is_error` (not `subtype`).
- Headless permissions: `--permission-mode`, `--tools`, `--allowedTools`/`--disallowedTools`; scoping via cwd + `--add-dir`; isolation via `--setting-sources`/`--settings`/`--strict-mcp-config` (`--bare` needs an API key).
- No CLI (claude, codex, gemini) has a wall-clock timeout → prompt-runner enforces it. Only claude reports USD cost; resumed sessions report cumulative cost.
- Proposed generic shape: `AiCliAdapter` (build command, parse output; no process handling), `RunRequest` (prompt, cwd, extra dirs, model, `AccessLevel` READ_ONLY|EDIT_FILES|FULL_AUTO, resume id, limits, timeout), `RunResult` (status, exit code, text, session id, tokens, optional cost, duration, raw streams), plus a capability set. The runner owns stdin, timeout and the Run record.
- Unverified: codex/gemini (docs only), codex exit codes, claude result values on max-turns/budget stops.
