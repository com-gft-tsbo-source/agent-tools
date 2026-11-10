# P3 — Running Agents: analysis and authoring

**Goal**: run single Agents reproducibly and produce the first analysis documents and specs from a legacy codebase.

**Scope (outline)**: `prompt-runner` (pluggable AI-CLI adapter, **exec adapter** for Command Tasks per [Sets and iteration](tickets/012-sets-and-iteration.md), Run records, `release` on abnormal ends), `workspace` (`init` incl. a Transformation Brief skeleton, `status`), `source-inventory`. First end-to-end check against the Test Project. From here on the framework itself is built with the generic prompts.

**Prompt Templates** (per [Prompt inventory](tickets/009-prompt-inventory.md)): `analyst/system-overview`, `analyst/module-analysis`, `analyst/behaviour-inventory`, `author/target-adr` (given architecture or options + Blocker), `author/component-spec`, `reviewer/review-document`; partials `agent-commands`, `document-conventions`, `blocker-protocol`, `finish-checklist`, `checklists/<document-type>`; schema for the `brief` Document Type.

**To add detail**: resolve [Source inventory facts](tickets/018-source-inventory-facts.md) and the map's fog on prompt-runner, the rest of source-inventory and Test Project setup; apply [Structured Findings](tickets/019-structured-findings.md) to the analyst templates; use findings of [Headless AI CLI invocation](tickets/003-headless-ai-cli.md) and [Prompt inventory](tickets/009-prompt-inventory.md).
