# Vision

> Status: the Map of this repository's Roadmap was reopened on 2026-11-10 for four tickets on extension points (frontmatter and references, Document queries, source inventory facts, structured Findings) and closed again the same day with all four resolved; reopened and closed again on 2026-11-12 to detail P2 ([Spec/ADR tool and document store](../roadmap/ticket/TICKET-0023-spec-adr-tool-and-document-store.md)); see [MAP-0001](../roadmap/map/MAP-0001-roadmap-of-agent-tools.md). P0 is done and reviewed; P1 (P1a and P1b) is done; from P2 on, the work is tracked as Tasks in the repo's own Workspace. Vocabulary: [CONTEXT.md](../CONTEXT.md). Decisions that are hard to reverse: [docs/adr/](../docs/adr/).

## Goal

A small, self-built agentic framework for **source-code Transformations**. Above all it migrates legacy code to a modern, re-architected codebase, with humans in the loop at every decisive step. The Transformation Plan is developed and refined together with them. How much the work on its Tasks and Groups involves them is their choice, the **Interaction Mode**, from every question to none ([Interaction Modes](../roadmap/ticket/TICKET-0183-interaction-modes.md)).

## Transformations

| Kind | From → to | Example |
|---|---|---|
| `migration` | existing source code → re-architected codebase | Test Project: Rust CLI → Python 3.13 |
| `creation` | nothing → new product | this framework, built with its own Tools |
| `documentation` | existing source code → documentation only | Test Project: its documentation then feeds a separate Creation |

These three **Project Kinds** are shipped. Everything specific to a kind is in the kind's directory, its **Seed File** and its Prompt Templates, and no Tool knows a kind by name, so a user can add a kind of their own to their Workspace ([Project Kinds as directories](../roadmap/ticket/TICKET-0209-project-kinds-as-directories.md), built in P8c).

Each Transformation lives in its own **Workspace**, whose config names its kind. It starts from a human-authored **Transformation Brief** (goals, constraints, target stack, whether the target architecture is given or still to be proposed). The **Transformation Plan** derived from it is organised into **Groups**.

## Actors

| Actor | Kind | Job |
|---|---|---|
| Orchestrator | Agent | Makes the judgement calls of a Transformation, from P11 on: plan the next Group or revise the plan; retry a failed Run or raise a Blocker; a Stop Summary in its own words in place of the template's. The headless loop itself is driven by a Tool, `at-prompt-runner loop` ([The loop of at-prompt-runner](../roadmap/ticket/TICKET-0197-the-loop-of-at-prompt-runner.md)). |
| Meta-Agent | Agent | Plans: drafts the Transformation Plan with the human on a Roadmap ticket (approved through Review) and derives the Tasks of each Group in its Detail Task. |
| Analyst-Agent | Agent | Reads Legacy Source and produces analyses. |
| Author-Agent | Agent | Writes ADRs (incl. target-architecture options) and specs. |
| Coder-Agent | Agent | Produces Target Source. |
| Review-Agent | Agent | Checks other Agents' output and writes Review Reports. |
| Human | — | Writes the Brief, owns decisions, answers Blockers, approves Reviews, owns the Template Search Path, grants Parallel Mode. |

An **Agent** is one AI-CLI invocation on a rendered Prompt. A **Tool** is a deterministic Java CLI program without AI. Low-level work is always done by Tools, and anything that can be decided deterministically is decided by a Tool, not by an Agent.

## How it runs

1. The human writes the Brief. Analysts analyse the Legacy Source (if any).
2. On a ticket of the architecture Map, the target architecture is documented in an ADR, or proposed as options the human chooses from in a grilling session. The human approves it.
3. On the next ticket, the Meta-Agent drafts the Transformation Plan with the human, who approves it through Review ([Re-scoping P3 and P5 to the Roadmap](../roadmap/ticket/TICKET-0061-re-scoping-p3-and-p5-to-the-roadmap.md)).
4. Per Group, a Detail Task has the Meta-Agent derive the Tasks, with the human or, in the Interaction Mode `automatic`, without them; Authors, Coders and Reviewers work through them.
5. `at-prompt-runner loop` works through the Transformation **headless**, a Tool without AI. Each step takes what `at-prompt-runner next` hands out, the one next item over the Task List and the Roadmap, a **Ready Task** in **Planned Order** first, and has it rendered (`at-template render`) and run by an Agent. From P11 on the loop calls the Orchestrator for its judgement calls.
6. **Stop the line**: an open Blocker halts processing (exit 10) until the human has triaged it; a Blocker naming an open ticket then leaves only the Tasks the human sets to await that ticket waiting, and the rest go on ([ADR 0010](../docs/adr/ADR-0010-a-single-open-blocker-stops-all-processi.md)). The loop writes a Stop Summary from a template, the human answers and starts the loop again. When nothing is left, the loop exits 11.
7. Agents run **sequentially**. Several run at once only when the human explicitly grants Parallel Mode.

## Tools

`at-task` · `at-template` · `at-spec` · `at-doc` · `at-review` · `at-prompt-runner` · `at-workspace` · `at-source-inventory` (P6) and `at-facts` (P8), both executables of the one `facts` Tool. Jobs and layout: [README.md](README.md).

## Design principles

- **Local and self-built** over third-party applications.
- **Java OpenJDK 21**, JDK out of the box. External modules only via the **Whitelist** (snakeyaml-engine, commonmark, gson). Build: Maven + JUnit 5, with the enforcer guarding the Whitelist.
- **GNU motto**: each Tool does one thing, well and comprehensively. Tools are separate programs sharing a `common` module; a Tool may expose several executables, each a tag-selected subset of its contract ([ADR 0005](../docs/adr/ADR-0005-a-tool-may-expose-several-executables-ea.md)).
- **Readable by default**: `--format md` is the readable output of every Tool (tables, sections), derived generically from the JSON response, so no Tool writes formatting code ([Readable Markdown output](../roadmap/ticket/TICKET-0025-readable-markdown-output.md)).
- **Whole lists unless limited**: a command that returns a list returns all of it; `--limit <n>` caps it, and only then `--offset <m>` skips the first `m` elements ([Limiting list output](../roadmap/ticket/TICKET-0027-limiting-list-output.md)).
- **Named after the task**: an Executable is named after the task it serves (you write specs with `at-spec`, documentation with `at-doc`). It offers only the operations that task needs, enforces that context's consistency and refuses work belonging to another Executable, even when both share one Tool and one store ([Spec/ADR tool and document store](../roadmap/ticket/TICKET-0023-spec-adr-tool-and-document-store.md)). A split pays off when it makes the toolset more expressive: vocabulary of its own (commands, flags, checks), not renamed commands. Agents use the generic Executable (`at-doc`); humans get **Frontends** over subsets of it (`at-spec`, `at-review`), and every check that matters is a rule of the type, so both paths agree ([Expressive Executables for humans](../roadmap/ticket/TICKET-0054-expressive-executables-for-humans.md)).
- **Facts are not Documents**: Tools extract Facts (entities and relations) from source code into immutable, hashed Scans in `<ws>/facts/`, with deterministic ids and the Evidence Anchor location syntax, so Documents can cite them and drift shows without git ([Source inventory facts](../roadmap/ticket/TICKET-0018-source-inventory-facts.md)).
- **Clean Architecture** in every Tool: core (domain + use cases) → ports → adapters.
- **API-first**: each Tool has an OpenAPI contract. The CLI is **derived at runtime** from it by a generic dispatcher ([ADR 0002](../docs/adr/ADR-0002-tool-clis-are-derived-at-runtime-from-th.md)). HTTP API and MCP follow from the same contract.
- **Agent-friendly CLIs**: executables prefixed `at-`; JSON on stdout, RFC 9457 errors on stderr, and a fixed exit-code table that tells "waiting for the human" (10) from "done" (11) ([CLI conventions](../roadmap/ticket/TICKET-0005-cli-conventions.md)).
- **Agent Commands**: Agents get dedicated operations that each answer exactly one question (`next`, `ready`, `start`, `log`, `finish`, `render`, …), marked `x-agent: true`. Prompt Templates may use only those; general commands are for humans.
- **Outputs are a contract**: a Task's outputs name what it promises, the files and Documents a person or a follow-up Task relies on (roadmaps, tickets, ports, guides, Findings). They are its success test and its contract with what comes after, not a list of everything it touches ([Outputs as a contract](../roadmap/ticket/TICKET-0041-outputs-as-a-contract.md)).
- **State changes only through transitions**: Task states change only via dedicated commands that enforce their rules (output checks, rework limit); "ready" and "blocked" are derived, never stored ([Task model](../roadmap/ticket/TICKET-0007-task-model.md)).
- **Generic prompts, project-specific Brief**: one Prompt Template per role × step, with inputs named by role; a template for one Project Kind only is in that kind's directory. Templates are independent of any codebase; everything project-specific lives in the Brief ([Prompt inventory](../roadmap/ticket/TICKET-0009-prompt-inventory.md)).
- **One small template language, secure by construction**: Prompt Templates and Task, Set and Loop definitions all use Go `text/template`, implemented completely in-house. Templates can call only functions we register, and most decisions still live in Tools and the Meta-Agent ([ADR 0004](../docs/adr/ADR-0004-go-text-template-as-the-single-template.md)). Templates are found via a Workspace-specific **Template Search Path** keyed by Project Kind, Task group and role ([Template tool syntax and features](../roadmap/ticket/TICKET-0008-template-tool-syntax-and-features.md)).
- **Plain files as storage**: Documents (incl. Tasks) are Markdown with frontmatter carrying a `revision` for optimistic concurrency. Each Tool owns a JSON index that is only a rebuildable cache.
- **Strict but extensible Documents**: type schemas reject unknown fields, yet built-in types can be extended (never altered) by Type Extensions, relation kinds can be declared per type, and any Document can anchor its claims in source code through hashed Evidence Anchors that `lint` reports when stale ([Extensible frontmatter and references](../roadmap/ticket/TICKET-0016-extensible-frontmatter-and-references.md)).
- **Cheap to interrupt**: a Run that ends abnormally releases its Task. Aborted Runs (credits, machine) cost no attempt, failed Runs count towards a limit that raises a Blocker, and expired Leases clean up stale Tasks without a daemon. Tasks naming the same output never run at the same time ([Recovering from aborted Runs](../roadmap/ticket/TICKET-0013-recovering-from-aborted-runs.md)).
- **Large inputs in small Tasks**: Sets (static, positional or dynamic lists from a command, a Task, a template or inline values) and nestable Loops expand into many small Instance Tasks, whose Findings are combined by reduce Tasks. Findings carry keyed, schema-checked claims of a declared Finding Kind, so a Tool can merge them without an Agent ([Structured Findings](../roadmap/ticket/TICKET-0019-structured-findings.md)). Every shell command is allowed — an accepted risk, made traceable through a Run record (Command Tasks) or the History (the commands of Sets and Loops) ([Sets and iteration](../roadmap/ticket/TICKET-0012-sets-and-iteration.md), [Run records for the commands of Sets and Loops](../roadmap/ticket/TICKET-0181-run-records-for-the-commands-of-sets-and.md)).
- **Two identities**: an internal Document ID (`SPEC-<ULID>`) that never changes, and a short Handle (`SPEC-0007`) that humans and Agents use ([ADR 0001](../docs/adr/ADR-0001-two-identities-per-document-internal-doc.md)).
- **Approved means frozen**: approved Documents are never edited, only superseded, so every piece of code can be traced to exactly the spec it was built from.
- **No git in the product**: the framework never uses git for its operation (development of the framework uses git normally).

## Build strategy

**Self-hosting**: `at-task` and `at-template` come first. From the end of P1, the framework's own work is tracked as Tasks in its own `creation` Workspace (the repo root). From P2, its ADRs and specs live in `docs/`. From P9, it is built with the same generic prompts it ships ([Self-hosting Workspace](../roadmap/ticket/TICKET-0010-self-hosting-workspace.md)).

| Phase | Content | Status |
|---|---|---|
| [P0](roadmap/phase-0-foundation.md) | Foundation: build, Whitelist, `common` (Documents I/O, contract loader + checks, CLI dispatcher, conventions), launchers, `dist/` — separate for human review | done (reviewed 2026-11-11) |
| [P1](roadmap/phase-1-task-and-template.md) | Go template engine, Document handling in `common`; `at-task` (Groups, Sets, Loops, recovery) + `at-template`; handover to self-hosting; split into [P1a](roadmap/phase-1a-task-core-and-template.md) (engine, Documents, `at-task` core, `at-template`) and [P1b](roadmap/phase-1b-sets-loops-recovery.md) (Sets, Loops, recovery) | done (P1a and P1b reviewed 2026-11-11); handed over to self-hosting |
| [P2](roadmap/phase-2-specs-and-documents.md) | `doc` Tool with `at-doc` (every Document, store-wide queries and checks) and the Frontends `at-spec` (specs, ADRs) and `at-review` (Review Reports); framework Brief + Transformation Plan | done (reviewed 2026-11-20); tracked as Tasks (Group `p2`) |
| [P2b](roadmap/phase-2b-roadmap.md) | `roadmap` Tool with `at-roadmap` (Maps and decision tickets in their own store), `at-wayfinder` import, shared machinery in `common`, the adapted upstream skills in `agent-tools-core`; this repository's Roadmap migrated into the store | done (reviewed 2026-12-01); tracked as Tasks (Group `p2b`) |
| [P3](roadmap/phase-3-preflight-and-waits.md) | Preflight for every Task, re-run when its preconditions change; machine-readable History; a Task waits on its own while a ticket that concerns it is undecided | done (reviewed 2026-12-03); tracked as Tasks (Group `p3`) |
| [P4](roadmap/phase-4-tool-fixes-and-ticket-prompts.md) | Tool fixes from the P2b and P3 reviews and small tickets; `at-template render --ticket`; the Transformation Plan superseded for the new phase list | done (reviewed 2026-12-06); tracked as Tasks (Group `p4`) |
| [P5](roadmap/phase-5-stages-and-dialogues.md) | Quality check and Dialogues in `at-task` | done (reviewed 2026-12-08); tracked as Tasks (Group `p5`) |
| [P5b](roadmap/phase-5b-reference-native-preflight-pins.md) | The Preflight Pin moved into `refs` (Pin Context `preflight`, Materialized References, Preflight Validation Record) without a change of behaviour; `at-migrate preflight-pins` converts the existing Tasks | done (reviewed 2026-12-10); tracked as Tasks (Group `p5b`) |
| [P6](roadmap/phase-6-the-new-tools.md) | `at-prompt-runner` (adapters, Run records, `run --ticket`, `next` over both stores), `at-workspace`, `facts` Tool as `at-source-inventory`; first the fixes for non-ASCII arguments, the human's answers in the Prompts, a Loop's Group defaults and Runs on `at-doc` writes | done (reviewed 2026-12-29); tracked as Tasks (Group `p6`) |
| [P6b](roadmap/phase-6b-interaction-modes.md) | Interaction Modes: how much the work on Tasks and Groups involves the human, set in the config, for a Group or for a Task; the skill `detailing`; who made each decision | done (reviewed 2026-12-30); tracked as Tasks (Group `p6b`) |
| [P7](roadmap/phase-7-orchestration-tools.md) | `at-prompt-runner loop` over both stores with its stops, limits and Stop Summary, the review Run, Parallel Mode; first the fixes a headless loop needs (launchers, inputs recorded at `start`, review reports) | done (reviewed 2026-12-31); tracked as Tasks (Group `p7`) |
| [P8](roadmap/phase-8-analysis-at-scale-tools.md) | Analysis-at-scale Tools: Extractors, chunks and `at-facts`, `at-reflexion`, model and mapping Document Types, merging Findings, repeating Loops, scope and token batching | detailed; tracked as Tasks (Group `p8`) |
| [P8b](roadmap/phase-8b-impact-tools.md) | Impact Tools: a relationship graph across the stores, recorded changes, the calculation of what a change may reach, the Impact Document | outline |
| [P8c](roadmap/phase-8c-project-kinds.md) | Project Kinds: everything specific to a kind in its directory, `init` from a Seed File, kinds of the user's own | outline |
| [P9](roadmap/phase-9-prompts-and-running-agents.md) | Prompt Templates, partials and skills; the first Agents running for real; end-to-end check against the Test Project | outline |
| [P10](roadmap/phase-10-coding-and-review.md) | coder, acceptance-spec and review-code prompts | outline |
| [P11](roadmap/phase-11-orchestration-and-planning.md) | the Orchestrator's judgement-call prompts, running for real | outline |
| [P12](roadmap/phase-12-analysis-at-scale.md) | Analysis at scale: evidence-backed technical and business models for large legacy codebases, review at scale, second Test Project | outline |
| [P13](roadmap/phase-13-api-and-mcp.md) | HTTP API and MCP adapters from the same contracts | outline |

Tools first: P4 to P8c build the CLI Tools with their features, P9 on the prompts and real Agent Runs; the phases after P3 were renumbered by [Tools first: renumbering the phases after P3](../roadmap/ticket/TICKET-0138-tools-first-renumbering-the-phases-after.md), which maps the old numbers to the new. P5b was inserted after P5 by [Reference-native Preflight Pins](../roadmap/ticket/TICKET-0149-reference-native-preflight-pins.md), as P2b was, without renumbering; P6b was inserted after P6 by [Interaction Modes](../roadmap/ticket/TICKET-0183-interaction-modes.md); P8b was inserted after P8 by the charting of Impact handling (T-0133). P8c was inserted after P8b by [Project Kinds as directories](../roadmap/ticket/TICKET-0209-project-kinds-as-directories.md). Phases P4–P13 are detailed as their turn comes, from the open areas listed in the map's "Not yet specified" section.

## Test Project

`minijinja-cli` is used **only** to exercise the framework end to end: as a Migration (Rust → Python 3.13), and as a Documentation Transformation whose approved Documents then feed a separate Creation. Nothing specific to it enters framework design, prompts or Tools.
