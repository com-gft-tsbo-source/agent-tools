# P6 — The new Tools

**Goal**: the Tools that run Agents and know a Workspace's sources exist with all their features: `prompt-runner`, `workspace` and the `facts` Tool.

Formerly part of P3b, which [Tools first: renumbering the phases after P3](../../roadmap/ticket/TICKET-0138-tools-first-renumbering-the-phases-after.md) split into P4, P5, P6 and P9. Tested with stub AI-CLI adapters and scratch Workspaces, without real Agent Runs; those start in [P9](phase-9-prompts-and-running-agents.md), where Tool changes they show to be needed are allowed. P6 builds on [P5b](phase-5b-reference-native-preflight-pins.md): what it decides about the Preflight Pin is decided on the Pin in `refs` ([Reference-native Preflight Pins](../../roadmap/ticket/TICKET-0149-reference-native-preflight-pins.md)).

**Fixes first**: four open tickets the P4 and P5 reviews and P5b gave to P6, each decided in the Detailing. [Non-ASCII arguments on Windows](../../roadmap/ticket/TICKET-0154-non-ascii-arguments-on-windows.md): `bin/launcher.sh` hands the arguments to the JVM in a NUL-separated UTF-8 file named by an environment variable, since a Windows JVM decodes inline arguments in the ANSI code page and turns a character outside it into `?`; first, because the prompt-runner passes text to the Tools headless. [Answered Blockers and Dialogue Decisions in the Task Prompts](../../roadmap/ticket/TICKET-0146-answered-blockers-in-the-task-prompts.md): a partial `human-answers` in `work-on-task`, `preflight-task` and `dialogue/consult`, before the prompt-runner runs a consulting Run headless ([P5 review](reviews/phase-5-review.md) findings 2, 5 and 13). [A Loop and its Group's defaults](../../roadmap/ticket/TICKET-0147-a-loop-and-its-group-s-defaults.md): a Loop takes them as a Task does and its Instance Tasks inherit the merged block (finding 6). [A Run on at-doc writes](../../roadmap/ticket/TICKET-0141-a-run-on-at-doc-writes.md): `at-doc`'s writes take `--run`, and the Preflight Pin checks a Document's History as it does a ticket's (P4 review finding 3). The errand [Replacement characters from another clone](../../roadmap/ticket/TICKET-0148-replacement-characters-from-another-clon.md) (finding 16) was resolved before the Detailing.

**prompt-runner**: a pluggable AI-CLI adapter (claude first, per [Headless AI CLI invocation](../../roadmap/ticket/TICKET-0003-headless-ai-cli-invocation.md)), the **exec adapter** for top-level Command Tasks per [Sets and iteration](../../roadmap/ticket/TICKET-0012-sets-and-iteration.md) (`at-task`'s shell port keeps Set generators, Loop filters and the Command Tasks a Set calls), Run records in `<ws>/runs/` (`types/run.schema.json`), `release` on abnormal ends; each Stage (Preflight, Execute, Quality check) as its own Run, with the Run outcome `consult` of [P5](phase-5-stages-and-dialogues.md); `at-prompt-runner run --ticket` (agent-driven tickets headless, human-driven ones only on request as an interactive session, [Re-scoping P3 and P5 to the Roadmap](../../roadmap/ticket/TICKET-0061-re-scoping-p3-and-p5-to-the-roadmap.md) item 4), rendering through `at-template render --ticket` of [P4](phase-4-tool-fixes-and-ticket-prompts.md). [prompt-runner and source-inventory in P6](../../roadmap/ticket/TICKET-0155-prompt-runner-and-source-inventory-in-p6.md) resolves the Map's fog on it: the Run record's fields (`stage`, `adapter`, `model`, `session-id`, times, `tokens`, optional `cost-usd`, `ticket`, the status `consult`; exactly one of `task` and `ticket`), no staging of inputs (the Workspace root as working directory, the Prompt on stdin, the access level per role), a wall-clock timeout (`prompt-runner.timeout`, 30 minutes by default, a timeout ending the Run as `failed`), recorded but unenforced tokens and cost, and the adapters `claude` and `stub` configured in `.agent-tools/config.yaml`.

**One next** (per [One next across Tasks and tickets](../../roadmap/ticket/TICKET-0117-one-next-across-tasks-and-tickets.md); [An uninterrupted Task List](../../roadmap/ticket/TICKET-0116-an-uninterrupted-task-list.md), `awaits` and the ticket wait in `at-task` came with P3): `at-prompt-runner next` over both stores (tickets that concern a not-done Task, then a ready Task, then the Map's frontier, then the Map; only showing, exit 0/10/14/11).

**workspace** (`at-workspace`): `init --kind` incl. a Transformation Brief skeleton, an architecture Map with its `target-adr` and `transformation-plan` tickets (naming their templates by name) and a Group `analysis` with one Detail Task, per 0061 item 9; `status`.

**Fact Base** (per [Source inventory facts](../../roadmap/ticket/TICKET-0018-source-inventory-facts.md); [ADR 0005](../../docs/adr/ADR-0005-a-tool-may-expose-several-executables-ea.md)): the full `facts` Tool (`tools/facts/`), exposed as `at-source-inventory`, whose fact format, Scans in `<ws>/facts/`, kind registry and `ingest` of external Extractors are fixed; executable-tag selection in the dispatcher exists since the `doc` Tool. [Scans and build units](../../roadmap/ticket/TICKET-0172-scans-and-build-units.md) settles the scan roots, the exclusions, hashes over bytes, the identity and files of a build unit, `depends-on` with `via` and `ingest` as a new Scan. Operations: `scan`, `ingest`, `status`, `summary`, `prune`, `find` and `kinds` (the last two Agent-usable; `find --format jsonl` feeds Sets). Built-in Facts: `file`, `directory`, `build-unit` (from a built-in manifest catalogue a Workspace can extend), `contains`, `depends-on` between build units of the same Scan. Extractors declare their kinds in `.agent-tools/extractors/<name>.json` (0155 items 8 and 9, [Detailing Extractor declarations and ingest](../../roadmap/ticket/TICKET-0173-detailing-extractor-declarations-and-ing.md)); Extractors made of regex rules wait for [P8](phase-8-analysis-at-scale-tools.md); deterministic narrowing (`search`, ORM mappings, SQL) as Set generators waits for [P8](phase-8-analysis-at-scale-tools.md).

**Impact handling**: no P6 Task depends on the rest of the proposal (I1 to I7); it is charted on the Map during P6, before P7 is detailed, since its work model and orchestration shape the Orchestrator of [P7](phase-7-orchestration-tools.md).

**Detailed** in [Detailing P6](../../roadmap/ticket/TICKET-0156-detailing-p6.md) (the cut, the order, `at-workspace`'s `init` and `status`, the charting of Impact handling), with the decisions in [prompt-runner and source-inventory in P6](../../roadmap/ticket/TICKET-0155-prompt-runner-and-source-inventory-in-p6.md) and the four tickets above.

## Deliverables

Group `p6` (G-0008), each Task depending on the one before, except the charting; its first Task is Detail P6 (T-0110, in `p5b`), its last are the review (T-0134), the closing (T-0135) and Detail P7 (T-0136).

1. **Non-ASCII arguments through the launcher** (T-0121, 0154): the hand-over file in `bin/launcher.sh` and `main`; `bin/launcher.cmd` checked.
2. **Answers of the human in the Task Prompts** (T-0122, 0146): the partial `human-answers`, included by `work-on-task`, `preflight-task` and `dialogue/consult`.
3. **A Loop and its Group's defaults** (T-0123, 0147): Planning applies the defaults to a Loop, expansion copies the merged block.
4. **A Run on `at-doc` writes** (T-0124, 0141): `--run` on `at-doc`'s writes, the Preflight Pin over a Document's History.
5. **prompt-runner core** (T-0125, 0155 items 1, 4, 5, 7): the adapter port, the `claude` and `stub` adapters, the config section, the extended Run record schema.
6. **`at-prompt-runner run --task`** (T-0126, items 1 to 4): each Stage as its own Run, the outcomes, the timeout, `release`, `--run` passed to the Agent Commands.
7. **The exec adapter** (T-0127, item 6): top-level Command Tasks with a Run record.
8. **`at-prompt-runner run --ticket`** (T-0128, item 7): headless for agent-driven tickets, `--interactive` for human-driven ones, a Run record for each.
9. **`at-prompt-runner next`** (T-0129, 0117).
10. **`at-workspace init` and `status`** (T-0130): the new Tool `workspace`.
11. **facts I** (T-0131, 0018 items 1 to 6, 0155 items 8 and 9, 0172): the fact format, the kind registry and Extractor declarations, the Scan storage, `scan` with the built-in Facts.
12. **facts II** (T-0132, 0172 item 7): `ingest`, `status`, `summary`, `prune`, `find`, `kinds`.
13. **Impact handling charted** (T-0133): I1 to I7 as tickets on MAP-0001, placed among the phases.

## Done when

1. A non-ASCII argument (an arrow, a check mark, CJK text) reaches the Tools intact on Windows through the `dist/bin` launchers, shown by an end-to-end test through `at-task log`.
2. `work-on-task`, `preflight-task` and `dialogue/consult` render a Task's answered Blockers and the Decisions of its Dialogues in every later Prompt.
3. A Loop and its Instance Tasks take the Group's defaults, the Loop's own block merged over them field by field.
4. A Task's own Run writing an input Document through `at-doc --run` leaves its Preflight Pin valid; a mixed change makes it stale.
5. `at-prompt-runner run --task` runs every Stage as its own Run with the `stub` adapter, writes a Run record as the extended schema says, enforces the timeout, releases on abnormal ends and records the `consult` outcome; the `claude` adapter builds the documented argv and parses its JSON, tested against recorded output.
6. Top-level Command Tasks run through the exec adapter with a Run record; Sets and Loops still run their commands through `at-task`.
7. `run --ticket` runs an agent-driven ticket headless and a human-driven one only with `--interactive`, each with a Run record.
8. `at-prompt-runner next` follows [One next across Tasks and tickets](../../roadmap/ticket/TICKET-0117-one-next-across-tasks-and-tickets.md), with exits 0, 10, 14 and 11.
9. `at-workspace init` and `status` behave as [Detailing P6](../../roadmap/ticket/TICKET-0156-detailing-p6.md) items 5 and 6 say, on a scratch directory.
10. `at-source-inventory` offers only its tagged operations; `scan`, `ingest`, `status`, `summary`, `prune`, `find` and `kinds` work on a fixture with Maven and npm units, an external Extractor's JSONL is validated against its declaration, and a Set is generated from `find --format jsonl`.
11. `mvn verify` is green; README's Tools table, `CONTEXT.md` and the contracts match the commands and terms.
12. Impact handling (I1 to I7) is charted on MAP-0001 and placed among the phases.

Reviewed as [Reviewing a phase](../../roadmap/ticket/TICKET-0070-reviewing-a-phase.md) decides: a reviewer Task checks these items into `reviews/phase-6-review.md`, the human decides each finding, and a closing Task records the outcome here.
