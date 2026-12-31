# P12 — Analysis at scale

**Goal**: source-only reconstruction of large legacy codebases with several sub-components and poor architecture: technical and business models backed by evidence, a frozen as-is baseline, and a mapping to a different target architecture.

Formerly P7, renumbered by [Tools first: renumbering the phases after P3](../../roadmap/ticket/TICKET-0138-tools-first-renumbering-the-phases-after.md); its Tools (Fact Base, `at-facts`, `at-reflexion`, the Document Types for models and mappings, merging Findings, repeating Loops) were brought forward into [P8](phase-8-analysis-at-scale-tools.md).

**Scope (outline)**, from [Legacy Transformation Method](../../research/legacy-transformation-method.md):
- **Prompt Templates**: `analyst/element-summary`, `analyst/hypothesize-model`, `analyst/refine-mapping`, `analyst/explain-divergences`, `analyst/domain-concepts`, `analyst/business-rules`, `analyst/trace-use-case`, `author/view`, `author/transformation-mapping`, `meta/migration-slices`; `analyst/system-overview` built bottom-up from facts and Findings.
- **Review at scale**: default review gates that put humans on models, mappings, divergences and rules, and sample Findings.
- **Second Test Project**: a larger, multi-module codebase, ideally with a database and a real domain. Test Project isolation applies to it too.
- **Ranked and semantic search** over Documents, if the analysis shows a need for it ([Repeating Loops, scope and token batching](../../roadmap/ticket/TICKET-0213-repeating-loops-scope-and-token-batching.md) item 5).

**Prerequisites**: P1–P11 built, including the four extension-point tickets of P8. P12 does not need P13.

**To add detail**: resolve the Map's "Analysis at scale" fog through new tickets, using [Legacy Transformation Method](../../research/legacy-transformation-method.md) as input. It is planning input, not a decision. New terms go into `CONTEXT.md` when settled. Decide [Contexts in the doc store](../../roadmap/ticket/TICKET-0105-contexts-in-the-doc-store.md) here: it waits for a Workspace with several contexts, and this is the first phase likely to meet one (the [P2b review](reviews/phase-2b-review.md), finding 8, said P8, which then did not exist).
