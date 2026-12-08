# I6 — Skills, semantic assessment and governed remediation

**Depends on:** I3, I5 (or approved I3 compatibility variant).  
**Outcome:** An agent can discover a contradiction, obtain the human's decision, create an Impact, assess its Items, coordinate remediation using existing owners and verify closure. The workflow is usable manually without a full prompt runner.

## Concepts and objects

| Object/concept | Responsibility |
|---|---|
| Trigger | Discovery of a contradiction, invalid assumption or relevant content change; references discovery context. |
| Grilling subject/frame | Existing Map, Ticket, Task, Group or Set and accepted decision context; extend for Impact Item only if needed. |
| Decision Level | Existing `Task`, `detail`, `decision` categorization; routes corrections to the proper authority. |
| Impact Item | Assessment unit, referenced by Impact Handle + local Item ID. |
| Assessment context | Target version, changed content/diff, relevant paths, origins, already assessed upstream context and constraints. |
| Remediation Task / Decision Ticket | Actual work or decision; linked to one or more Items. |
| Verification | Independently justified confirmation of corrected consequences, including review evidence where required. |

```mermaid
flowchart TD
    DISC["Contradiction discovered"] --> FACT["Inspect facts and accepted constraints"]
    FACT --> G["Grilling if decision required"]
    G --> AUTH["Human-approved correction"]
    AUTH --> WRITE["Owning Tool writes change"]
    WRITE --> IMP["at-impact create / propagate"]
    IMP --> NEXT["Next Impact Item"]
    NEXT --> A["Semantic assessment"]
    A --> Q{"Verdict"}
    Q -->|unaffected| V["Verify context and disposition"]
    Q -->|uncertain| R["Research Task / clarification"]
    Q -->|affected| PLAN["Authorized remediation"]
    R --> A
    PLAN --> TASK["Task or Decision Ticket"]
    TASK --> V
    TASK -->|new content change| IMP
    V --> IMP
```

## Skill architecture

| Skill | Proposed adaptation |
|---|---|
| `grilling` | Retain generic interview, design-tree frontier, human confirmation, Decision Levels and existing History logging. Do not make every interview an Impact. If an Impact Item is passed as subject, define exact subject resolution and recording ownership first; do not pretend its local ID is a Document Handle. |
| `domain-modeling` | Retain glossary and ADR responsibilities, `at-doc` workflow and human approval. Detect contradictions with approved ADRs; propose supersession rather than edit. |
| Optional `grill-with-docs` | Thin composition of the adapted primitives; useful for architecture/domain decisions, not necessary for Task-local Preflight. Coordinate logging, authority and hand-off. Existing Wayfinder already calls both; avoid adding a wrapper merely to rename existing behavior. Verify upstream name/version before importing. |
| `wayfinder` | Use decision questions rather than executable Errands after I3; chart prerequisites and delegate research/prototype Tasks. Route new architectural contradictions into the existing decision workflow. Preserve chart/work/tend, human reach and one decision per session policy. |
| New `impact-assessment` | Read-only semantic investigation and recorded judgment against current Item context; never grant itself decision authority. Invoke grilling/domain-modeling when human decisions are required. |
| Preflight prompt / work-on-task | Check contradictions and relevant open Impacts, record discovery and follow explicit triage. Do not silently rewrite approved decisions, auto-block all candidates or create duplicate work. |
| Research / prototype | Produce evidence or artifacts through Tasks under I3; preserve provenance and human evaluation. |

## Assessment protocol

1. Load the Impact, selected Item, target version, exact considered change records, before/after content, graph paths and existing assessments. Confirm tool coverage and identify missing evidence.
2. Investigate facts using Workspace evidence and allowed tools. Distinguish observed, inferred and hypothesis. A relation path is evidence of potential relevance, not proof of invalidity.
3. Evaluate the target against the changes and current accepted frame. Record verdict (`unaffected`, `affected`, `invalidated`, `obsolete`, `uncertain`), concise rationale, evidence, evaluated version and exact context. No unsupported verdict; use `uncertain` with a concrete next step.
4. If new decisions are necessary, invoke the adapted Grilling workflow and classify the decision level. Resolve local Task refinements in the Task; shared details in the existing Detail mechanism; architecture decisions via Decision Ticket and appropriate ADR successor. Respect approvals for direct edits and file boundaries.
5. Propose remediation, check existing open Tasks/Tickets first, link reusable work to all relevant Items rather than creating duplicate jobs. Preserve Task output contracts. Create new work only under existing authority. No automatic redo or cancellation solely from candidate membership.
6. Reconcile results, register any new causal content change and propagate within the same Impact. Verify actual consistency at the new revision/context. Failed verification returns to remediation; uncertain results need evidence or human triage. Close only under I5's rules.

Illustrative Assessment output for `at-impact assess` (schema/flags to finalize in implementation):

```yaml
item: I2
target-revision: 8
considered-changes: [C-0001, C-0002]
verdict: affected
reasoning: The implementation Task still requires the replaced persistence interface.
evidence:
  - document: SPEC-0003
    revision: 6
recommended-actions:
  - action: refine-task
    target: T-0042
  - action: review-output
    target: T-0042
```

The assessment must be rejected if the target or relevant change context is stale at submit time. Agents may process disjoint Items in parallel under I5's claim protocol, but must not publish conflicting corrections without owner revision checks. Distance is a preferred investigation order, not a license to execute downstream remediation before its decision prerequisites.

## Tool responsibilities

- `at-impact`: supplies context, records judgments and links, computes progress and checks closure; no LLM inference or direct mutation of other stores.
- `at-task`: starts/finishes remediation work, redo/refine/review under current rules, produces verified outputs; human Tasks supported where I3 accepted.
- `at-roadmap`: creates/claims/resolves decision questions; new `amends` Ticket when accepted decision changes; never rewrite a frozen resolution outside established exceptions.
- `at-doc` / `at-spec` / `at-review`: update drafts, create successors, review and approve according to owners and authority. `derives-from` and explicit Impact references preserve traceability; impact administrative edges are excluded from I4 default traversal.
- `at-template`: render an assessment prompt and remediation prompts from exact context; lint agent commands and human hand-offs. Minimize context by loading targeted changes/paths; no truncation that silently drops candidates.

## Acceptance criteria

1. Demonstrate end-to-end ADR/Spec/Task contradiction: human chooses correction, owner writes it, primary wave is calculated, Spec corrected, secondary wave reaches the same Task, one Item is reused and assessed with both changes, Review is verified.
2. A second scenario yields `unaffected` with evidence; no unnecessary modification or duplicate remediation is created.
3. A changed approved ADR requires the normal supersession workflow; a disputed decision becomes a Ticket rather than an unauthorized edit.
4. Task-level and shared detail decisions still follow existing Decision Levels, and approved ADRs are not redundantly created for trivial details.
5. Interrupted assessment resumes from recorded state; stale context submissions fail and previously justified findings remain available.
6. The Impact closes only when all consequences and causal changes are handled or explicitly waived by the human. The workflow runs with existing CLIs and an interactive agent, without depending on full orchestration.

## Impact-aware Preflight and explicit revalidation

A current I0 pin/checkpoint is necessary for applicable Execute but not sufficient: inspect relevant open Impact Items for the Task and its prerequisites. A pending candidate is a reason for focused assessment, not an automatic global stop. Use the existing Preflight and human triage to decide whether execution can proceed; establish an authorized scoped guard when warranted. Reuse an existing valid assessment instead of asking the same question again, but do not use it to bypass the mandatory local Preflight checkpoint. Renew only references whose exact versions were checked, through their owner. Approved ADRs/Specs remain frozen; if their reference needs changing follow the authorized successor procedure rather than silently editing them. Own-Run semantic changes still enter the Impact workflow, irrespective of local pin exceptions. Extend prompts to provide the observed versions and explicit revalidation results. Test valid pins plus unresolved transitive Impact, stale pin with no Impact, and a remediation Task exempted only from its own specific guard.
