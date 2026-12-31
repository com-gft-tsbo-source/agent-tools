---
id: PLAN-01MB697C6F2X7BF9C3125E52H7
handle: PLAN-0006
type: transformation-plan
title: agent-tools framework
status: approved
revision: 4
content-revision: 2
created: 2026-12-31T14:49:20.849292189Z
updated: 2026-12-31T14:53:31.540491091Z
author: human:brunko
refs:
  - id: T-01MB139ZSCECG87XJCR7PRGFQ0
    rel: derives-from
    handle: T-0149
  - id: BRIEF-01M7TEXK78576S0SYSPDD14AAH
    rel: depends-on
    name: brief
    handle: BRIEF-0001
  - id: PLAN-01MB44YQRVJ3ST8PNNR68KYSBD
    rel: supersedes
    handle: PLAN-0005
submitted:
  by: agent:meta
  at: 2026-12-31T14:49:30.094741442Z
  revision: 3
approved:
  by: human:brunko
  at: 2026-12-31T14:53:31.540272738Z
  revision: 4
---

## Purpose

This Transformation builds the agent-tools framework itself, as described in its Brief [BRIEF-0001][brief]: kind `creation`, target architecture given, in the repository that is also its Workspace. It turns the deterministic Tools and the Task List that already exist into the full framework: a Document store, a Tool for deciding, Agents that run generic Prompt Templates for analysis, authoring, coding and review, a headless Orchestrator, HTTP and MCP access, and analysis at scale for large legacy codebases. The framework is built with its own Tools throughout and, from `p9` on, with its own generic prompts.

## Before this Plan

P0 (foundation) and P1 (`at-task` and `at-template`) were done before the Task List existed; they are no Groups.

## Groups

### p2: P2 - spec/ADR Tool + doc store

- **Goal**: manage specs, ADRs and all other Documents in the Workspace; validate Document Types and links.
- **Scope**: the `doc` Tool with the Executable `at-doc` for every Document Type of the store and the human Frontends `at-spec` (specs, ADRs) and `at-review` (Review Reports); store-wide queries, the write and lifecycle commands, checks and import; `at-task` reading and approving Documents through `at-doc`; outputs as a contract, fixed-width timestamps, filter expressions, output fields and graphs; the ADRs moved into `docs/`, and the framework's Brief and this Plan.
- **Depends on**: none.
- **Details**: [phase-2-specs-and-documents.md](../../architecture/roadmap/phase-2-specs-and-documents.md)

### p2b: P2b - The roadmap Tool

- **Goal**: decide with a Tool of its own: a Roadmap per effort, with Map and decision tickets, kept apart from the Task List and the Document store.
- **Scope**: shared machinery (generic Document store, derived states, Run and Lease, graph) moved into `common`; the `roadmap` Tool exposed as `at-roadmap`, with Map and ticket Document Types, the ticket lifecycle, chained Roadmaps and cross-store references checked by `lint`; a tracker doc so that the wayfinder skill works on it in Claude Code; the upstream skills adapted in the `agent-tools-core` plugin.
- **Depends on**: `p2`.
- **Details**: [phase-2b-roadmap.md](../../architecture/roadmap/phase-2b-roadmap.md)

### p3: P3 - Preflight and ticket waits

- **Goal**: no Task is worked on preconditions that no longer hold: every Task with a prompt passes a Preflight before its work and again after its preconditions changed, and a Task waits on its own while a ticket that concerns it is undecided, without stopping the line.
- **Scope**: built on the `at-task` side, without prompt-runner: the Preflight with the field `stage`, the status `awaiting-approval`, the Agent Command `refine`, the human commands `approve` and `preflight`, the Preflight Pin checked by `next` and `start`, and the template `preflight-task` chaining into the Task's Prompt; a machine-readable History line for every store; the ticket waits (`awaits`, Blockers and input globs naming a ticket) with `next`'s `waiting-for-human` list; the successor ADRs for the two-phase stop and for `at-task` reading a ticket's status.
- **Depends on**: `p2b`.
- **Details**: [phase-3-preflight-and-waits.md](../../architecture/roadmap/phase-3-preflight-and-waits.md)

### p4: P4 - Tool fixes and ticket Prompts

- **Goal**: the existing Tools close the gaps the P2b and P3 reviews left and the small tickets P3b was to decide, and `at-template` renders a Prompt for a ticket; the Transformation Plan follows the new phase list.
- **Scope**: the first phase of Tools first, which builds all CLI Tools with their features before the Prompt Templates and real Agent Runs: the supersede of this Plan; the deferred findings of the P2b and P3 reviews; expired Leases over a hand-edited ticket, one input at a time on `refine` and `update`, the Preflight Pin's Detail tickets and the Task's own Runs, `--reopen-to`, no ticket citations in the contracts, the Backlog lint and sources after create; the ticket field `template` with `at-template render`, `which` and `lint` taking `--ticket`.
- **Depends on**: `p3`.
- **Details**: [phase-4-tool-fixes-and-ticket-prompts.md](../../architecture/roadmap/phase-4-tool-fixes-and-ticket-prompts.md)

### p5: P5 - Stages and Dialogues

- **Goal**: `at-task` knows every Stage of a Task and every way a Task waits for the human: the Quality check after the Execute Run, and Dialogues that never stop the line.
- **Scope**: built on the `at-task` side, as P3 built the Preflight: the optional `quality-check` block with Group defaults, the human command `quality-check` and the Finding Kind `quality-check`, the field `always` of the Preflight block; the status `awaiting-human`, which never stops the line, the field `consult` with Consult Levels per Stage, the Agent Commands `consult`, `dialogue` and `resume` and the consult limit, all joining the one value of status and Stage.
- **Depends on**: `p4`.
- **Details**: [phase-5-stages-and-dialogues.md](../../architecture/roadmap/phase-5-stages-and-dialogues.md)

### p5b: P5b - Reference-native Preflight Pins

- **Goal**: one place for the Pins of a Document: the Preflight Pin moves into the Task's `refs`, the Task keeps a small Preflight Validation Record, and a migration converts the existing Tasks; what Preflight, readiness and scheduling do stays the same.
- **Scope**: inserted between P5 and P6 as P2b was: Pins of the Pin Context `preflight` on `refs` and the tool-owned Task rels `input` and `detailed-by` (Materialized References) in the schema and `common`, kept by every Tool's writes; `at-task`'s Preflight writing them with the Preflight Validation Record in one write and comparing on them; the Tool `migrate` with the human command `at-migrate preflight-pins` converting this Workspace's Tasks, the legacy field a `lint` error that `next` and `start` refuse.
- **Depends on**: `p5`.
- **Details**: [phase-5b-reference-native-preflight-pins.md](../../architecture/roadmap/phase-5b-reference-native-preflight-pins.md)

### p6: P6 - The new Tools

- **Goal**: the Tools that run Agents and know a Workspace's sources exist with all their features: `prompt-runner`, `workspace` and the `facts` Tool.
- **Scope**: `prompt-runner` with a pluggable AI-CLI adapter, the exec adapter for Command Tasks, Run records, `release`, each Stage as its own Run, `run --ticket` and `next` over both stores; `at-workspace` with `init` (a Brief skeleton, an architecture Map, a Group `analysis`) and `status`; the full `facts` Tool exposed as `at-source-inventory` with its built-in Facts. Tested with stub AI-CLI adapters and scratch Workspaces, without real Agent Runs.
- **Depends on**: `p5b`.
- **Details**: [phase-6-the-new-tools.md](../../architecture/roadmap/phase-6-the-new-tools.md)

### p6b: P6b - Interaction Modes

- **Goal**: the human chooses how much the work on Tasks and Groups involves them, from every question to none, and sees afterwards which decisions were theirs.
- **Scope**: inserted between P6 and P7 as P2b and P5b were: the Interaction Modes `co-work`, `supported` and `automatic` in `at-task`, set in the config, for a Group or for a Task, with their effect on approval and review; the special Tasks that detail, review and close a Group; work without the human, with the skill `detailing`, the Prompts by mode, the review by a second Agent and a mark on each decision of who made it; working through a whole Group with `at-task next --group`, and the next Group in `at-prompt-runner next`; the keywords and the branch rule of this repository.
- **Depends on**: `p6`.
- **Details**: [phase-6b-interaction-modes.md](../../architecture/roadmap/phase-6b-interaction-modes.md)

### p7: P7 - Orchestration Tools

- **Goal**: the prompt-runner loops a Transformation headlessly over both stores and stops when the human is needed.
- **Scope**: the Orchestrator loop on top of `at-prompt-runner next`; its stop conditions, the Map stop included; the mechanics of retry vs Blocker on failed Runs and the shape of the stop event and the Stop Summary, the judgement calls themselves left to a Prompt; Parallel Mode. Tested with stub adapters.
- **Depends on**: `p6b`.
- **Details**: [phase-7-orchestration-tools.md](../../architecture/roadmap/phase-7-orchestration-tools.md)

### p8: P8 - Analysis-at-scale Tools

- **Goal**: the deterministic Tools for reconstructing large legacy codebases: a richer Fact Base, a reflexion Tool, the Document Types for models and mappings, merging Findings, and the Task model for repeating analysis.
- **Scope**: further Extractors in the `facts` Tool and its second Executable `at-facts`; the reflexion Tool `at-reflexion` comparing models with facts; the Document Types `model`, `mapping`, `reflexion`, `view`, `rule` and `glossary`; deterministic merging of structured Findings; Loops that repeat until a condition holds, sub-component scoping and token-based batching in the Task model.
- **Depends on**: `p6`.
- **Details**: [phase-8-analysis-at-scale-tools.md](../../architecture/roadmap/phase-8-analysis-at-scale-tools.md)

### p8b: P8b - Impact Tools

- **Goal**: when a decision, spec or other Document changes, the Tools show everything the change may reach, and one Impact Document follows the correction to its end, with the human deciding.
- **Scope**: inserted between P8 and P9 as P2b and P5b were: a read-only relationship graph over all stores, readable in both directions, its gaps reported; recorded changes, before and after, kept without git; a deterministic, explained calculation of what a change may reach, which blocks and reopens nothing; the Impact Document, one per correction process, with its affected Documents, assessments, corrections and verifications, workable by hand; the Tool side of the orchestration, with the hand-over of changes to Impacts, guards, and assessment work in `at-prompt-runner next`.
- **Depends on**: `p8`.
- **Details**: [phase-8b-impact-tools.md](../../architecture/roadmap/phase-8b-impact-tools.md)

### p8c: P8c - Project Kinds

- **Goal**: a Transformation can have any Project Kind, a user adds one of their own without touching the framework, and no Tool knows a kind by name.
- **Scope**: inserted between P8b and P9 as P2b and P5b were: a directory per kind with its Seed File and Prompt Templates, shipped for the three kinds and in the Workspace for the user's own; the config as the only source of the kind; the Template Search Path by kind; `at-workspace init` working from the Seed File and writing the dummy files of a new kind.
- **Depends on**: `p6`.
- **Details**: [phase-8c-project-kinds.md](../../architecture/roadmap/phase-8c-project-kinds.md)

### p9: P9 - Prompts and running Agents

- **Goal**: run single Agents reproducibly and produce the first analysis documents and specs from a legacy codebase, with the generic Prompt Templates on the Tools of P4 to P8c.
- **Scope**: the Task templates for analysis, authoring, document review and detailing a Group; the Roadmap templates `author/target-adr` and `meta/transformation-plan`; the ticket defaults for `at-template render --ticket`; the quality-check and dialogue templates and their partials; the skills for Agents using the Tools; a first end-to-end check against the Test Project. From here on the framework is built with its own generic prompts.
- **Depends on**: `p8b`, `p8c`.
- **Details**: [phase-9-prompts-and-running-agents.md](../../architecture/roadmap/phase-9-prompts-and-running-agents.md)

### p10: P10 - Coding and review

- **Goal**: Coder Agents produce target-architecture source code from specs, and Reviewer Agents check it.
- **Scope**: the Prompt Templates for acceptance specs, implementing components and tests, and reviewing code; the Review states of `at-task` exercised for real; the first generated target code for the Test Project.
- **Depends on**: `p9`.
- **Details**: [phase-10-coding-and-review.md](../../architecture/roadmap/phase-10-coding-and-review.md)

### p11: P11 - Orchestration and planning

- **Goal**: the headless Orchestrator drives a Transformation over both stores for real, its judgement calls made by Prompts.
- **Scope**: `orchestrator/loop-iteration` on top of the loop of P7, with retry vs Blocker on failed Runs and the Stop Summary as its judgement calls; the Orchestrator running a Transformation for real, Parallel Mode included. No Meta-Agent templates: the Transformation Plan is developed on a Roadmap ticket and each Group's Tasks are derived by its Detail Task, both built in P9.
- **Depends on**: `p7`, `p10`.
- **Details**: [phase-11-orchestration-and-planning.md](../../architecture/roadmap/phase-11-orchestration-and-planning.md)

### p12: P12 - Analysis at scale

- **Goal**: source-only reconstruction of large legacy codebases with several sub-components and poor architecture: technical and business models backed by evidence, a frozen as-is baseline, and a mapping to a different target architecture.
- **Scope**: the analyst and author Prompt Templates for models, mappings, divergences, domain concepts, business rules and views; default review gates that put humans on models, mappings, divergences and rules; a second, larger Test Project.
- **Depends on**: `p8`, `p11`; not `p13`.
- **Details**: [phase-12-analysis-at-scale.md](../../architecture/roadmap/phase-12-analysis-at-scale.md)

### p13: P13 - HTTP API and MCP

- **Goal**: expose mature Tools through an HTTP API and MCP, derived from the same OpenAPI contracts the CLIs follow.
- **Scope**: an HTTP adapter and an MCP adapter per Tool over the existing core, once the Tools are stable; the last phase.
- **Depends on**: `p12`.
- **Details**: [phase-13-api-and-mcp.md](../../architecture/roadmap/phase-13-api-and-mcp.md)

## Rolling wave

The Groups above are an outline. A Group is detailed just before it starts: its open decisions are settled, its at-task Group is created under its key, and its Tasks are derived from it. The phase file a Group links stays the authority for its deliverables and its "done when"; this Plan never repeats them.

This Plan is superseded only when the Group list changes: a Group added, removed or reordered, a goal changed, a key renamed. A change to a phase file's scope or deliverables leaves it as it is.

## History

- 2026-12-31T14:49:20.802783604Z r1 human:brunko supersede content — created as the successor of PLAN-0005
- 2026-12-31T14:49:28.666331672Z r2 agent:meta revise content — revised
- 2026-12-31T14:49:30.095021424Z r3 agent:meta [draft → review] submit lifecycle — submitted
- 2026-12-31T14:53:31.540491091Z r4 human:brunko [review → approved] approve lifecycle — approved

<!-- Link definitions generated from refs and evidence; do not edit. -->
[brief]: <../brief/BRIEF-0001-agent-tools-framework.md> "BRIEF-0001"
