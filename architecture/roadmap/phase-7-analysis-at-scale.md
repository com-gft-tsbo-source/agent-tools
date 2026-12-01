# P7 — Analysis at scale

**Goal**: source-only reconstruction of large legacy codebases with several sub-components and poor architecture: technical and business models backed by evidence, a frozen as-is baseline, and a mapping to a different target architecture.

**Scope (outline)**, from [Legacy Transformation Method](../../research/legacy-transformation-method.md):
- **Fact Base**: Extractors for symbols, imports, calls, SQL, configuration wiring, endpoints and entry points (lexical rules and external commands), plus `chunk` entities, all added to the `facts` Tool built in P3 without a format change ([Source inventory facts](../../roadmap/ticket/TICKET-0018-source-inventory-facts.md)). Its second executable `at-facts` ships here: `show`, `related` (relation traversal), `diff` between Scans.
- **Reflexion Tool** (`at-reflexion`): high-level model + mapping + facts → convergences, divergences, absences, unmapped coverage, diff to the previous run; also used for conformance checks of Target Source.
- **Document Types** `model`, `mapping`, `reflexion`, `view`, `rule`, `glossary`, with evidence anchors and confidence on the extension points from [Extensible frontmatter and references](../../roadmap/ticket/TICKET-0016-extensible-frontmatter-and-references.md).
- **Deterministic merging** of structured Findings ([Structured Findings](../../roadmap/ticket/TICKET-0019-structured-findings.md)): grouping by (Finding Kind, key) and per-field `x-merge` rules are fixed; still open: the merge operation (most likely in `at-doc`), the merged output's Document Type and how conflicts are reported; queries by scope and covered file exist from P2 ([Document queries](../../roadmap/ticket/TICKET-0017-document-queries.md)); still open: multi-step link traversal and ranked/semantic search over Documents.
- **Task model**: Loops that repeat until a condition holds (reflexion iteration); sub-component scoping of Groups and Documents; token-based batching.
- **Prompt Templates**: `analyst/element-summary`, `analyst/hypothesize-model`, `analyst/refine-mapping`, `analyst/explain-divergences`, `analyst/domain-concepts`, `analyst/business-rules`, `analyst/trace-use-case`, `author/view`, `author/transformation-mapping`, `meta/migration-slices`; `analyst/system-overview` built bottom-up from facts and Findings.
- **Review at scale**: default review gates that put humans on models, mappings, divergences and rules, and sample Findings.
- **Second Test Project**: a larger, multi-module codebase, ideally with a database and a real domain. Test Project isolation applies to it too.

**Prerequisites**: P1–P5 built, including the four extension-point tickets above. P7 does not need P6.

**To add detail**: resolve the map's "Analysis at scale (P7)" fog through new tickets, using [Legacy Transformation Method](../../research/legacy-transformation-method.md) as input. It is planning input, not a decision. New terms go into `CONTEXT.md` when settled. Decide [Contexts in the doc store](../../roadmap/ticket/TICKET-0105-contexts-in-the-doc-store.md) here: it waits for a Workspace with several contexts, and P7 is the first phase likely to meet one (the [P2b review](reviews/phase-2b-review.md), finding 8, said P8, which does not exist).
