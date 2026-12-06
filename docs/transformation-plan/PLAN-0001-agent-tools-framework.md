---
id: PLAN-01M7WAYG70TPV492HHEM4C59AX
handle: PLAN-0001
type: transformation-plan
title: agent-tools framework
status: superseded
revision: 5
content-revision: 5
created: 2026-11-20T11:19:57.434724300Z
updated: 2026-12-06T19:53:15.648535515Z
author: agent:author
refs:
  - id: T-01M75EDDVPNZGVNP1MXTK3N7AG
    rel: derives-from
    handle: T-0009
  - id: BRIEF-01M7TEXK78576S0SYSPDD14AAH
    rel: depends-on
    name: brief
    handle: BRIEF-0001
submitted:
  by: agent:author
  at: 2026-11-20T11:20:36.471982800Z
  revision: 3
approved:
  by: human:tsbo
  at: 2026-11-20T11:33:20.236116800Z
  revision: 4
superseded:
  by: human:brunko
  at: 2026-12-06T19:53:15.648236200Z
  revision: 5
  successor: PLAN-01M907TJDXFAB382AHFJ4BFS91
---

## Purpose

This Transformation builds the agent-tools framework itself, as described in its Brief [BRIEF-0001][brief]: kind `creation`, target architecture given, in the repository that is also its Workspace. It turns the deterministic Tools and the Task List that already exist into the full framework: a Document store, a Tool for deciding, Agents that run generic Prompt Templates for analysis, authoring, coding and review, a headless Orchestrator, HTTP and MCP access, and analysis at scale for large legacy codebases. The framework is built with its own Tools throughout and, from `p3` on, with its own generic prompts.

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

### p3: P3 - Running Agents: analysis and authoring

- **Goal**: run single Agents reproducibly and produce the first analysis Documents and specs from a legacy codebase.
- **Scope**: `prompt-runner` with a pluggable AI-CLI adapter, an exec adapter for Command Tasks and Run records; the `workspace` Tool (`init` with a Brief skeleton, `status`); the `facts` Tool exposed as `at-source-inventory`; the analyst, author and document-review Prompt Templates with their partials; a first end-to-end check against the Test Project. From here on the framework is built with its own generic prompts.
- **Depends on**: `p2b`.
- **Details**: [phase-3-analysis-and-authoring.md](../../architecture/roadmap/phase-3-analysis-and-authoring.md)

### p4: P4 - Coding and review

- **Goal**: Coder Agents produce target-architecture source code from specs, and Reviewer Agents check it.
- **Scope**: the Prompt Templates for acceptance specs, implementing components and tests, and reviewing code; the Review states of `at-task` exercised for real; the first generated target code for the Test Project.
- **Depends on**: `p3`.
- **Details**: [phase-4-coding-and-review.md](../../architecture/roadmap/phase-4-coding-and-review.md)

### p5: P5 - Orchestration and planning

- **Goal**: the headless Orchestrator loop and Meta-Agents that develop the Transformation Plan with the human and derive Tasks from it.
- **Scope**: the Orchestrator loop through `prompt-runner` with its three judgement calls (next Group or plan revision, retry or Blocker, Stop Summary) and its stop conditions; the Meta-Agent Prompt Templates for drafting a Transformation Plan and for deriving the Tasks of one Group; Parallel Mode.
- **Depends on**: `p4`.
- **Details**: [phase-5-orchestration.md](../../architecture/roadmap/phase-5-orchestration.md)

### p6: P6 - HTTP API and MCP

- **Goal**: expose mature Tools through an HTTP API and MCP, derived from the same OpenAPI contracts the CLIs follow.
- **Scope**: an HTTP adapter and an MCP adapter per Tool over the existing core, once the Tools are stable.
- **Depends on**: `p5`.
- **Details**: [phase-6-api-and-mcp.md](../../architecture/roadmap/phase-6-api-and-mcp.md)

### p7: P7 - Analysis at scale

- **Goal**: reconstruct large legacy codebases from source alone: technical and business models backed by evidence, a frozen as-is baseline, and a mapping to a different target architecture.
- **Scope**: further Extractors for the Fact Base and the `at-facts` Executable; a reflexion Tool comparing models with facts; Document Types for models, mappings, views, rules and glossaries; deterministic merging of Findings; repeating Loops and sub-component scoping in the Task model; the analyst and author Prompt Templates for models and mappings; review gates at scale; a second, larger Test Project.
- **Depends on**: `p5`; not `p6`.
- **Details**: [phase-7-analysis-at-scale.md](../../architecture/roadmap/phase-7-analysis-at-scale.md)

## Rolling wave

The Groups above are an outline. A Group is detailed just before it starts: its open decisions are settled, its at-task Group is created under its key, and its Tasks are derived from it. The phase file a Group links stays the authority for its deliverables and its "done when"; this Plan never repeats them.

This Plan is superseded only when the Group list changes: a Group added, removed or reordered, a goal changed, a key renamed. A change to a phase file's scope or deliverables leaves it as it is.

<!-- Link definitions generated from refs and evidence; do not edit. -->
[brief]: <../brief/BRIEF-0001-agent-tools-framework.md> "BRIEF-0001"
