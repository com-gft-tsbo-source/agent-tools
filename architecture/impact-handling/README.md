# agent-tools: Architecture evolution roadmap

**Status:** Proposed architecture and implementation roadmap, for human review; not approved ADRs or authorization to change the repository.  
**Version:** 2 — 2026-12-08. Supersedes the P0–P6 proposal.
**Basis:** Design discussion of 2026-12-06–08, earlier repository inspection and targeted inspection of the current Preflight implementation (`main` commit `c8990d78eb4f9423fe3a22472e122d4e3deaa5c1`; rechecked for I0 against `70cad40` on 2026-12-09, see [I0](I0-reference-and-preflight-pinning.md#recheck-against-70cad40-2026-12-09)). Recheck the live repository before implementation; this is not a new full audit.  
**Audience:** The human architect and the agent working in the agent-tools self-hosting Workspace.

## Assignment to the receiving agent

Read this index and the phase documents. Use the adapted `wayfinder` and `grilling` skills to validate the proposed Destination, scope and architecture decisions with the human. Inspect the current schemas, contracts, implementation, tests, accepted ADRs and Roadmap. Establish a new Roadmap if the human chooses that approach; do not overwrite existing decisions, renumber existing development phases or abandon outstanding work silently. Each phase below is a proposed delivery boundary, not a pre-created Ticket or Task. Start with I0, the isolated reference/pin migration. Obtain approval for its limited contract and derive its Tasks using the existing workflow; do not wait for the full I1 architecture decision round. After I0 acceptance, chart and decide the remaining work in I1. Derive implementation Tasks from accepted decisions only. Use existing tools and workflows for all changes. The documents are self-contained proposals, not a command to implement without approval.

## Executive recommendation

Separate decision questions from executable work, but retain the separation of their owners, stores and lifecycles. First consolidate Preflight document pins into the existing `refs` model without changing scheduling or the existing Task/Ticket semantics. Retain a small Preflight Validation Record for the Task-level checkpoint and non-reference facts. Then build a common, typed Relationship Graph as infrastructure. Derive separate views for scheduling, precondition validation and impact analysis. A Shockwave is an immutable deterministic calculation; an Impact is the durable aggregate for the entire causal correction process, containing one primary and zero or more secondary Shockwaves and a shared set of unique Impact Items. The AI assesses consequences; existing Tasks and Tickets perform remediation; the human retains decision authority.

### Review of the discussion

| Earlier idea | Consolidated recommendation |
|---|---|
| `grill-with-docs` replaces `grilling` | Do not replace. Keep the interview and domain-modeling primitives; a thin optional composite coordinates them. Existing Wayfinder already invokes both. |
| Errands are Tasks | Yes, as a target semantic model, subject to global wait-graph validation and human Task support. Research becomes executable work; prototype construction and evaluation may separate. |
| Preflight pins as separate map | Replace the duplicate document pin map and glob match list with qualified `refs`; keep the Preflight checkpoint and current behavior in I0. |
| Reference Pins versus Impact | Complementary local validation and global consistency mechanisms; share revision/change infrastructure later. |
| Common WorkItem | A non-persisted scheduling abstraction, not a new Document Type or forced common state machine. |
| One relationship/dependency graph | One normalized relationship model, distinct dependency, precondition and impact views. Cross-store cycles must be prevented in the dependency view; cycles are valid in the impact view. |
| Dedicated `at-shockwave` and separate assessment Documents | Superseded by `at-impact`, initially with a read-only calculator; Shockwaves and Assessments are nested records, not independent Documents. |
| Chained Impact Documents | Superseded. One Impact Document per causal correction process, with immutable primary/secondary Shockwaves and a shared item registry. |
| Never revisit an already assessed object | Deduplicate identity and work, not new evidence. Reassess only when relevant input context changes or an earlier assessment cannot cover it. |
| Automatically block/reopen everything reached | Reject. Candidate reachability is not evidence of actual invalidity. Apply explicit triage and narrowly scoped execution guards only later. |

## Delivery sequence

| Phase | Deliverable | Prerequisites |
|---|---|---|
| [I0](I0-reference-and-preflight-pinning.md) | Reference-native Preflight pins, compatible migration and regression tests | None; limited I0 decision gate |
| [I1](I1-decisions-and-baseline.md) | Validated architecture decisions, post-migration baseline and invariants | I0 |
| [I2](I2-relationship-graph.md) | Shared read-only graph, normalized edges, precondition view and before/after change capture | I1 |
| [I3](I3-decision-and-work-model.md) | Clean Ticket/Task semantics, safe cross-store readiness, compatibility migration | I1, I2 |
| [I4](I4-shockwave-calculation.md) | Deterministic complete Shockwave calculation, explanation and graph | I1, I2 |
| [I5](I5-impact-management.md) | Persistent Impact aggregate, deduplicated item tracking, secondary propagation and verification | I4 |
| [I6](I6-skills-and-remediation.md) | Skill integration and human-governed assessment/remediation workflow | I3, I5 |
| [I7](I7-orchestration-and-hardening.md) | Safe scheduling integration, reliable propagation, recovery and operational hardening | I6 |

I3 and I4–I5 can in principle proceed independently after I2 if relationship contracts are stable. In a self-hosting Workspace, prefer I3 before I4 for a single sequential delivery path, but do not make a working Impact calculator depend on the prompt runner or the semantic reclassification of Tickets. I7 is deliberately later: first prove the manual workflow. Adaptive propagation and physical partitioning of Impact files are optional future optimizations, not prerequisites.

```mermaid
flowchart TD
    I0["I0: reference-native pinning"] --> I1["I1: decisions and baseline"] --> I2["I2: relationship graph"]
    I2 --> I3["I3: decision and work model"]
    I2 --> I4["I4: shockwave calculator"]
    I4 --> I5["I5: impact management"]
    I3 --> I6["I6: skills and remediation"]
    I5 --> I6
    I6 --> I7["I7: orchestration and hardening"]
```

## Shared vocabulary and invariants

| Term | Meaning |
|---|---|
| Document | Existing persistent identity and lifecycle envelope; each owner is authoritative. |
| Work Item | Read-model abstraction of a schedulable Task/Decision Ticket or applicable executable entry; no own Handle. |
| Relationship Graph | Normalized directed, typed multigraph over Documents and supported non-Document artifacts. |
| Reference Pin | A target version observed/validated in a named context; stored on an existing or generated typed reference. |
| Preflight Validation Record | Task-level checkpoint, policy and non-reference validation context; not a second document pin registry. |
| Precondition View | Local execution prerequisites and their selections/pins; distinct from effective blocking waits and propagation. |
| Dependency Graph | Effective blocking prerequisite view; cycle-free under accepted write protocol. |
| Impact Graph | Relation-policy projection; cycles are allowed. |
| Change | Identified content transition, with before/after state and causal context. |
| Shockwave | Immutable candidate calculation for an identified change and graph/policy snapshot. |
| Wavefront | Candidates with equal shortest distance within a Shockwave. |
| Impact | Durable aggregate for one causally connected correction process. |
| Impact Item | Unique target Document within one Impact, with assessment and remediation tracking. |
| Assessment | Revision- and change-context-bound semantic judgment. |
| Remediation | Authorized action, using existing owners and workflow. |
| Verification | Evidence that the actual consequence has been treated, not just that a Task finished. |

```mermaid
flowchart LR
    DOC["Existing Document owners"] --> GRAPH["common Relationship Graph"]
    GRAPH --> PRE["Precondition view"]
    PRE --> PIN["Preflight validation"]
    GRAPH --> DEP["Dependency view"]
    GRAPH --> IG["Impact view"]
    DEP --> NEXT["Readiness and next"]
    CHANGE["Content change"] --> SW["Shockwave calculation"]
    IG --> SW
    SW --> IMP["Impact Document"]
    IMP --> ITEM["Unique Impact Items"]
    ITEM --> ASSESS["AI assessment"]
    ASSESS --> AUTH["Human-governed remediation"]
    AUTH --> WORK["Existing Tasks and Tickets"]
    WORK --> VERIFY["Verification"]
    VERIFY --> IMP
    WORK -->|"new content change"| CHANGE
```

## Baseline references to recheck

- [CONTEXT.md](https://github.com/com-gft-tsbo-source/agent-tools/blob/main/CONTEXT.md), [architecture/README.md](https://github.com/com-gft-tsbo-source/agent-tools/blob/main/architecture/README.md), [schemas](https://github.com/com-gft-tsbo-source/agent-tools/tree/main/types), [tools](https://github.com/com-gft-tsbo-source/agent-tools/tree/main/tools).
- [ADR-0011](https://github.com/com-gft-tsbo-source/agent-tools/blob/main/docs/adr/ADR-0011-deciding-is-kept-apart-from-implementing.md), [ADR-0010](https://github.com/com-gft-tsbo-source/agent-tools/blob/main/docs/adr/ADR-0010-a-single-open-blocker-stops-all-processi.md), [TICKET-0116](https://github.com/com-gft-tsbo-source/agent-tools/blob/main/roadmap/ticket/TICKET-0116-an-uninterrupted-task-list.md), [TICKET-0117](https://github.com/com-gft-tsbo-source/agent-tools/blob/main/roadmap/ticket/TICKET-0117-one-next-across-tasks-and-tickets.md).
- [Adapted wayfinder](https://github.com/com-gft-tsbo-source/agent-tools/blob/main/plugins/core/skills/wayfinder/SKILL.md), [grilling](https://github.com/com-gft-tsbo-source/agent-tools/blob/main/plugins/core/skills/grilling/SKILL.md), [domain-modeling](https://github.com/com-gft-tsbo-source/agent-tools/blob/main/plugins/core/skills/domain-modeling/SKILL.md), [preflight prompt](https://github.com/com-gft-tsbo-source/agent-tools/blob/main/prompts/preflight-task.md).

## Phase naming and migration order

I0–I7 are proposal-local delivery boundaries, not existing `P0`–`P6` Groups or Map handles. I0 is the first implementation increment, not a global redesign. I1–I7 correspond to the former P0–P6 with pinning-related adaptations. Do not rename or renumber existing repository Groups. Preserve the old P-plan as history; this package supersedes it.

## Scope and limits

The package consolidates the conversation; it is not a new repository audit or a tested implementation. CLI examples and schema fragments are proposed contracts. Naming, file layouts, scheduling policy and migration details are subject to approval. The existing Facts/Scan model, full persistence of Grilling design trees, generic automated refactoring and adaptive semantic pruning are not required for this roadmap. Preserve the existing YAML-frontmatter/Markdown convention, owner contracts, human authority and offline operation; avoid adding dependencies without approval.
