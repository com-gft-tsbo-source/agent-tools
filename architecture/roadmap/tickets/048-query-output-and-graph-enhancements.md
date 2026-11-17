---
id: 048
title: Query, output and graph enhancements in P2
labels: [wayfinder:grilling]
status: closed
assignee: Thomas Brunko
blocked_by: [17, 23, 24, 25, 46]
---

## Question

Before the framework's Transformation Brief (T-0008) is written, the human wants a few enhancements to the Tools: filtering by any scalar frontmatter field, selectable output fields and print templates, Mermaid graphs of Tasks and Documents, the `at-review` Executable, and two additions to `at-template render`. How do they fit into the Task List?

## Resolution

Grilled with the human. Settles scope and order only; the rules of each enhancement are settled when its Task is detailed, each in its own ticket. No ADR, no new terms yet.

1. **Scope**: P2 grows by six Tasks in Group `p2`, role `coder`, `review: human`, each created as an outline ("Outline, to be detailed") and detailed with "Detail T-NNNN" before it is worked on:
   - **T-0021** Filter expressions over scalar frontmatter fields, in the manner of GNU `find` (tests combined with and, or, not, parentheses). It **replaces** the existing filter flags (`--status`, `--group`, `--label`, `--where`, `--ref-to`, …) and settles the **field model** the others build on: which fields count as scalar, the virtual fields `title` and `description`, how fields are named.
   - **T-0022** `--format fields:<f>,…` (chosen scalar and virtual fields as a table) and `--format print:<template>` (a Go `text/template` per object over the same fields). depends-on T-0021.
   - **T-0023** `at-task graph`: a Mermaid graph of Tasks, their `depends-on` and their inputs and outputs. depends-on T-0021.
   - **T-0024** `at-doc graph`: a Mermaid graph of Documents and their reference relations (e.g. specs and ADRs). depends-on T-0021.
   - **T-0025** Build `at-review`; detailing it resolves [A review Executable](046-a-review-executable.md). depends-on T-0021, T-0022, so it never carries the old filter flags.
   - **T-0026** `at-template render` reads the template from stdin and overrides `task.*`, `group.*` and `inputs.*` with `key=value` under the full path, applied after `--task` and `--vars` (as `--var` already does for `vars.*`). No dependencies.
2. **Reach**: T-0021 and T-0022 cover every command that returns Tasks, Groups or Documents, in `at-task`, `at-doc`, `at-spec` and later `at-review`. `at-template` and `at-hello` stay out. Each Detail step names the exact commands (e.g. whether `show` gets `fields:`).
3. **Order**: T-0008 depends on T-0021 to T-0026. This dependency only fixes the order the human wants; the Brief does not need them technically. T-0010 (P2 review) depends on them too, so the review covers them. T-0014, T-0019 and T-0020 are unaffected.
4. **`at-review` in P2**: [A review Executable](046-a-review-executable.md) is decided in P2 when T-0025 is detailed, by the human's choice, not after the evidence of P3's reviewer Prompt Template it asked for.
5. **"Process T-NNNN"** is an alias of "Work on T-NNNN" in `CLAUDE.md`.
