# Research: Headless AI CLI invocation

Ticket: `architecture/roadmap/tickets/003-headless-ai-cli.md` (id 3, `wayfinder:research`)
Date: 2026-11-05. Claude Code version checked locally: **2.1.302**.

## Question

How is the `claude` CLI driven headless from another program (prompt input, print
mode, structured output, exit codes, permissions/tool lists, directory scoping,
sessions, model, token/cost reporting, config isolation, timeouts)? Which of these
have equivalents in OpenAI Codex CLI (`codex exec`) and Gemini CLI, so that the
Java prompt-runner's adapter interface can be generic?

## Sources

| Tag | Source |
|---|---|
| [CC-help] | `claude --help`, v2.1.302, run locally |
| [CC-probe] | Two local probes (trivial Haiku prompt, ~$0.0006; and an invalid model) — see "Observed" below |
| [CC-headless] | https://code.claude.com/docs/en/headless |
| [CC-cli] | https://code.claude.com/docs/en/cli-reference |
| [CX-exec] | https://learn.chatgpt.com/docs/non-interactive-mode (redirect target of developers.openai.com/codex/noninteractive) |
| [CX-ref] | https://learn.chatgpt.com/docs/developer-commands?surface=cli (redirect target of developers.openai.com/codex/cli/reference) |
| [GM-headless] | https://github.com/google-gemini/gemini-cli/blob/main/docs/cli/headless.md |
| [GM-cli] | https://github.com/google-gemini/gemini-cli/blob/main/docs/cli/cli-reference.md |
| [GM-automation] | https://github.com/google-gemini/gemini-cli/blob/main/docs/cli/tutorials/automation.md |
| [GM-settings] | https://geminicli.com/docs/get-started/configuration , https://geminicli.com/docs/cli/session-management |

Neither `codex` nor `gemini` is installed on this machine, so those columns are
documentation-only (not verified by running).

## Claude Code (`claude -p`) in detail

**Print mode / prompt input.** `-p`/`--print` runs non-interactively and exits
[CC-help]. Non-interactive mode reads stdin, so `cat prompt.md | claude -p` works;
stdin and a prompt argument can be combined (`cat log | claude -p "explain"`)
[CC-headless][CC-cli]. Piped stdin is **capped at 10 MB**; over the cap it exits
non-zero with an error — larger inputs should be written to a file and referenced
[CC-headless]. `--input-format stream-json` allows streaming multi-message input
[CC-help]. Caveat: `-p` skips the workspace-trust dialog and silently ignores
invalid settings files [CC-help]; without `--bare` it also runs the project's
hooks and `.mcp.json` servers even in untrusted folders [CC-headless].

**Output formats.** `--output-format text|json|stream-json` (print only) [CC-help].
- `json`: one object with `result` (text), `session_id`, `is_error`, `subtype`,
  `num_turns`, `duration_ms`, `duration_api_ms`, `total_cost_usd`, `usage`
  (input/output/cache tokens), `modelUsage` (per-model tokens and `costUSD`),
  `permission_denials`, `terminal_reason`, `stop_reason`, `api_error_status`
  [CC-probe][CC-headless].
- `--json-schema <schema>` adds a validated `structured_output` field; absent if the
  run did not produce valid structured output — check before use [CC-headless].
- `stream-json`: NDJSON events; first is `system/init` (model, tools, MCP
  servers, plugins, `plugin_errors`, `mcp_server_errors`); `assistant`/`user`
  messages; `system/api_retry`; `permission_denied`; last line is the `result`
  message (same shape as `json`) [CC-headless]. Requires `--verbose`;
  `--include-partial-messages` adds token deltas [CC-headless].

**Exit codes.** 0 on success, non-zero on failure. Invalid flags are reported on
stderr before the run; failures inside the run (e.g. missing auth) are printed as
the result on stdout [CC-headless]. SIGTERM → exit **143**, the in-progress turn is
left unfinished (send SIGINT to end the turn first) [CC-headless].
Observed: invalid model → exit 1, JSON with `is_error: true`,
`terminal_reason: "api_error"`, `api_error_status: 404` — but `subtype: "success"`,
so **use `is_error` / exit code, not `subtype`**, to detect failure [CC-probe].
Unknown flag → exit 1, `error: unknown option` on stderr [CC-probe].

**Permissions and tool lists.**
- `--tools <list>`: restricts which built-in tools *exist* (`""` = none,
  `default` = all) [CC-help].
- `--allowedTools` / `--disallowedTools`: permission rules that auto-approve or
  deny, with rule syntax such as `Bash(git diff *)` (space before `*` matters)
  [CC-headless][CC-help].
- `--permission-mode acceptEdits|auto|bypassPermissions|manual|dontAsk|plan`
  [CC-help]. Since v2.1.302, `-p` starts in Manual mode when nothing sets a mode;
  calls needing approval are then denied unless a hook or
  `--permission-prompt-tool` approves [CC-headless]. `dontAsk` denies anything that
  would prompt (good for locked-down CI) [CC-headless].
- `--permission-prompts none`: nobody answers prompts; denials are reported and
  Claude is told not to retry (v2.1.259+) [CC-headless].
- `--dangerously-skip-permissions` bypasses all checks (sandboxes only) [CC-help].
- `--restricted`: removes code-running tools and WebFetch unless `--tools` names
  them, confines file tools to working dirs, refuses bypass [CC-help].

**Working directory / file scoping.** The process CWD is the project root;
`--add-dir <dirs...>` grants tool access to more directories [CC-help]. Sessions
are stored per project directory; `-c` continues "the most recent conversation in
the current directory" [CC-help]. `-w/--worktree` creates a git worktree per
session [CC-help].

**Sessions.** `-c/--continue`, `-r/--resume <id|name|path-to-.jsonl>`,
`--session-id <uuid>` (caller-chosen ID), `--fork-session`,
`--no-session-persistence` (print only; not saved, not resumable)
[CC-help][CC-headless]. Capture `session_id` from JSON output to resume a specific
run [CC-headless]. On resume, reported cost is the whole conversation's total,
earlier runs included [CC-headless] — the runner must diff, not sum.

**Model.** `--model <alias|full-name>`, `--fallback-model <list>`,
`--effort low|medium|high|xhigh|max` [CC-help]. Actual model(s) used are in
`modelUsage` keys [CC-probe].

**Token/cost reporting.** `total_cost_usd` and per-model `costUSD`, token counts in
`usage`/`modelUsage`; these are client-side estimates, can differ from the bill
[CC-headless]. `--max-budget-usd <amount>` caps spend (print only) [CC-help].

**Settings/config isolation.**
- `--bare`: skips hooks, LSP, plugin sync, auto-memory, CLAUDE.md discovery,
  keychain/OAuth; auth must be `ANTHROPIC_API_KEY` or `apiKeyHelper` via
  `--settings`. Recommended for scripts; "will become the default for `-p` in a
  future release" [CC-help][CC-headless].
- `--setting-sources user,project,local` (subset), `--settings <file|json>`,
  `--mcp-config` + `--strict-mcp-config`, `--agents`, `--plugin-dir`,
  `--system-prompt[-file]`, `--append-system-prompt[-file]`, `--safe-mode`
  [CC-help][CC-cli].

**Limits / timeouts.** `--max-turns <n>` (print only, no limit by default)
[CC-cli]. There is **no wall-clock timeout flag** for the whole run; the caller
must enforce one (and kill with SIGINT then SIGTERM). Related knobs: after the
final turn a `-p` run may wait for background work, capped by
`CLAUDE_CODE_PRINT_BG_WAIT_CEILING_MS` (default 10 min); `MCP_TIMEOUT` (default
30 s) for MCP startup [CC-headless].

## Comparison table

| Concept | Claude Code `claude -p` | Codex `codex exec` | Gemini CLI `gemini -p` |
|---|---|---|---|
| Headless trigger | `-p/--print` [CC-help] | `exec` subcommand [CX-exec] | `-p/--prompt`, or non-TTY [GM-headless] |
| Prompt via stdin | yes; stdin + arg combine; 10 MB cap [CC-headless] | `codex exec -` = stdin is full prompt; omitted arg → reads stdin; arg + stdin → stdin is extra context [CX-exec] | stdin read as context; `-p` text appended to stdin [GM-cli][GM-automation] |
| Plain output | `text` (default) on stdout | final message only on stdout, progress on stderr; `-o <file>` writes last message [CX-exec] | `-o text` (default) [GM-cli] |
| Single JSON result | `--output-format json` (`result`, `session_id`, `is_error`, usage, cost) | none as one object; use `--json` + last events, or `-o` file [CX-exec] | `-o json` → `{response, stats, error?}` [GM-headless] |
| Streaming events | `stream-json` NDJSON (`system/init` … `result`) | `--json` JSONL: `thread.started`, `turn.started/completed/failed`, `item.*`, `error` [CX-exec] | `-o stream-json`: `init`, `message`, `tool_use`, `tool_result`, `error`, `result` [GM-headless] |
| Schema-constrained output | `--json-schema` → `structured_output` | `--output-schema <file>` [CX-ref] | not documented |
| Exit codes | 0 ok / non-zero fail; 143 on SIGTERM; check `is_error` [CC-headless][CC-probe] | not documented beyond non-zero on failure (required MCP failing → error exit) [CX-exec][CX-ref] | 0 ok, 1 general/API error, 42 input error, 53 turn limit [GM-headless] |
| Permission/approval mode | `--permission-mode` (manual, dontAsk, acceptEdits, auto, plan, bypassPermissions); `--permission-prompts none` | `--sandbox read-only` (default) / `workspace-write` / `danger-full-access`; `-a on-request|never` (global); `--approve-for-me`; `--dangerously-bypass-approvals-and-sandbox` [CX-exec][CX-ref] | `--approval-mode default|auto_edit|yolo|plan`; `-s/--sandbox` [GM-cli] |
| Tool allow/deny list | `--tools`, `--allowedTools`, `--disallowedTools` (rule syntax) | no per-tool flag; execpolicy `.rules` files (`--ignore-rules` to skip) [CX-exec] | `--allowed-tools` (deprecated → Policy Engine), `--allowed-mcp-server-names` [GM-cli] |
| Working dir | process CWD | `-C/--cd <path>`; must be a git repo unless `--skip-git-repo-check` [CX-ref][CX-exec] | process CWD |
| Extra dirs | `--add-dir` | `--add-dir` (write access) [CX-ref] | `--include-directories` [GM-cli] |
| Continue / resume | `-c`, `-r <id>`, `--session-id <uuid>`, `--fork-session` | `codex exec resume --last` / `resume <SESSION_ID>`; `exec fork <id>` [CX-ref] | `-r latest` / `-r <index>`, `--list-sessions` [GM-cli] |
| Session ID in output | `session_id` in JSON / init | `thread_id` in `thread.started` [CX-exec] | session ID in `init` event [GM-headless] |
| No persistence | `--no-session-persistence` | `--ephemeral` [CX-exec] | not documented |
| Model | `--model`, `--fallback-model`, `--effort` | `-m/--model`, `--oss --local-provider` [CX-ref] | `-m/--model` (`auto`, `pro`, `flash`, `flash-lite`) [GM-cli] |
| Tokens | `usage`, `modelUsage` | `turn.completed.usage`: `input_tokens`, `cached_input_tokens`, `output_tokens`, `reasoning_output_tokens` [CX-exec] | `stats` (token usage, latency; per-model in stream `result`) [GM-headless] |
| Cost in USD | `total_cost_usd`, per-model `costUSD` (estimate) | **not reported** [CX-exec] | **not reported** (tokens only) [GM-headless] |
| Spend cap | `--max-budget-usd` | none documented | none documented |
| Turn cap | `--max-turns` | none documented | setting `model.maxSessionTurns` (exit 53) [GM-settings][GM-headless] |
| Wall-clock timeout | none — caller enforces | none documented | none documented |
| Config isolation | `--bare`, `--setting-sources`, `--settings`, `--strict-mcp-config`, `--safe-mode` | `--ignore-user-config`, `-p/--profile`, `-c key=value`, `CODEX_HOME` [CX-ref] | `-e/--extensions` subset; system settings path env vars; `~/.gemini` user settings [GM-cli][GM-settings] |
| Headless auth | `ANTHROPIC_API_KEY` (required with `--bare`) or login | `CODEX_API_KEY` or saved auth [CX-exec] | not covered here |
| System prompt | `--system-prompt[-file]`, `--append-system-prompt[-file]` | not a flag (config / `AGENTS.md`) | not a flag (`GEMINI.md`) |

## Generic concepts (common denominator)

All three support: a non-interactive mode; prompt from stdin; a final text answer;
a JSONL event stream with an init/started event carrying a session ID and a final
event carrying token usage; model selection; an approval/sandbox level with a
"read-only / edit / full-auto" spectrum; extra directories; resume by session ID.

Only Claude reports **USD cost**; Codex and Gemini report tokens only, so cost
must be optional (or computed from a price table by the runner). Only Claude has
per-tool allow-lists on the command line; treat tool lists as adapter-specific
extensions. **No CLI offers a wall-clock timeout** — the Java runner must own it
(`Process.waitFor(timeout)`, then `destroy()` / `destroyForcibly()`; for Claude,
SIGTERM yields exit 143 and an unfinished turn).

Single-JSON-result vs stream: Codex lacks a single-object mode, so the adapter
contract should be "parse the event stream (or final object) into one RunResult";
for Claude, `--output-format json` is enough unless live progress is wanted.

## Proposed minimal generic adapter interface (Java 21)

```java
/** One headless invocation of an AI CLI. Immutable input. */
public record RunRequest(
    String prompt,                     // piped to stdin by the runner
    Path workingDirectory,
    List<Path> additionalDirectories,  // --add-dir / --include-directories
    Optional<String> model,
    AccessLevel accessLevel,           // mapped per CLI
    Optional<String> resumeSessionId,  // empty = fresh session
    boolean persistSession,            // false -> --no-session-persistence / --ephemeral
    Optional<Integer> maxTurns,        // ignored (warned) if unsupported
    Optional<BigDecimal> maxBudgetUsd, // ignored (warned) if unsupported
    Duration timeout,                  // enforced by the runner, never by the CLI
    Map<String, String> environment,   // e.g. API keys, isolation env vars
    List<String> extraArgs             // escape hatch for CLI-specific flags (tool lists, --bare ...)
) {}

/** Coarse permission level that every CLI can express. */
public enum AccessLevel {
    READ_ONLY,   // claude: --permission-mode dontAsk (+ no write tools); codex: --sandbox read-only; gemini: --approval-mode default (non-interactive denies)
    EDIT_FILES,  // claude: acceptEdits; codex: --sandbox workspace-write; gemini: auto_edit
    FULL_AUTO    // claude: bypassPermissions / --dangerously-skip-permissions; codex: --dangerously-bypass-approvals-and-sandbox; gemini: yolo
}

public enum RunStatus { SUCCEEDED, FAILED, TIMED_OUT, LIMIT_REACHED }

public record TokenUsage(long input, long output, long cachedInput, long reasoning) {}

public record RunResult(
    RunStatus status,
    int exitCode,
    String finalText,                  // claude .result, codex last agent message, gemini .response
    Optional<String> sessionId,        // claude session_id, codex thread_id, gemini init session id
    Optional<String> modelUsed,
    Optional<TokenUsage> tokens,
    Optional<BigDecimal> costUsd,      // only Claude reports it
    Duration duration,                 // measured by the runner
    Optional<String> errorMessage,
    String rawStdout,                  // kept for the Run record / debugging
    String rawStderr
) {}

/** One implementation per CLI: ClaudeCodeAdapter, CodexAdapter, GeminiAdapter. */
public interface AiCliAdapter {
    String name();
    /** Build argv; stdin will receive request.prompt(). */
    List<String> command(RunRequest request);
    /** Map process outcome to a RunResult (parse JSON / JSONL, exit codes). */
    RunResult interpret(RunRequest request, int exitCode, String stdout, String stderr, Duration elapsed);
    Set<Capability> capabilities();    // COST_USD, MAX_TURNS, BUDGET_CAP, TOOL_ALLOWLIST, STRUCTURED_OUTPUT ...
}
```

The **runner** (not the adapter) owns process launch, writing the prompt to stdin
and closing it, the timeout (`waitFor`, then destroy), wall-clock measurement, and
persisting the Run record. Adapters are then pure functions (argv builder +
output parser), which makes them unit-testable against recorded stdout fixtures.

### Claude Code mapping (recommended default argv)

```
claude -p --output-format json --bare --no-session-persistence
       --model <m> --permission-mode <mode> --permission-prompts none
       [--add-dir d ...] [--max-turns n] [--max-budget-usd x] [--resume id]
```
stdin = prompt. Status: `exitCode == 0 && !is_error` → SUCCEEDED;
`terminal_reason`/`subtype` indicating max turns or budget → LIMIT_REACHED;
otherwise FAILED. Note `--bare` requires `ANTHROPIC_API_KEY` (no subscription
login); if the user runs on a subscription, use `--setting-sources ""` /
`--safe-mode` style isolation instead of `--bare`.

## Open points / not verified

- Codex `codex exec` exit codes and Gemini `stats` sub-field names are not given in
  the official pages read; confirm by running the CLIs (not installed here) before
  writing the parsers.
- Exact Claude `subtype`/`terminal_reason` values for max-turns and budget stops were
  not probed (would cost money); capture fixtures once.
- `--bare` vs subscription auth trade-off needs a decision for the prompt-runner.
- Windows: SIGTERM/SIGINT semantics differ; `Process.destroy()` on Windows is a
  hard kill, so an interrupted Claude turn will be left unfinished.
