---
id: 025
title: Readable Markdown output
labels: [wayfinder:grilling]
status: closed
assignee: agent:meta
blocked_by: []
---

## Question

What should `--format md` look like, now that responses nest (e.g. `at-task list` returns Tasks under their Groups) and the generic renderer showed them only as nested bullet lists?

## Resolution

> Amended by [Commands per Executable and multi-line fields](026-commands-per-executable-and-multi-line-fields.md): a field of an object holding text with line breaks gets a heading of its own and is printed raw, instead of a `<br>` cell in the `field | value` table; cells of tables built from lists keep `<br>`.

Decided by the human. Amends [CLI conventions](005-cli-conventions.md). No new term, no ADR.

1. **Principle**: `--format md` is the readable output of every Tool that supports `--format`; `json` stays the machine format, `text` the plain one.
2. **Still generic**: the dispatcher's renderer derives it from the JSON response; no Tool writes formatting code. A Tool shapes its response so that it reads well.
3. **Rules**:
   - Every table is **padded**: each column is filled with spaces to its widest cell (the rule row with `-`), so the Markdown lines up in a terminal as well as rendered.
   - A list of objects whose values fit in a cell is a **table**. Cells join lists with `, `, show small objects as `key: value, …`, escape `|` and turn newlines into `<br>`.
   - A list of objects that carry more than cells becomes **sections**: a heading from the object's scalar fields joined by ` · `, then its other fields, each rendered by the same rules.
   - An **object** shows its scalar fields as a `field | value` table, then one heading per other field: small objects as a bullet list, the rest by the same rules.
   - A list of identifiers (scalars without whitespace, e.g. Handles in `depends-on`, labels) stays on one line, comma-separated: in a cell, in an object's field table, and in `--format text` (`depends-on: T-0001, T-0002`). Other lists stay bullet lists.
   - A wrapper object with a single non-scalar field (e.g. `{groups: […]}`) shows only its value. Empty lists and objects print `_none_`.
