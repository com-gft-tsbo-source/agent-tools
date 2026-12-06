---
id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
handle: MAP-0001
type: map
title: Roadmap of agent-tools
status: active
revision: 5
created: 2026-11-27T12:48:31.679379300Z
updated: 2026-12-04T09:43:50.725906100Z
author: agent:author
refs: []
---
# Roadmap of agent-tools

## Destination

Done when all three hold, as [The Build Roadmap as Documents](../ticket/TICKET-0047-the-build-roadmap-as-documents.md) item 13 describes the handover of an architecture Roadmap:

1. The ADRs and specs that decide the framework's design are approved in `docs/adr/` and `docs/spec/`.
2. The framework's Transformation Plan ([PLAN-0001](../../docs/transformation-plan/PLAN-0001-agent-tools-framework.md)) is approved and its Groups are the outline up to P13, each linked to its phase file.
3. Each Group of the Plan was detailed before it started: a "Detail" ticket resolved its open decisions and references the tickets, ADRs, specs and Findings it builds on, so its Tasks derive from them.

The Map lives as long as the Transformation. Reaching it is the human's judgement (`at-roadmap reach`), not the sum of resolved tickets.

## Notes

- **Tracker**: the roadmap store. This Map is `MAP-0001` in `roadmap/`, its tickets in `roadmap/ticket/`, written only through `at-roadmap`; see [the tracker doc](../../docs/agents/issue-tracker.md).
- **Execution override**: resolving a ticket also writes its outcome into the destination files (VISION.md, README.md, phase files).
- **Vocabulary**: `CONTEXT.md` at repo root. Roadmap ≠ Transformation Plan.
- **Standing constraints**: Java OpenJDK 21, JDK out of the box; external modules only via the Whitelist (simple, popular JSON/YAML/Markdown libs may be added when needed). Templates: Go `text/template`, in-house ([ADR 0004](../../docs/adr/ADR-0004-go-text-template-as-the-single-template.md)). Local, self-built tools over third-party apps. GNU motto: one Tool, one job, done comprehensively. Clean Architecture (core → ports → adapters). OpenAPI contract per Tool; CLI first, HTTP API and MCP later.
- **Product never uses git** for its operation; development uses git normally (work branch, commits, PRs).
- **Sequential by default**: Agents run one after another unless the human explicitly grants Parallel Mode.
- **Test Project isolation**: `minijinja-cli` (Rust → Python 3.13) is only a test project. Nothing specific to it may enter framework design, prompts or tools.
- **Dogfooding**: the framework is developed with its own Tools; hand-written specs and ADRs are transferred into them once built.
- **Skills to consult**: `grilling` + `domain-modeling` (default), `clean-architecture`, `vision-alignment`.

Settled while charting (recorded in [VISION.md](../../architecture/VISION.md)): Roadmap vs Transformation Plan; Agent vs Tool; headless Orchestrator looped by prompt-runner, stopping when the human is needed; Markdown-per-task with revisions (index layout refined in Document identity and types); Markdown + frontmatter documents; Workspace separate from framework repo; Maven + JUnit 5; separate Tools sharing `common`; pluggable AI-CLI runner (claude first); phase outline P0–P6 with P0 separate for review; Tool list.

## Not yet specified

- **prompt-runner (P6)**: Run record format, how inputs are staged, timeouts, cost/token capture, how the AI-CLI adapter and the exec adapter for Command Tasks are configured.
- **source-inventory (P6)**: Fact format, storage and P6 content are settled ([Source inventory facts](../ticket/TICKET-0018-source-inventory-facts.md)). Still open: the built-in kind list and Extractor declaration format in detail, the manifest-file catalogue for build units; deterministic narrowing (`search` for terms, ORM mappings, SQL) as Set generators. Size/token estimates for token-based batching were deferred by the human.
- **Orchestrator (P7, P11)**: selection, stop conditions and retries are settled ([Task model](../ticket/TICKET-0007-task-model.md), [Recovering from aborted Runs](../ticket/TICKET-0013-recovering-from-aborted-runs.md)), as are its judgement calls and the Stop Summary ([Prompt inventory](../ticket/TICKET-0009-prompt-inventory.md)). Still open: the shape of the stop event and Stop Summary, and how a loop iteration hands a Task to prompt-runner.
- **Review gates**: the mechanism is settled (per-Task `review` field, checklist partials per Document Type). Still open: the default `review` setting per role/Document Type, and the content of the built-in checklists.
- **Group hierarchy and shared variables**: nested Groups, and inheriting or propagating variables across Groups, including shared secrets such as API keys (deferred by [Managing Groups](../ticket/TICKET-0024-managing-groups.md); today the Workspace config is the only layer above Groups).
- **Parallel Mode**: how the human grants it and how it is scoped.
- **Test Project setup**: how the Test Project is provisioned as Workspaces (Migration; Documentation Transformation feeding a separate Creation) and what end-to-end checks each phase runs against them.
- **Documents across Workspaces**: how a Creation takes in the approved Documents of another Workspace (import with Handle renumbering, provenance refs).
- **API/MCP (P13)**: order of adapters, hosting, auth for a local HTTP API.
- **Analysis at scale (P8, P12)**: Extractors beyond build units and the `at-facts` operations (on the format from [Source inventory facts](../ticket/TICKET-0018-source-inventory-facts.md)), reflexion Tool, new Document Types with evidence and confidence, deterministic merging of Findings, Loops that repeat until stable, sub-component scoping, token-based batching, analysis prompts, review at scale, a second Test Project, multi-step link traversal and ranked/semantic search over Documents (deferred by [Document queries](../ticket/TICKET-0017-document-queries.md)). Input: [Legacy Transformation Method](../../research/legacy-transformation-method.md), a planning note, not a decision.
- **Prompt Templates instead of the wayfinder skill**: whether the skill's procedures (chart, work through) become `roadmap/*` Prompt Templates driven by prompt-runner, once 060 shows where its vocabulary fits.
- **Frontends of `at-roadmap`** (`at-map`, `at-ticket`, …), by the criterion of 054 and the outcome of 056.

## Out of scope

- A concrete Transformation Plan for any codebase, including the Test Project (the prompts that create Transformation Plans are in scope).
- Any Test Project specifics in the framework itself.
- git integration in the product.
- Third-party orchestration/agent frameworks.

## History

- 2026-11-10T00:00:00.000000000Z agent:author — **Reopened 2026-11-10** (closed earlier on 2026-11-06, after a first reopening on 2026-11-05 for templated Task definitions, Groups, Sets/Loops and aborted Runs). A later extension is planned: source-only reconstruction of large legacy codebases, with extracted facts, high-level models, mappings and evidence-backed claims. Four new tickets build its extension points into the framework now, so it can be added without rework: [Extensible frontmatter and references](../ticket/TICKET-0016-extensible-frontmatter-and-references.md), [Document queries](../ticket/TICKET-0017-document-queries.md), [Source inventory facts](../ticket/TICKET-0018-source-inventory-facts.md) and [Structured Findings](../ticket/TICKET-0019-structured-findings.md). All four are resolved; the map was **closed again on 2026-11-10**. P0 and P1 are ready to build.
- 2026-11-12T00:00:00.000000000Z agent:author — **Reopened 2026-11-12** a seventh time: [Submitting a Review Report](../ticket/TICKET-0030-submitting-a-review-report.md), after REVIEW-0007 was linked to T-0013 as a draft. Resolved the same day; the map is **closed again**.
- 2026-11-12T00:00:00.000000000Z agent:author — **Reopened 2026-11-12** a sixth time while building T-0003: [Checking Documents](../ticket/TICKET-0029-checking-documents.md). Resolved the same day; the map is **closed again**.
- 2026-11-12T00:00:00.000000000Z agent:author — **Reopened 2026-11-12** a fifth time for [Reviewing a done Task](../ticket/TICKET-0028-reviewing-a-done-task.md): T-0002 finished as `done` without review and could not reach `in-review` again. Resolved the same day; the map is **closed again**.
- 2026-11-12T00:00:00.000000000Z agent:author — **Reopened 2026-11-12** a fourth time while building and reviewing T-0002: [Commands per Executable and multi-line fields](../ticket/TICKET-0026-commands-per-executable-and-multi-line-f.md) and [Limiting list output](../ticket/TICKET-0027-limiting-list-output.md). Both resolved the same day; the map is **closed again**.
- 2026-11-12T00:00:00.000000000Z agent:author — **Reopened 2026-11-12** a third time for [Readable Markdown output](../ticket/TICKET-0025-readable-markdown-output.md): `--format md` as the readable output of every Tool. Resolved the same day; the map is **closed again**.
- 2026-11-12T00:00:00.000000000Z agent:author — **Reopened 2026-11-12** again for [Managing Groups](../ticket/TICKET-0024-managing-groups.md): listing, showing, disabling, enabling and deleting Groups, `vars`/`defaults` as flags, `list` grouped by Group. Resolved the same day; the map is **closed again**.
- 2026-11-12T00:00:00.000000000Z agent:author — **Reopened 2026-11-12** to detail P2 (Task T-0001 in the repo Workspace): [Spec/ADR tool and document store](../ticket/TICKET-0023-spec-adr-tool-and-document-store.md) graduated the fog of the same name. Resolved the same day; the map is **closed again**.
- 2026-11-13T00:00:00.000000000Z agent:author — **Reopened 2026-11-13** a tenth time while detailing T-0005: [Supersede chains and the written state](../ticket/TICKET-0034-supersede-chains-and-the-written-state.md). Resolved the same day; the map is **closed again**.
- 2026-11-13T00:00:00.000000000Z agent:author — **Reopened 2026-11-13** a ninth time: [Preflight and Quality check](../ticket/TICKET-0033-preflight-and-quality-check.md), so that a Task List can start as an outline and each Task is detailed just before it is worked on. Resolved the same day; the map is **closed again**.
- 2026-11-13T00:00:00.000000000Z agent:author — **Reopened 2026-11-13** an eighth time before T-0005: [Document lifecycle details](../ticket/TICKET-0031-document-lifecycle-details.md) and [Complete Task Prompts](../ticket/TICKET-0032-complete-task-prompts.md). Both resolved the same day; the map is **closed again**.
- 2026-11-16T00:00:00.000000000Z agent:author — **Reopened 2026-11-16** an eleventh time before T-0006: [Gaps in handing Document reads to at-doc](../ticket/TICKET-0038-gaps-in-handing-document-reads-to-at-doc.md), after checking the decision against the code. Resolved the same day; the map is **closed again**.
- 2026-11-17T00:00:00.000000000Z agent:author — **Reopened 2026-11-17** a twenty-first time while detailing T-0022: [Output fields and Print Templates](../ticket/TICKET-0050-output-fields-and-print-templates.md), resolved the same day. 046 and 047 stay **open**.
- 2026-11-17T00:00:00.000000000Z agent:author — **Reopened 2026-11-17** a twentieth time while detailing T-0021: [Filter Expressions](../ticket/TICKET-0049-filter-expressions.md), resolved the same day. 046 and 047 stay **open**.
- 2026-11-17T00:00:00.000000000Z agent:author — **Reopened 2026-11-17** a nineteenth time before T-0008: [Query, output and graph enhancements in P2](../ticket/TICKET-0048-query-output-and-graph-enhancements-in-p.md), resolved the same day; it moves the decision on [A review Executable](../ticket/TICKET-0046-a-review-executable.md) into P2 (T-0025). 046 and 047 stay **open**.
- 2026-11-17T00:00:00.000000000Z agent:author — **Reopened 2026-11-17** an eighteenth time after T-0007's review: [A review Executable](../ticket/TICKET-0046-a-review-executable.md) (decide with P3's reviewer Prompt Template) and [The Build Roadmap as Documents](../ticket/TICKET-0047-the-build-roadmap-as-documents.md) (decide when detailing T-0009). Both are **open**.
- 2026-11-17T00:00:00.000000000Z agent:author — **Reopened 2026-11-17** a seventeenth time while detailing T-0016: [Fixed-width timestamp details](../ticket/TICKET-0044-fixed-width-timestamp-details.md). Resolved the same day; the map is **closed again**.
- 2026-11-17T00:00:00.000000000Z agent:author — **Reopened 2026-11-17** a sixteenth time while T-0015 was blocked: [No status field in the review submit refusal](../ticket/TICKET-0043-no-status-field-in-the-review-submit-ref.md). Resolved the same day; the map is **closed again**.
- 2026-11-17T00:00:00.000000000Z agent:author — **Reopened 2026-11-17** a fifteenth time while detailing T-0015: [Refusing an unsubmitted Review Report](../ticket/TICKET-0042-refusing-an-unsubmitted-review-report.md). Resolved the same day; the map is **closed again**.
- 2026-11-17T00:00:00.000000000Z agent:author — **Reopened 2026-11-17** a fourteenth time while T-0006 was blocked: [Outputs as a contract](../ticket/TICKET-0041-outputs-as-a-contract.md). Resolved the same day; the map is **closed again**.
- 2026-11-17T00:00:00.000000000Z agent:author — **Reopened 2026-11-17** a thirteenth time before T-0006 was committed: [In-process calls between Tools](../ticket/TICKET-0040-in-process-calls-between-tools.md), because a JVM per `at-doc` call made `at-task` slow. Resolved the same day; the map is **closed again**.
- 2026-11-17T00:00:00.000000000Z agent:author — **Reopened 2026-11-17** a twelfth time when T-0006 started: [Refinements to handing Document reads to at-doc](../ticket/TICKET-0039-refinements-to-handing-document-reads-to.md), after checking both decisions against the code. Resolved the same day; the map is **closed again**.
- 2026-11-18T00:00:00.000000000Z agent:author — **Reopened 2026-11-18** a twenty-fourth time while detailing T-0025: [The review Executable](../ticket/TICKET-0053-the-review-executable.md), resolved the same day; it closes [A review Executable](../ticket/TICKET-0046-a-review-executable.md). 047 stays **open**.
- 2026-11-18T00:00:00.000000000Z agent:author — **Reopened 2026-11-18** a twenty-third time while detailing T-0024: [The Document graph](../ticket/TICKET-0052-the-document-graph.md), resolved the same day. 046 and 047 stay **open**.
- 2026-11-18T00:00:00.000000000Z agent:author — **Reopened 2026-11-18** a twenty-second time while detailing T-0023: [The Task graph](../ticket/TICKET-0051-the-task-graph.md), resolved the same day. 046 and 047 stay **open**.
- 2026-11-19T00:00:00.000000000Z agent:author — **Reopened 2026-11-19** a thirty-third time while detailing T-0008: [The framework's Transformation Brief](../ticket/TICKET-0068-the-framework-s-transformation-brief.md), resolved the same day.
- 2026-11-19T00:00:00.000000000Z agent:author — **Reopened 2026-11-19** a thirty-second time while detailing T-0019: [Dropping unmarked History lines](../ticket/TICKET-0067-dropping-unmarked-history-lines.md), resolved the same day.
- 2026-11-19T00:00:00.000000000Z agent:author — **Reopened 2026-11-19** a thirty-first time while detailing T-0014: [Naming the Finding Kind's schema in Prompts](../ticket/TICKET-0066-naming-the-finding-kind-s-schema-in-prom.md), resolved the same day.
- 2026-11-19T00:00:00.000000000Z agent:author — **Reopened 2026-11-19** a thirtieth time while detailing T-0027: [Detailing the human Frontends](../ticket/TICKET-0065-detailing-the-human-frontends.md), resolved the same day.
- 2026-11-19T00:00:00.000000000Z agent:author — **Reopened 2026-11-19** a twenty-ninth time while detailing T-0026: [Templates from stdin and overrides in at-template render](../ticket/TICKET-0064-templates-from-stdin-and-overrides-in-at.md), resolved the same day.
- 2026-11-19T00:00:00.000000000Z agent:author — **Reopened 2026-11-19** a twenty-eighth time while detailing T-0020: [Snapshot keys and the end of a Run](../ticket/TICKET-0063-snapshot-keys-and-the-end-of-a-run.md), resolved the same day.
- 2026-11-19T00:00:00.000000000Z agent:author — **Reopened 2026-11-19** a twenty-seventh time for [Adapted upstream skills](../ticket/TICKET-0062-adapted-upstream-skills.md): the six `mattpocock/skills` skills wayfinder relies on are copied pristine into `upstream/` and adapted in the `agent-tools-core` plugin. Resolved the same day; the import from `v1.3.2` is done (pristine copies, unchanged adapted copies, scripts, hook, plugins, marketplace). [A tracker doc for the wayfinder skill](../ticket/TICKET-0060-a-tracker-doc-for-the-wayfinder-skill.md) now waits on it too.
- 2026-11-19T00:00:00.000000000Z agent:author — **Reopened 2026-11-19** a twenty-sixth time to resolve [The Build Roadmap as Documents](../ticket/TICKET-0047-the-build-roadmap-as-documents.md): the framework gets a `roadmap` Tool of its own for deciding, separate from `at-task` and `at-doc`. Resolved the same day together with [Planned dialogues with the human](../ticket/TICKET-0057-planned-dialogues-with-the-human.md); it adds [Moving shared machinery into common](../ticket/TICKET-0058-moving-shared-machinery-into-common.md), [The roadmap contract](../ticket/TICKET-0059-the-roadmap-contract.md), [A tracker doc for the wayfinder skill](../ticket/TICKET-0060-a-tracker-doc-for-the-wayfinder-skill.md) and [Re-scoping P3 and P5 to the Roadmap](../ticket/TICKET-0061-re-scoping-p3-and-p5-to-the-roadmap.md), all **open**, next to 046 and 056.
- 2026-11-19T00:00:00.000000000Z agent:author — **Reopened 2026-11-19** a twenty-fifth time on the human's question about an `at-finding`: [Expressive Executables for humans](../ticket/TICKET-0054-expressive-executables-for-humans.md), resolved the same day; it adds [A Finding Executable](../ticket/TICKET-0055-a-finding-executable.md) and [Specialised Executables for Agents](../ticket/TICKET-0056-specialised-executables-for-agents.md), both **open**, next to 047.
- 2026-11-20T00:00:00.000000000Z agent:author — **2026-11-20** P2 is closed: done and reviewed ([P2 review](../../architecture/roadmap/reviews/phase-2-review.md)); the open tickets [Re-scoping P3 and P5 to the Roadmap](../ticket/TICKET-0061-re-scoping-p3-and-p5-to-the-roadmap.md) and [A Finding Executable](../ticket/TICKET-0055-a-finding-executable.md) went to P3, [Specialised Executables for Agents](../ticket/TICKET-0056-specialised-executables-for-agents.md) to P4 ([Closing P2](../ticket/TICKET-0073-closing-p2.md)).
- 2026-11-20T00:00:00.000000000Z agent:author — **Reopened 2026-11-20** a thirty-seventh time while detailing T-0029: [Group descriptions as templates](../ticket/TICKET-0074-group-descriptions-as-templates.md), resolved the same day.
- 2026-11-20T00:00:00.000000000Z agent:author — **Reopened 2026-11-20** a thirty-sixth time while detailing T-0029: [Closing P2](../ticket/TICKET-0073-closing-p2.md), resolved the same day.
- 2026-11-20T00:00:00.000000000Z agent:author — **Reopened 2026-11-20** a thirty-fifth time while detailing T-0010: [Reviewing a phase](../ticket/TICKET-0070-reviewing-a-phase.md), resolved the same day.
- 2026-11-20T00:00:00.000000000Z agent:author — **Reopened 2026-11-20** a thirty-fourth time while detailing T-0009: [The framework's Transformation Plan](../ticket/TICKET-0069-the-framework-s-transformation-plan.md), resolved the same day.
- 2026-11-23T00:00:00.000000000Z agent:author — **2026-11-23** P2b detailed: [Detailing P2b](../ticket/TICKET-0076-detailing-p2b.md), resolved the same day; the fog "Migrating this Roadmap" graduated into P2b. Group `p2b` and its Tasks are in `tasks/`.
- 2026-11-23T00:00:00.000000000Z agent:author — **2026-11-23** [The roadmap contract](../ticket/TICKET-0059-the-roadmap-contract.md) resolved, from its earlier grilling of 2026-11-20 aligned with 058.
- 2026-11-23T00:00:00.000000000Z agent:author — **2026-11-23** [Moving shared machinery into common](../ticket/TICKET-0058-moving-shared-machinery-into-common.md) resolved; [The roadmap contract](../ticket/TICKET-0059-the-roadmap-contract.md) gains `resolve` in its operation set.
- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/map.md
- 2026-11-27T12:48:31.592028000Z r1 agent:author — imported
- 2026-11-27T12:49:50.911462800Z r2 agent:author — updated destination
- 2026-11-27T13:16:50.509163900Z r3 agent:author — updated notes, not-yet-specified
- 2026-12-01T14:04:26.393866900Z agent:meta — **2026-12-01** P2b is closed: done and reviewed ([P2b review](../../architecture/roadmap/reviews/phase-2b-review.md)); the open tickets [A Group for open points](../ticket/TICKET-0094-a-group-for-open-points.md), [Sources after create](../ticket/TICKET-0102-sources-after-create.md), [A skill for Agents using the Tools](../ticket/TICKET-0103-a-skill-for-agents-using-the-tools.md) and the new [Releasing an expired Lease over a hand edit](../ticket/TICKET-0119-releasing-an-expired-lease-over-a-hand-e.md) went to P3, [Contexts in the doc store](../ticket/TICKET-0105-contexts-in-the-doc-store.md) to P7; [A tracker doc for the wayfinder skill](../ticket/TICKET-0060-a-tracker-doc-for-the-wayfinder-skill.md) is resolved ([Detailing the P2b closing](../ticket/TICKET-0118-detailing-the-p2b-closing.md)).
- 2026-12-01T15:13:48.921168300Z r4 agent:meta — updated not-yet-specified
- 2026-12-04T08:29:30.031771000Z agent:meta log lifecycle — **2026-12-04** P3 is closed: done and reviewed ([P3 review](../../architecture/roadmap/reviews/phase-3-review.md)); the open tickets [Adding one input with refine](../ticket/TICKET-0133-adding-one-input-with-refine.md), [A Detail ticket naming a Task as a precondition](../ticket/TICKET-0134-a-detail-ticket-naming-a-task-as-a-preco.md) and the new [A Task's own writes and its Preflight Pin](../ticket/TICKET-0137-a-task-s-own-writes-and-its-preflight-pi.md) went to P3b ([Close P3](../../tasks/T-0078-close-p3.md)).
- 2026-12-04T09:43:50.720394600Z r5 agent:meta update content {destination, not-yet-specified} — updated
- 2026-12-06T20:06:16.660045739Z agent:meta log lifecycle — **2026-12-06** P4 is closed: done and reviewed ([P4 review](../../architecture/roadmap/reviews/phase-4-review.md)); PLAN-0002 approved for the new phase list; the open tickets [Angle brackets escaped as HTML entities in JSON output](../ticket/TICKET-0140-angle-brackets-escaped-as-html-entities.md) went to P5, [A Run on at-doc writes](../ticket/TICKET-0141-a-run-on-at-doc-writes.md) to P6 ([Close P4](../../tasks/T-0098-close-p4.md)).
