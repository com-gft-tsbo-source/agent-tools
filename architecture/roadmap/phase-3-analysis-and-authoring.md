# P3 — Running Agents: analysis and authoring

**Goal**: run single Agents reproducibly and produce the first analysis documents and specs from a legacy codebase.

**Scope (outline)**: `prompt-runner` (pluggable AI-CLI adapter, **exec adapter** for Command Tasks per [Sets and iteration](tickets/012-sets-and-iteration.md), Run records, `release` on abnormal ends), `workspace` (`init` incl. a Transformation Brief skeleton, `status`), the `facts` Tool exposed as `at-source-inventory` (per [Source inventory facts](tickets/018-source-inventory-facts.md); [ADR 0005](../adr/0005-tool-with-several-executables.md)). First end-to-end check against the Test Project. From here on the framework itself is built with the generic prompts.

**Prompt Templates** (per [Prompt inventory](tickets/009-prompt-inventory.md)): `analyst/system-overview`, `analyst/module-analysis`, `analyst/behaviour-inventory`, `author/target-adr` (given architecture or options + Blocker), `author/component-spec`, `reviewer/review-document`; partials `agent-commands`, `document-conventions`, `blocker-protocol`, `finish-checklist`, `checklists/<document-type>`; schema for the `brief` Document Type.

**Fact Base** (per [Source inventory facts](tickets/018-source-inventory-facts.md)): the full `facts` Tool (`tools/facts/`), whose fact format, Scans in `<ws>/facts/`, kind registry and `ingest` of external Extractors are fixed now; executable-tag selection in the dispatcher. `at-source-inventory` operations: `scan`, `ingest`, `status`, `summary`, `prune`, `find` and `kinds` (the last two Agent-usable; `find --format jsonl` feeds Sets). Built-in Facts: `file`, `directory`, `build-unit` (generic manifest catalogue), `contains`, `depends-on` between build units.

**To add detail**: resolve the map's fog on prompt-runner, the rest of source-inventory (deterministic narrowing) and Test Project setup; define the Finding Kinds the analyst templates output, per [Structured Findings](tickets/019-structured-findings.md); use findings of [Headless AI CLI invocation](tickets/003-headless-ai-cli.md) and [Prompt inventory](tickets/009-prompt-inventory.md).
