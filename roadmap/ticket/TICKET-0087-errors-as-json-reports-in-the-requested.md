---
id: TICKET-01M8EGSPYGRS2ZVCDREM4AHPBP
handle: TICKET-0087
type: ticket
title: Errors as JSON, reports in the requested format
status: resolved
revision: 1
created: 2026-11-27T12:48:31.696523900Z
updated: 2026-11-27T12:48:31.696523900Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY114FAAGFYNH0W3WTX
    rel: depends-on
    handle: TICKET-0005
  - id: TICKET-01M8EGSPY7249KFFQG432YJ9MK
    rel: depends-on
    handle: TICKET-0029
  - id: TICKET-01M8EGSPY114FAAGFYNH0W3WTX
    rel: amends
    handle: TICKET-0005
  - id: TICKET-01M8EGSPY7249KFFQG432YJ9MK
    rel: amends
    handle: TICKET-0029
kind: grilling
gist: an error is a problem, JSON on stderr in every format; a requested report (`lint`,
  `validate`) is the response in the requested format, also with exit 5; T-0055 in
  `p2b` after T-0052–T-0054.
resolved: 2026-11-27T12:48:31.622344600Z
---
# Errors as JSON, reports in the requested format

## Question

Working on T-0052 showed that [Detailing the review submit Pin check](TICKET-0086-detailing-the-review-submit-pin-check.md) promised a `--format md` rendering of a refusal: `common`'s `Cli` prints every problem as JSON on stderr, whatever the format. [Checking Documents](TICKET-0029-checking-documents.md) (item 5) left the same gap open for `lint` and `validate`: with errors (exit 5) their issues come inside the problem, so `--format md` shows the issue table only when there are none. Should errors be rendered by format, and what about the issues a `lint` was asked for?

## Resolution

Decided by the human on 2026-11-24 while T-0052 was blocked. Amends [CLI conventions](TICKET-0005-cli-conventions.md) (output and errors) and [Checking Documents](TICKET-0029-checking-documents.md) (item 5: the known gap is closed). No new term, no ADR.

1. **An error is a problem**: a refused or failed command prints RFC 9457 problem details as JSON on stderr, in every `--format`. Its extension fields (e.g. the `history` of a stale Pin) carry what a reader needs; no format renders them otherwise.
2. **A requested report is the response**: a command whose job is to report findings (`lint`, `validate`, and later commands like them) prints its report on stdout in the requested format, also when its findings set a non-zero exit (`lint`'s 5 with errors). The exit code tells the outcome; the report stays the output.
3. **Built as its own Task**, T-0055 in Group `p2b` after T-0052 to T-0054: `common` gets a result that carries a body with a non-zero exit, and every `lint` and `validate` of `at-doc`, `at-spec`, `at-review`, `at-task` and `at-template` moves its issues from the problem into that response, their in-process callers (such as `at-task finish` reading `at-doc lint`) included. Detailed before it is worked on.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/087-errors-as-json-reports-in-the-requested-format.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.622344600Z r1 agent:author — imported
