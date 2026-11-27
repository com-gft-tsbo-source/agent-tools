---
id: TICKET-01M8EGSPYCF1KSTWN9BE9F96DS
handle: TICKET-0048
type: ticket
title: Query, output and graph enhancements in P2
status: resolved
revision: 1
created: 2026-11-27T12:48:31.692735100Z
updated: 2026-11-27T12:48:31.692735100Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY49VVH9Q5KEFKVMPXJ
    rel: depends-on
    handle: TICKET-0017
  - id: TICKET-01M8EGSPY6C5RK4WT7VBPG1XJY
    rel: depends-on
    handle: TICKET-0023
  - id: TICKET-01M8EGSPY6XP6032AV7AVC3RTJ
    rel: depends-on
    handle: TICKET-0024
  - id: TICKET-01M8EGSPY7W7T7PZ83ZPDQT3N6
    rel: depends-on
    handle: TICKET-0025
  - id: TICKET-01M8EGSPYCDXZEZ4DV1XFG14KA
    rel: depends-on
    handle: TICKET-0046
kind: grilling
gist: 'before T-0008, six outline Tasks in `p2`: find-like filter expressions over
  scalar frontmatter fields replacing the filter flags (T-0021), `--format fields:`/`print:`
  (T-0022), `at-task graph` and `at-doc graph` in Mermaid (T-0023, T-0024), `at-review`
  (T-0025, resolves 046), stdin templates and `task.*`/`group.*`/`inputs.*` overrides
  in `at-template render` (T-0026); each detailed in its own ticket.'
resolved: 2026-11-27T12:48:31.612000100Z
---
# Query, output and graph enhancements in P2

## Question

Before the framework's Transformation Brief (T-0008) is written, the human wants a few enhancements to the Tools: filtering by any scalar frontmatter field, selectable output fields and print templates, Mermaid graphs of Tasks and Documents, the `at-review` Executable, and two additions to `at-template render`. How do they fit into the Task List?

## Resolution

Grilled with the human. Settles scope and order only; the rules of each enhancement are settled when its Task is detailed, each in its own ticket. No ADR, no new terms yet.

1. **Scope**: P2 grows by six Tasks in Group `p2`, role `coder`, `review: human`, each created as an outline ("Outline, to be detailed") and detailed with "Detail T-NNNN" before it is worked on:
   - **T-0021** Filter expressions over scalar frontmatter fields, in the manner of GNU `find` (tests combined with and, or, not, parentheses). It **replaces** the existing filter flags (`--status`, `--group`, `--label`, `--where`, `--ref-to`, …) and settles the **field model** the others build on: which fields count as scalar, the virtual fields `title` and `description`, how fields are named.
   - **T-0022** `--format fields:<f>,…` (chosen scalar and virtual fields as a table) and `--format print:<template>` (a Go `text/template` per object over the same fields). depends-on T-0021.
   - **T-0023** `at-task graph`: a Mermaid graph of Tasks, their `depends-on` and their inputs and outputs. depends-on T-0021.
   - **T-0024** `at-doc graph`: a Mermaid graph of Documents and their reference relations (e.g. specs and ADRs). depends-on T-0021.
   - **T-0025** Build `at-review`; detailing it resolves [A review Executable](TICKET-0046-a-review-executable.md). depends-on T-0021, T-0022, so it never carries the old filter flags.
   - **T-0026** `at-template render` reads the template from stdin and overrides `task.*`, `group.*` and `inputs.*` with `key=value` under the full path, applied after `--task` and `--vars` (as `--var` already does for `vars.*`). No dependencies.
2. **Reach**: T-0021 and T-0022 cover every command that returns Tasks, Groups or Documents, in `at-task`, `at-doc`, `at-spec` and later `at-review`. `at-template` and `at-hello` stay out. Each Detail step names the exact commands (e.g. whether `show` gets `fields:`).
3. **Order**: T-0008 depends on T-0021 to T-0026. This dependency only fixes the order the human wants; the Brief does not need them technically. T-0010 (P2 review) depends on them too, so the review covers them. T-0014, T-0019 and T-0020 are unaffected.
4. **`at-review` in P2**: [A review Executable](TICKET-0046-a-review-executable.md) is decided in P2 when T-0025 is detailed, by the human's choice, not after the evidence of P3's reviewer Prompt Template it asked for.
5. **"Process T-NNNN"** is an alias of "Work on T-NNNN" in `CLAUDE.md`.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/048-query-output-and-graph-enhancements.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.612000100Z r1 agent:author — imported
